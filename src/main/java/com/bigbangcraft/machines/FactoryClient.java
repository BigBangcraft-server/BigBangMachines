package com.bigbangcraft.machines;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;

public final class FactoryClient implements ClientModInitializer {
  @Override
  public void onInitializeClient() {
    MenuScreens.register(ConsoleMenu.TYPE, ConsoleScreen::new);
    BlockEntityRenderers.register(Machines.TYPE, c -> new WorkerRenderer());
    ClientPlayNetworking.registerGlobalReceiver(
        ConsoleMenu.Snapshot.ID,
        (packet, c) -> {
          if (c.player().containerMenu instanceof ConsoleMenu menu
              && menu.containerId == packet.window()) menu.display = packet.text().split("\n", -1);
        });
  }
}
