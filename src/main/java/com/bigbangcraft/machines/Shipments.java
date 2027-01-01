package com.bigbangcraft.machines;

import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

/** Contents stay server-side. Atomically consume the receipt before exposing any restored items. */
final class Shipments {
  private final Path directory;

  private Shipments(Path directory) {
    this.directory = directory;
  }

  static Shipments of(ServerLevel world) {
    return new Shipments(
        world.getServer().getWorldPath(LevelResource.ROOT).resolve("bigbangmachines/cargo"));
  }

  ItemStack pack(Plant node) {
    if (node.packed || !node.world().getServer().isSameThread()) return ItemStack.EMPTY;
    ItemStack result = new ItemStack(node.getBlockState().getBlock());
    CompoundTag data = node.saveCustomOnly(node.world().registryAccess());
    data.remove("worker");
    data.remove("display");
    data.remove("by");
    data.putString("dimension", node.world().dimension().location().toString());
    data.putString("kind", node.kind.id);
    UUID key = UUID.randomUUID();
    try {
      Files.createDirectories(directory);
      Path temp = Files.createTempFile(directory, ".packing-", ".tmp");
      try {
        NbtIo.writeCompressed(data, temp);
        try (var file = FileChannel.open(temp, StandardOpenOption.WRITE)) {
          file.force(true);
        }
        Files.move(temp, directory.resolve(key + ".nbt"), StandardCopyOption.ATOMIC_MOVE);
      } finally {
        Files.deleteIfExists(temp);
      }
    } catch (IOException e) {
      throw new UncheckedIOException("Falha ao preservar a carga", e);
    }
    var receipt = new CompoundTag();
    receipt.putUUID("cargo", key);
    node.packed = true;
    result.set(DataComponents.CUSTOM_DATA, CustomData.of(receipt));
    return result;
  }

  boolean restore(Plant node, ItemStack item) {
    if (!node.world().getServer().isSameThread()
        || node.worker != null
        || node.packed
        || !node.inventory.isEmpty()
        || !item.is(node.getBlockState().getBlock().asItem())) return false;
    var receipt = item.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
    if (!receipt.hasUUID("cargo")) return false;
    var id = receipt.getUUID("cargo");
    Path file = directory.resolve(id + ".nbt"), consumed = directory.resolve(id + ".redeemed");
    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) return false;
    try {
      var data = NbtIo.readCompressed(file, NbtAccounter.create(64L << 20));
      if (!node.kind.id.equals(data.getString("kind"))) return false;
      if (!node.world().dimension().location().toString().equals(data.getString("dimension")))
        data.remove("watched");
      Files.move(file, consumed, StandardCopyOption.ATOMIC_MOVE);
      node.loadCustomOnly(data, node.world().registryAccess());
      node.setChanged();
    } catch (IOException e) {
      LoggerFactory.getLogger("BigBangMachines/Cargo")
          .error("Carga bloqueada para revisão {}", id, e);
      return false;
    }
    try {
      Files.delete(consumed);
    } catch (IOException e) {
      LoggerFactory.getLogger("BigBangMachines/Cargo").warn("Recibo já utilizado {}", id, e);
    }
    return true;
  }
}
