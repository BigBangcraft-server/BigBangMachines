package com.bigbangcraft.machines;

import java.util.UUID;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.saveddata.SavedData;

/** Server-owned contents with a one-use, world-scoped pickup receipt. */
final class Shipments extends SavedData {
  private final CompoundTag records;

  private Shipments(CompoundTag records) {
    this.records = records;
  }

  static Shipments of(ServerLevel world) {
    return world
        .getServer()
        .overworld()
        .getDataStorage()
        .computeIfAbsent(
            new Factory<>(() -> new Shipments(new CompoundTag()), (t, p) -> new Shipments(t), null),
            "bigbangmachines_cargo");
  }

  @Override
  public CompoundTag save(CompoundTag tag, HolderLookup.Provider provider) {
    return records.copy();
  }

  ItemStack pack(Plant node) {
    ItemStack result = new ItemStack(node.getBlockState().getBlock());
    var data = node.saveCustomOnly(node.world().registryAccess());
    data.remove("worker");
    data.remove("display");
    data.remove("by");
    // Unlink addresses: permissions and targets must be re-evaluated after moving.
    data.remove("watched");
    data.putString("kind", node.kind.id);
    UUID key = UUID.randomUUID();
    records.put(key.toString(), data);
    setDirty();
    var receipt = new CompoundTag();
    receipt.putUUID("cargo", key);
    result.set(DataComponents.CUSTOM_DATA, CustomData.of(receipt));
    return result;
  }

  boolean restore(Plant node, ItemStack item) {
    CompoundTag tag = item.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    if (!tag.hasUUID("cargo")) return false;
    String key = tag.getUUID("cargo").toString();
    if (!records.contains(key)) return false;
    CompoundTag data = records.getCompound(key);
    if (!node.kind.id.equals(data.getString("kind"))) return false;
    node.loadCustomOnly(data.copy(), node.world().registryAccess());
    records.remove(key);
    setDirty();
    node.setChanged();
    return true;
  }
}
