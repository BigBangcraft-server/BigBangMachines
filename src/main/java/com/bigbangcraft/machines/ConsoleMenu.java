package com.bigbangcraft.machines;

import com.cobblemon.mod.common.Cobblemon;
import java.util.*;
import net.fabricmc.fabric.api.networking.v1.*;
import net.fabricmc.fabric.api.screenhandler.v1.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.*;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.ItemStack;

final class ConsoleMenu extends AbstractContainerMenu {
  static MenuType<ConsoleMenu> TYPE;
  final Kind kind;
  final Plant n;
  final Inventory player;
  String[] display = new String[0];
  private String previous = "";
  private BlockPos focus, store;
  private int page;
  private long nextAction;

  record Snapshot(int window, String text) implements CustomPacketPayload {
    static final Type<Snapshot> ID = new Type<>(Machines.id("monitor"));

    public Type<Snapshot> type() {
      return ID;
    }
  }

  static void register() {
    TYPE =
        Registry.register(
            BuiltInRegistries.MENU,
            Machines.id("console"),
            new ExtendedScreenHandlerType<>(
                (int id, Inventory inv, Integer k) ->
                    new ConsoleMenu(id, inv, Kind.values()[k], null),
                ByteBufCodecs.VAR_INT));
    PayloadTypeRegistry.playS2C()
        .register(
            Snapshot.ID,
            StreamCodec.composite(
                ByteBufCodecs.VAR_INT,
                Snapshot::window,
                ByteBufCodecs.STRING_UTF8,
                Snapshot::text,
                Snapshot::new));
  }

  static void open(ServerPlayer who, Plant n) {
    if (!valid(who, n)) return;
    if (n.kind == Kind.CHEST) {
      who.openMenu(
          new SimpleMenuProvider(
              (id, inv, p) ->
                  new ChestMenu(MenuType.GENERIC_9x3, id, inv, n.inventory, 3) {
                    @Override
                    public boolean stillValid(Player p) {
                      return valid(p, n);
                    }

                    @Override
                    public void clicked(int slot, int btn, ClickType type, Player p) {
                      if (stillValid(p)) super.clicked(slot, btn, type, p);
                    }
                  },
              Component.literal(n.kind.title)));
      return;
    }
    who.openMenu(
        new ExtendedScreenHandlerFactory<Integer>() {
          public Component getDisplayName() {
            return Component.literal(n.kind.title);
          }

          public Integer getScreenOpeningData(ServerPlayer p) {
            return n.kind.ordinal();
          }

          public AbstractContainerMenu createMenu(int id, Inventory inv, Player p) {
            return new ConsoleMenu(id, inv, n.kind, n);
          }
        });
  }

  static boolean valid(Player p, Plant n) {
    return p instanceof ServerPlayer s
        && !p.isSpectator()
        && s.canInteractWithBlock(n.pos(), 3)
        && Access.can(s, n)
        && s.level().getBlockEntity(n.pos()) == n;
  }

  ConsoleMenu(int id, Inventory inv, Kind k, Plant node) {
    super(TYPE, id);
    player = inv;
    kind = k;
    n = node;
    var slots = n == null ? new SimpleContainer(7) : n.inventory;
    for (int i = 0; i < 7; i++) {
      final int index = i;
      int x = i < 4 ? 12 + 18 * i : i < 6 ? 103 + 18 * (i - 4) : 153;
      addSlot(
          new Slot(slots, i, x, 74) {
            @Override
            public boolean mayPlace(ItemStack item) {
              if (!k.worker() || k == Kind.CONTROLLER) return false;
              if (index == 6) return module(item);
              return index < 4 && (n == null || n.accepts(item));
            }

            @Override
            public int getMaxStackSize() {
              return index == 6 ? 1 : super.getMaxStackSize();
            }

            @Override
            public boolean isActive() {
              return k.worker() && k != Kind.CONTROLLER;
            }
          });
    }
    for (int y = 0; y < 3; y++)
      for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x + 9 + y * 9, 12 + x * 18, 128 + y * 18));
    for (int x = 0; x < 9; x++) addSlot(new Slot(inv, x, 12 + x * 18, 186));
  }

  static boolean module(ItemStack item) {
    return item.is(Parts.part("speed_module"))
        || item.is(Parts.part("economy_module"))
        || item.is(Parts.part("capacity_module"));
  }

  @Override
  public boolean stillValid(Player p) {
    return n == null || valid(p, n);
  }

  @Override
  public void clicked(int slot, int btn, ClickType type, Player p) {
    if (stillValid(p)) super.clicked(slot, btn, type, p);
  }

  @Override
  public ItemStack quickMoveStack(Player p, int slot) {
    if (!stillValid(p) || slot < 0 || slot >= slots.size()) return ItemStack.EMPTY;
    Slot from = slots.get(slot);
    if (!from.hasItem() || !from.mayPickup(p)) return ItemStack.EMPTY;
    var item = from.getItem();
    var copy = item.copy();
    if (slot < 7
        ? !moveItemStackTo(item, 7, 43, true)
        : module(item) ? !moveItemStackTo(item, 6, 7, false) : !moveItemStackTo(item, 0, 4, false))
      return ItemStack.EMPTY;
    if (item.isEmpty()) from.setByPlayer(ItemStack.EMPTY);
    else from.setChanged();
    from.onTake(p, item);
    return copy;
  }

  private Plant focused() {
    if (n.control == null) return n;
    for (var unit : n.control.members)
      if (unit.pos().equals(focus) && !unit.isRemoved()) return unit;
    return null;
  }

  static <T> T step(List<T> choices, T current, int inc) {
    if (choices.isEmpty()) return null;
    int i = choices.indexOf(current);
    return choices.get(i < 0 ? 0 : Math.floorMod(i + inc, choices.size()));
  }

  @Override
  public boolean clickMenuButton(Player p, int id) {
    if (n == null
        || !stillValid(p)
        || !(p instanceof ServerPlayer who)
        || who.getServer().getTickCount() < nextAction) return false;
    nextAction = who.getServer().getTickCount() + 2;
    if (id >= 0 && id <= 5) return Workers.instance.assign(n, who, id);
    if (id == 6) {
      Workers.instance.release(n);
      return true;
    }
    if (id == 7) {
      n.enabled = !n.enabled;
      n.setChanged();
      return true;
    }
    if (id == 8 && kind.processor()) {
      int size = Rules.current.book.table.get(kind).size();
      n.selected = n.selected + 1 >= size ? -1 : n.selected + 1;
      n.setChanged();
      return true;
    }
    var c = n.control;
    if (c == null) return false;
    var unit = focused();
    if (id == 9 || id == 10) {
      var next = step(c.members, unit, id == 9 ? -1 : 1);
      focus = next == null ? null : next.pos();
      store = null;
      return true;
    }
    if (id == 11) {
      page = (page + 1) % 3;
      return true;
    }
    if (!c.online || Workers.instance.at(n) == null || !n.enabled) return false;
    if (id == 12) {
      c.mode = c.mode == Dispatch.Mode.STRICT ? Dispatch.Mode.WEIGHTED : Dispatch.Mode.STRICT;
      n.setChanged();
      return true;
    }
    if (unit == null
        || unit.controller != n
        || !Access.can(who, unit)
        || !Access.sameZone(n.world(), unit.pos(), n.pos())
        || !n.world().hasChunkAt(unit.pos())
        || n.world().getBlockEntity(unit.pos()) != unit) return false;
    boolean used = true;
    switch (id) {
      case 13 -> unit.priority = unit.priority % 3 + 1;
      case 14 -> unit.enabled = !unit.enabled;
      case 15 -> {
        var q = unit.pos();
        n.world()
            .sendParticles(
                who,
                ParticleTypes.END_ROD,
                true,
                q.getX() + .5,
                q.getY() + 1.1,
                q.getZ() + .5,
                32,
                .45,
                .45,
                .45,
                .01);
      }
      case 16 -> {
        var list = Rules.current.book.table.get(unit.kind);
        if (list.isEmpty()) return false;
        var targets = list.stream().map(Book.Recipe::key).distinct().toList();
        int next = targets.indexOf(unit.target) + 1;
        unit.target = next >= targets.size() ? "" : targets.get(next);
        unit.controlled = !unit.target.isEmpty();
        unit.selected = -1;
        unit.refilling = true;
        if (unit.max <= unit.min) {
          unit.min = 32;
          unit.max = 128;
        }
      }
      case 17 -> store = step(c.stores, store, 1);
      case 18 -> {
        if (store == null
            || !c.stores.contains(store)
            || !Access.sameZone(n.world(), n.pos(), store)
            || Access.check(n.world(), store, who.getUUID(), false) != Access.Decision.ALLOW)
          return false;
        var refs = new ArrayList<Long>();
        for (long pos : unit.watched) refs.add(pos);
        if (!refs.remove(Long.valueOf(store.asLong())) && refs.size() < 32)
          refs.add(store.asLong());
        unit.watched = refs.stream().mapToLong(Long::longValue).toArray();
      }
      case 19 -> unit.min = Math.max(0, unit.min - 8);
      case 20 -> unit.min = Math.min(Math.max(0, unit.max - 1), unit.min + 8);
      case 21 -> unit.max = Math.max(unit.min + 1, unit.max - 8);
      case 22 -> unit.max = Math.min(99999, unit.max + 8);
      case 23 -> unit.watched = new long[0];
      default -> used = false;
    }
    if (used) unit.setChanged();
    return used;
  }

  static String label(Plant n) {
    var j = Workers.instance.at(n);
    return j == null
        ? "Sem operador"
        : j.pokemon.getSpecies().getName() + " • " + Math.round(j.stamina * 100) + "%";
  }

  private String snapshot(ServerPlayer who) {
    var j = Workers.instance.at(n);
    var list = Rules.current.book.table.get(kind);
    var rec = n.selected >= 0 && n.selected < list.size() ? list.get(n.selected) : null;
    var rows =
        new ArrayList<>(
            List.of(
                n.status,
                label(n),
                n.enabled ? "Ligada" : "Desligada",
                String.valueOf(n.energy),
                String.valueOf(n.capacity()),
                String.valueOf(n.water),
                String.valueOf(n.volume()),
                String.valueOf(n.lastGenerated),
                String.valueOf(n.lastConsumed),
                String.valueOf(n.fuel),
                j == null ? "" : String.valueOf(j.bonus()),
                String.valueOf(n.elapsed / 100),
                rec == null ? "Auto" : rec.key(),
                String.join(", ", Rules.of(kind).types())));
    if (kind.worker()) {
      var party = Cobblemon.INSTANCE.getStorage().getParty(who);
      for (int i = 0; i < 6; i++) {
        var m = party.get(i);
        String title = "—";
        if (m != null) {
          boolean ok = false;
          for (var type : m.getTypes())
            if (Rules.of(kind).types().contains(type.getName().toLowerCase(Locale.ROOT))) ok = true;
          title = (ok ? "+" : "-") + m.getSpecies().getName();
        }
        rows.add(title);
      }
    }
    if (n.control != null) {
      var c = n.control;
      Plant unit = focused();
      if (unit == null && !c.members.isEmpty()) {
        unit = c.members.getFirst();
        focus = unit.pos();
      }
      if (store == null && !c.stores.isEmpty()) store = c.stores.getFirst();
      int gen = 0, used = 0, stored = 0, need = 0;
      for (Plant a : c.members) {
        gen += a.lastGenerated;
        used += a.lastConsumed;
        stored += a.energy;
        need += a.lastLoad;
      }
      rows.addAll(
          List.of(
              "" + page,
              c.mode == Dispatch.Mode.STRICT ? "Absoluta" : "Proporcional",
              gen + " / " + used + " / " + Math.max(0, need - used),
              "" + stored,
              c.online ? "Online" : "Inativo",
              store == null ? "Sem baú" : store.toShortString(),
              "" + c.members.size()));
      if (unit != null) {
        var q = store;
        rows.addAll(
            List.of(
                unit.kind.title,
                unit.pos().toShortString(),
                unit.status,
                label(unit),
                "" + unit.priority,
                unit.enabled ? "Ligada" : "Desligada",
                unit.target,
                "" + unit.min,
                "" + unit.max,
                "" + unit.watched.length,
                Arrays.stream(unit.watched).anyMatch(l -> q != null && l == q.asLong())
                    ? "Remover"
                    : "Incluir"));
      } else for (int i = 0; i < 11; i++) rows.add("—");
      for (int window : new int[] {60, 1440}) {
        long[] v = n.stats.totals(System.currentTimeMillis() / 60000, window);
        rows.add(v[0] + " / " + v[1]);
        rows.add(v[2] + " / " + v[3]);
      }
    }
    if (kind.worker() && n.control == null) {
      Book.Recipe view = rec;
      if (view == null)
        for (int i = 0; i < list.size(); i++) {
          var r = list.get(i);
          if (n.recipe.equals(r.key() + "#" + i)) {
            view = r;
            break;
          }
        }
      rows.add(
          ""
              + (view != null
                  ? view.ticks()
                  : kind == Kind.PUMP ? 40 : kind == Kind.IRRIGATOR ? 100 : 0));
      rows.add(n.takesWater() || kind == Kind.PUMP ? "1" : "0");
      rows.add(view == null ? "" : view.key());
      rows.add(view == null ? "0" : "" + view.count());
      rows.add(view == null ? "0" : "" + view.water());
      if (view != null)
        for (var e : view.inputs().entrySet()) {
          rows.add("" + e.getValue());
          rows.add(Parts.id(e.getKey()));
        }
    }
    return String.join("\n", rows);
  }

  @Override
  public void broadcastChanges() {
    super.broadcastChanges();
    if (n != null
        && player.player instanceof ServerPlayer who
        && (previous.isEmpty() || who.getServer().getTickCount() % 5 == 0)
        && stillValid(who)) {
      var value = snapshot(who);
      if (!value.equals(previous)) {
        ServerPlayNetworking.send(who, new Snapshot(containerId, value));
        previous = value;
      }
    }
  }
}
