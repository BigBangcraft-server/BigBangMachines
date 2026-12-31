package com.bigbangcraft.machines;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

final class Control {
  final Plant hub;
  Dispatch.Mode mode = Dispatch.Mode.WEIGHTED;
  boolean online;
  List<Plant> members = List.of();
  List<BlockPos> stores = List.of();

  Control(Plant hub) {
    this.hub = hub;
  }

  void evaluate(Plant machine) {
    machine.paused = machine.controlled;
    if (!machine.controlled) return;
    if (!online || machine.watched.length == 0) {
      machine.mark("Aguardando controle", false);
      return;
    }
    var world = hub.world();
    int count = 0;
    for (long ref : machine.watched) {
      BlockPos at = BlockPos.of(ref);
      if (!stores.contains(at) || !world.hasChunkAt(at)) {
        machine.mark("Estoque indisponível", false);
        return;
      }
      var be = world.getBlockEntity(at);
      Container chest =
          be instanceof ChestBlockEntity vanilla
              ? vanilla
              : be instanceof Plant n && n.kind == Kind.CHEST ? n.inventory : null;
      if (chest == null) {
        machine.mark("Estoque indisponível", false);
        return;
      }
      for (int i = 0; i < chest.getContainerSize(); i++) {
        var s = chest.getItem(i);
        if (!s.isEmpty() && Parts.id(s.getItem()).equals(machine.target)) count += s.getCount();
      }
    }
    machine.refilling = Dispatch.refill(machine.refilling, count, machine.min, machine.max);
    machine.paused = !machine.refilling;
    if (machine.paused) machine.mark("Estoque completo", false);
  }
}
