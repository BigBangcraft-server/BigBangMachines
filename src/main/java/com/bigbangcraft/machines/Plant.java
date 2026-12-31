package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Kind.*;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Private inventory, intentionally not a Container or Transfer API capability. */
public final class Plant extends BlockEntity {
  static final int OUT = 4, MODULE = 6;
  final Kind kind;
  final SimpleContainer inventory;
  final Progress stats;
  final Control control;
  UUID placedBy, worker;
  String appearance = "", status = "Em espera", recipe = "";
  int energy, water, priority = 2, elapsed, selected = -1, boostTicks, portFlags;
  long fuel;
  int fuelFactor = 100;
  String filter = "";
  boolean enabled = true, active, controlled, refilling = true, paused, oversize;
  int min, max;
  String target = "";
  long[] watched = new long[0];
  int[] portModes = new int[6];
  Plant controller;
  int lastLoad, lastGenerated, lastConsumed;

  public Plant(BlockPos pos, BlockState state) {
    super(Machines.TYPE, pos, state);
    kind = ((MachineBlock) state.getBlock()).kind;
    inventory = new SimpleContainer(kind == CHEST ? 27 : 7);
    inventory.addListener(inv -> setChanged());
    stats = kind == CONTROLLER ? new Progress() : null;
    control = kind == CONTROLLER ? new Control(this) : null;
  }

  ServerLevel world() {
    return (ServerLevel) getLevel();
  }

  BlockPos pos() {
    return getBlockPos();
  }

  ItemStack stack(int i) {
    return inventory.getItem(i);
  }

  boolean module(String name) {
    return kind.worker() && stack(MODULE).is(Parts.part(name + "_module"));
  }

  int capacity() {
    return (kind == BATTERY ? Rules.current.battery : Rules.current.buffer)
        * (module("capacity") ? 2 : 1);
  }

  int volume() {
    return (kind == TANK ? Rules.current.tankSize : 16000) * (module("capacity") ? 2 : 1);
  }

  int demand() {
    if (kind == BATTERY) return Math.max(0, capacity() - energy);
    if (kind.power >= 0 || !enabled || paused || worker == null) return 0;
    return Math.max(0, capacity() - energy);
  }

  boolean takesWater() {
    return switch (kind) {
      case TANK,
          HYDRAULIC,
          COMPRESSOR,
          IRRIGATOR,
          GREENHOUSE,
          ORCHARD,
          PURIFIER,
          LAB,
          SYNTHESIZER ->
          true;
      default -> false;
    };
  }

  boolean accepts(ItemStack stack) {
    if (stack.isEmpty()) return false;
    if (kind == CHEST)
      return !(stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof MachineBlock);
    return stack.getComponentsPatch().isEmpty()
        && Rules.current.book.valid.get(kind).contains(stack.getItem());
  }

  int space(ItemStack item, int from, int to) {
    int space = 0;
    for (int i = from; i < to; i++) {
      ItemStack there = stack(i);
      if (there.isEmpty() || ItemStack.isSameItemSameComponents(there, item))
        space += Math.max(0, item.getMaxStackSize() - there.getCount());
    }
    return space;
  }

  void insert(ItemStack item, int count, int from, int to) {
    if (count < 1 || space(item, from, to) < count) throw new IllegalStateException("Saída cheia");
    for (int i = from; i < to && count > 0; i++) {
      ItemStack there = stack(i);
      if (!there.isEmpty() && !ItemStack.isSameItemSameComponents(item, there)) continue;
      int n = Math.min(count, item.getMaxStackSize() - there.getCount());
      if (n > 0) {
        inventory.setItem(i, item.copyWithCount(there.getCount() + n));
        count -= n;
      }
    }
  }

  void mark(String label, boolean working) {
    status = label;
    if (active != working) {
      active = working;
      sync();
    }
  }

  void sync() {
    setChanged();
    if (level instanceof ServerLevel server)
      server.sendBlockUpdated(pos(), getBlockState(), getBlockState(), 2);
  }

  void counter(int key, int delta) {
    if (controller != null && controller.control.online) {
      controller.stats.count(System.currentTimeMillis() / 60000, key, delta);
      controller.setChanged();
    }
  }

  @Override
  public boolean onlyOpCanSetNbt() {
    return true;
  }

  @Override
  public ClientboundBlockEntityDataPacket getUpdatePacket() {
    return ClientboundBlockEntityDataPacket.create(this);
  }

  @Override
  public CompoundTag getUpdateTag(HolderLookup.Provider provider) {
    var t = new CompoundTag();
    t.putString("display", appearance);
    t.putBoolean("on", active);
    t.putIntArray("ports", portModes.clone());
    return t;
  }

  @Override
  protected void saveAdditional(CompoundTag t, HolderLookup.Provider provider) {
    super.saveAdditional(t, provider);
    NonNullList<ItemStack> stacks =
        NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
    for (int i = 0; i < stacks.size(); i++) stacks.set(i, stack(i));
    ContainerHelper.saveAllItems(t, stacks, provider);
    if (placedBy != null) t.putUUID("by", placedBy);
    if (worker != null) t.putUUID("worker", worker);
    t.putString("display", appearance);
    t.putInt("energy", energy);
    t.putInt("water", water);
    t.putInt("priority", priority);
    t.putInt("elapsed", elapsed);
    t.putInt("selected", selected);
    t.putInt("boost", boostTicks);
    t.putString("recipe", recipe);
    t.putString("filter", filter);
    t.putLong("fuel", fuel);
    t.putInt("factor", fuelFactor);
    t.putBoolean("off", !enabled);
    t.putBoolean("waiting", !refilling);
    t.putBoolean("controlled", controlled);
    t.putInt("min", min);
    t.putInt("max", max);
    t.putString("target", target);
    t.putLongArray("watched", watched.clone());
    t.putIntArray("ports", portModes.clone());
    if (control != null) {
      t.put("stats", stats.save());
      t.putInt("mode", control.mode.ordinal());
    }
  }

  @Override
  protected void loadAdditional(CompoundTag t, HolderLookup.Provider provider) {
    super.loadAdditional(t, provider);
    appearance = t.getString("display");
    active = t.getBoolean("on");
    if (t.getIntArray("ports").length == 6) portModes = t.getIntArray("ports").clone();
    if (!t.contains("energy")) return;
    NonNullList<ItemStack> stacks =
        NonNullList.withSize(inventory.getContainerSize(), ItemStack.EMPTY);
    ContainerHelper.loadAllItems(t, stacks, provider);
    for (int i = 0; i < stacks.size(); i++) inventory.setItem(i, stacks.get(i));
    placedBy = t.hasUUID("by") ? t.getUUID("by") : null;
    worker = t.hasUUID("worker") ? t.getUUID("worker") : null;
    energy = Math.max(0, t.getInt("energy"));
    water = Math.max(0, t.getInt("water"));
    priority = Math.clamp(t.getInt("priority"), 1, 3);
    elapsed = t.getInt("elapsed");
    selected = t.getInt("selected");
    boostTicks = t.getInt("boost");
    recipe = t.getString("recipe");
    filter = t.getString("filter");
    fuel = Math.max(0, t.getLong("fuel"));
    fuelFactor = Math.clamp(t.getInt("factor"), 1, 400);
    enabled = !t.getBoolean("off");
    refilling = !t.getBoolean("waiting");
    min = t.getInt("min");
    max = t.getInt("max");
    target = t.getString("target");
    watched = t.getLongArray("watched").clone();
    controlled = t.getBoolean("controlled") && max > min && min >= 0;
    if (control != null) {
      stats.load(t.getCompound("stats"));
      control.mode = Dispatch.Mode.values()[Math.clamp(t.getInt("mode"), 0, 2)];
    }
  }
}
