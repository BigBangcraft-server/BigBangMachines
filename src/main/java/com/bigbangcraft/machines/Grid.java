package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Kind.*;
import static com.bigbangcraft.machines.MachineBlock.Pipe.channel;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/** A bounded sweep of loaded networks. No block entity ticks and no chunk tickets. */
final class Grid {
  private static final Map<ServerLevel, Grid> ALL = new IdentityHashMap<>();
  private final Map<BlockPos, Plant> loaded = new LinkedHashMap<>();
  private final ServerLevel world;
  private final LinkedHashSet<BlockPos> queue = new LinkedHashSet<>();
  private static final Direction[] SIDES = Direction.values();
  int cycle;

  Grid(ServerLevel w) {
    world = w;
  }

  static void add(ServerLevel w, Plant p) {
    var g = ALL.computeIfAbsent(w, Grid::new);
    g.track(p);
    if (Workers.instance != null) Workers.instance.attached(p);
  }

  static void remove(ServerLevel w, Plant p) {
    var g = ALL.get(w);
    if (g != null && g.loaded.remove(p.pos(), p)) g.queue.remove(p.pos());
    if (p.control != null) {
      p.control.online = false;
      p.control.members = List.of();
      p.control.stores = List.of();
    }
    p.controller = null;
  }

  static void clear() {
    ALL.clear();
  }

  static void attach() {
    for (Grid g : ALL.values()) g.loaded.values().forEach(Workers.instance::attached);
  }

  static void tick(int time) {
    if (time % Rules.current.period == 0) for (Grid g : List.copyOf(ALL.values())) g.sweep();
  }

  boolean live(BlockPos p) {
    return world.hasChunkAt(p)
        && world.shouldTickBlocksAt(net.minecraft.world.level.ChunkPos.asLong(p));
  }

  boolean link(Plant a, Plant b, Direction d) {
    if (!a.kind.conduit() && !b.kind.conduit()) return false;
    if (a.kind.conduit() && b.kind.conduit() && channel(a.kind) != channel(b.kind)) return false;
    return (!a.kind.conduit() || a.portModes[d.ordinal()] != 4)
        && (!b.kind.conduit() || b.portModes[d.getOpposite().ordinal()] != 4)
        && Access.sameZone(world, a.pos(), b.pos());
  }

  void track(Plant p) {
    loaded.put(p.pos(), p);
    queue.add(p.pos());
  }

  void sweep() {
    cycle++;
    var rules = Rules.current;
    Set<Plant> seen = new HashSet<>();
    int budget = rules.perCycle;
    for (int left = queue.size(); left > 0 && !queue.isEmpty() && budget > 0; left--) {
      BlockPos p = queue.removeFirst();
      queue.add(p);
      Plant seed = loaded.get(p);
      if (seed == null || seen.contains(seed)) continue;
      budget--;
      if (!live(p)) continue;
      var nodes = new LinkedHashSet<Plant>();
      nodes.add(seed);
      var pending = new ArrayDeque<Plant>();
      pending.add(seed);
      int count = 0;
      boolean overflow = false;
      while (!pending.isEmpty() && !overflow) {
        Plant a = pending.removeFirst();
        seen.add(a);
        if (!a.kind.conduit()) count++;
        for (Direction d : SIDES) {
          Plant b = loaded.get(a.pos().relative(d));
          if (b == null || nodes.contains(b) || !live(b.pos()) || !link(a, b, d)) continue;
          if (seen.contains(b) || nodes.size() >= rules.maxNodes || count > rules.nodeLimit) {
            overflow = true;
            break;
          }
          nodes.add(b);
          pending.add(b);
        }
      }
      budget -= nodes.size() - 1;
      if (overflow || count > rules.nodeLimit) {
        seen.addAll(nodes);
        for (Plant n : nodes) {
          n.oversize = true;
          n.mark("Rede muito grande", false);
          if (n.control != null) n.control.online = false;
        }
      } else if (count > 0) run(nodes);
    }
  }

  void run(Set<Plant> nodes) {
    var pipes = new LinkedHashSet<Plant>();
    var units = new ArrayList<Plant>();
    var stores = new LinkedHashSet<BlockPos>();
    Control c = null;
    for (Plant n : nodes) {
      n.controller = null;
      n.oversize = false;
      n.paused = n.controlled;
      n.lastGenerated = n.lastConsumed = n.lastLoad = 0;
      if (!n.kind.worker() && !n.kind.conduit())
        n.mark(n.enabled ? "Disponível" : "Desligada", false);
      if (n.kind.conduit()) pipes.add(n);
      else {
        units.add(n);
        if (n.kind == CHEST) stores.add(n.pos());
        if (n.control != null && (c == null || n.pos().compareTo(c.hub.pos()) < 0)) c = n.control;
      }
    }
    var lines = new ArrayList<Line>();
    while (!pipes.isEmpty()) {
      var root = pipes.removeFirst();
      var line = new Line(channel(root.kind));
      lines.add(line);
      var q = new ArrayDeque<Plant>();
      q.add(root);
      while (!q.isEmpty()) {
        var a = q.removeFirst();
        if (!a.filter.isEmpty() && a.kind == FILTER) line.filters.add(a.filter);
        for (Direction d : SIDES) {
          int mode = a.portModes[d.ordinal()];
          if (mode == 4) continue;
          var pos = a.pos().relative(d);
          var b = loaded.get(pos);
          if (b != null) {
            if (!nodes.contains(b) || !link(a, b, d)) continue;
            if (b.kind.conduit()) {
              if (pipes.remove(b)) q.add(b);
            } else line.port(pos, b, b.inventory, mode);
          } else if (line.type == PIPE
              && live(pos)
              && Access.sameZone(world, a.pos(), pos)
              && world.getBlockEntity(pos) instanceof ChestBlockEntity chest
              && chest.getLootTable() == null
              && !chest.collectComponents().has(DataComponents.LOCK)) {
            line.port(pos, null, chest, mode);
            stores.add(pos);
          }
        }
      }
    }
    var ops = new LinkedHashMap<Plant, Operations>();
    if (c != null) {
      var hub = c.hub;
      c.members =
          units.stream()
              .filter(n -> n != hub && n.pos().closerThan(hub.pos(), Rules.current.controllerRange))
              .sorted(Comparator.comparing(Plant::pos))
              .toList();
      c.stores =
          stores.stream()
              .filter(p -> p.closerThan(hub.pos(), Rules.current.controllerRange))
              .sorted()
              .toList();
      c.online = new Operations(hub).ready();
      for (var n : c.members) {
        n.controller = hub;
        c.evaluate(n);
      }
    }
    for (Plant n : units) {
      if (n.control != null && n.control != c) {
        n.control.online = false;
        n.control.members = List.of();
        n.control.stores = List.of();
        n.mark("Outro controlador ativo", false);
      }
      if (n.controlled && n.controller == null) n.mark("Aguardando controle", false);
    }
    for (var line : lines)
      if (line.type == PIPE) line.items();
      else if (line.type == DUCT) line.liquids();
    for (Plant n : units)
      if (n.kind.worker() && n.kind != CONTROLLER) {
        var op = new Operations(n);
        ops.put(n, op);
        op.prepare();
        n.lastLoad = op.cost;
      }
    for (var line : lines) if (line.type == CABLE) line.power(ops);
    for (var op : ops.values())
      if (op.n.kind.generator()) op.generate(0);
      else op.process();
    if (c != null && c.online) {
      boolean work = c.members.stream().anyMatch(n -> n.active);
      if (work) Workers.instance.at(c.hub).use(Rules.current.period, 1, 1);
      c.hub.mark(work ? "Controlando" : "Monitorando", work);
    }
  }

  static final class Port {
    final Plant node;
    final Container inv;
    final BlockPos pos;
    boolean in, out;

    Port(BlockPos p, Plant n, Container container) {
      pos = p;
      node = n;
      inv = container;
    }

    boolean store() {
      return node == null || node.kind == CHEST;
    }

    int rank() {
      return node == null || node.controller == null || !node.controller.control.online
          ? 2
          : node.priority;
    }

    int room(ItemStack stack) {
      if (!in || node != null && !node.enabled) return 0;
      if (node != null && !node.accepts(stack)) return 0;
      if (!store() && (!node.enabled || node.paused)) return 0;
      int count = 0;
      for (int i = 0; i < (store() ? inv.getContainerSize() : 4); i++) {
        var s = inv.getItem(i);
        if (!s.isEmpty() && !ItemStack.isSameItemSameComponents(s, stack)) continue;
        if (!inv.canPlaceItem(i, stack)) continue;
        int free = Math.min(inv.getMaxStackSize(), stack.getMaxStackSize()) - s.getCount();
        if (!store() && !s.isEmpty()) return free;
        count += free;
      }
      return count;
    }

    void put(ItemStack stack, int count) {
      for (int pass = 0; pass < 2; pass++)
        for (int i = 0; i < (store() ? inv.getContainerSize() : 4) && count > 0; i++) {
          var s = inv.getItem(i);
          if ((pass == 0 ? s.isEmpty() : !s.isEmpty())
              || !s.isEmpty() && !ItemStack.isSameItemSameComponents(s, stack)
              || !inv.canPlaceItem(i, stack)) continue;
          int take =
              Math.min(
                  count, Math.min(inv.getMaxStackSize(), stack.getMaxStackSize()) - s.getCount());
          if (take > 0) {
            inv.setItem(i, stack.copyWithCount(s.getCount() + take));
            count -= take;
          }
        }
      inv.setChanged();
    }
  }

  final class Line {
    final Kind type;
    final Map<BlockPos, Port> ports = new LinkedHashMap<>();
    final Set<String> filters = new HashSet<>();
    Dispatch.Mode mode = Dispatch.Mode.BALANCED;

    Line(Kind k) {
      type = k;
    }

    void port(BlockPos p, Plant n, Container inv, int dir) {
      Port port = ports.computeIfAbsent(p, key -> new Port(p, n, inv));
      port.in |= dir == 0 || dir == 1 || dir == 3;
      port.out |= dir == 0 && !port.store() || dir == 2 || dir == 3;
    }

    int[] split(
        List<Port> targets,
        int available,
        java.util.function.ToIntFunction<Port> limit,
        boolean rated) {
      int[] caps = new int[targets.size()], ranks = new int[caps.length];
      for (int i = 0; i < caps.length; i++) {
        var p = targets.get(i);
        caps[i] = limit.applyAsInt(p);
        ranks[i] = p.rank();
        if (p.node != null && p.node.controller != null && p.node.controller.control.online)
          mode = p.node.controller.control.mode;
      }
      return Dispatch.allocate(available, caps, ranks, mode, rated, cycle);
    }

    void items() {
      int left = Rules.current.itemRate;
      var ends = new ArrayList<>(ports.values());
      if (ends.size() < 2) return;
      ends.sort(Comparator.comparing(p -> p.pos));
      int attempts = 32;
      for (int index = 0; index < ends.size() && left > 0; index++) {
        Port src = ends.get(Math.floorMod(index + cycle, ends.size()));
        if (!src.out || src.node != null && !src.node.enabled) continue;
        int size = src.store() ? src.inv.getContainerSize() : 2;
        for (int idx = 0; idx < size && left > 0; idx++) {
          int slot = src.store() ? Math.floorMod(cycle + idx, size) : idx + 4;
          var stack = src.inv.getItem(slot);
          if (stack.isEmpty() || !filters.isEmpty() && !filters.contains(Parts.id(stack.getItem())))
            continue;
          if (--attempts < 0) return;
          // Serve industrial inputs first, never pump between two auto stores.
          for (int pass = 0;
              pass < (src.store() && src.in ? 1 : 2) && left > 0 && !stack.isEmpty();
              pass++) {
            boolean store = pass == 1;
            int[] share =
                split(
                    ends,
                    Math.min(left, stack.getCount()),
                    dst ->
                        dst == src || store != dst.store() || store && dst.out
                            ? 0
                            : dst.room(stack),
                    false);
            for (int i = 0; i < share.length; i++)
              if (share[i] > 0) {
                var moved = src.inv.removeItem(slot, share[i]);
                ends.get(i).put(moved, moved.getCount());
                left -= moved.getCount();
                src.inv.setChanged();
              }
          }
        }
      }
    }

    void liquids() {
      int left = Rules.current.fluidRate;
      var ends = new ArrayList<>(ports.values());
      for (int pass = 0; pass < 2; pass++)
        for (Port src : ends) {
          Plant a = src.node;
          if (!src.out
              || a == null
              || !a.enabled
              || a.water <= 0
              || a.kind != PUMP && a.kind != TANK) continue;
          boolean buffer = pass == 1;
          if (buffer && a.kind == TANK) continue;
          int[] share =
              split(
                  ends,
                  Math.min(left, a.water),
                  p -> {
                    Plant b = p.node;
                    return b != null
                            && p.in
                            && b != a
                            && b.takesWater()
                            && b.enabled
                            && !b.paused
                            && (b.kind == TANK) == buffer
                        ? Math.max(0, b.volume() - b.water)
                        : 0;
                  },
                  false);
          for (int i = 0; i < share.length; i++)
            if (share[i] > 0) {
              Plant b = ends.get(i).node;
              b.water += share[i];
              a.water -= share[i];
              left -= share[i];
              a.setChanged();
              b.setChanged();
            }
        }
    }

    void power(Map<Plant, Operations> ops) {
      var generators = new ArrayList<Port>();
      var batteries = new ArrayList<Port>();
      var loads = new ArrayList<Port>();
      int supply = 0, stored = 0;
      for (Port p : ports.values()) {
        Plant n = p.node;
        if (n == null || !n.enabled) continue;
        var op = ops.get(n);
        if (n.kind == BATTERY) {
          batteries.add(p);
          if (p.out) stored += n.energy;
        } else if (op != null && op.offer > 0 && p.out) {
          generators.add(p);
          supply += op.offer;
        } else if (op != null && op.cost > n.energy && p.in) loads.add(p);
      }
      int budget = Rules.current.energyRate;
      int[] shares =
          split(
              loads,
              Math.min(budget, supply + stored),
              p -> Math.min(p.node.capacity(), ops.get(p.node).cost) - p.node.energy,
              false);
      int spent = credit(loads, shares);
      int drain = Math.max(0, spent - supply);
      if (drain > 0) {
        int[] take = split(batteries, drain, p -> p.out ? p.node.energy : 0, false);
        for (int i = 0; i < take.length; i++)
          if (take[i] > 0) {
            var b = batteries.get(i).node;
            b.energy -= take[i];
            b.setChanged();
          }
      } else if (spent < supply) {
        spent +=
            credit(
                batteries,
                split(
                    batteries,
                    Math.min(budget, supply) - spent,
                    p -> p.in ? p.node.demand() : 0,
                    false));
      }
      int[] gen = split(generators, spent - drain, p -> ops.get(p.node).offer, true);
      for (int i = 0; i < gen.length; i++)
        if (gen[i] > 0) {
          var op = ops.get(generators.get(i).node);
          op.generate(gen[i]);
          op.offer = 0;
        }
    }

    int credit(List<Port> ends, int[] shares) {
      int used = 0;
      for (int i = 0; i < shares.length; i++)
        if (shares[i] > 0) {
          var n = ends.get(i).node;
          n.energy += shares[i];
          n.setChanged();
          used += shares[i];
        }
      return used;
    }
  }
}
