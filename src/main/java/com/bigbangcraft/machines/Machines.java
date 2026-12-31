package com.bigbangcraft.machines;

import java.util.*;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.block.entity.FabricBlockEntityTypeBuilder;
import net.minecraft.commands.Commands;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class Machines implements ModInitializer {
  public static final String ID = "bigbangmachines";
  public static final Map<Kind, Block> BLOCKS = new EnumMap<>(Kind.class);
  public static BlockEntityType<Plant> TYPE;

  public static ResourceLocation id(String path) {
    return ResourceLocation.fromNamespaceAndPath(ID, path);
  }

  @Override
  public void onInitialize() {
    Parts.register();
    for (Kind k : Kind.values()) {
      var block = k.conduit() ? new MachineBlock.Pipe(k) : new MachineBlock(k);
      Registry.register(BuiltInRegistries.BLOCK, id(k.id), block);
      BLOCKS.put(k, block);
      Registry.register(
          BuiltInRegistries.ITEM, id(k.id), new BlockItem(block, new Item.Properties()));
    }
    TYPE =
        Registry.register(
            BuiltInRegistries.BLOCK_ENTITY_TYPE,
            id("plant"),
            FabricBlockEntityTypeBuilder.create(Plant::new, BLOCKS.values().toArray(Block[]::new))
                .build());
    Registry.register(
        BuiltInRegistries.CREATIVE_MODE_TAB,
        id("industry"),
        FabricItemGroup.builder()
            .icon(() -> new ItemStack(BLOCKS.get(Kind.CRUSHER)))
            .title(Component.literal("BigBangMachines"))
            .displayItems(
                (a, b) -> {
                  BLOCKS.values().forEach(b::accept);
                  Parts.ITEMS.values().forEach(b::accept);
                })
            .build());
    ConsoleMenu.register();
    ServerLifecycleEvents.SERVER_STARTING.register(s -> Rules.reload());
    ServerLifecycleEvents.SERVER_STARTED.register(
        s -> {
          Workers.instance = new Workers(s);
          Grid.attach();
        });
    ServerLifecycleEvents.SERVER_STOPPING.register(
        s -> {
          if (Workers.instance != null) Workers.instance.stop();
        });
    ServerLifecycleEvents.SERVER_STOPPED.register(
        s -> {
          Workers.instance = null;
          Grid.clear();
        });
    ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register(
        (be, w) -> {
          if (be instanceof Plant p) Grid.add(w, p);
        });
    ServerBlockEntityEvents.BLOCK_ENTITY_UNLOAD.register(
        (be, w) -> {
          if (be instanceof Plant p) Grid.remove(w, p);
        });
    PlayerBlockBreakEvents.BEFORE.register(
        (l, player, pos, state, be) ->
            !(be instanceof Plant)
                || !(l instanceof ServerLevel world)
                || Access.check(world, pos, player.getUUID(), true) == Access.Decision.ALLOW);
    ServerTickEvents.END_SERVER_TICK.register(
        s -> {
          if (Workers.instance != null) {
            Workers.instance.tick();
            Grid.tick(s.getTickCount());
          }
        });
    CommandRegistrationCallback.EVENT.register(
        (dispatcher, access, env) ->
            dispatcher.register(
                Commands.literal(ID)
                    .requires(src -> src.hasPermission(2))
                    .then(
                        Commands.literal("reload")
                            .executes(
                                ctx -> {
                                  try {
                                    Rules.reload();
                                    ctx.getSource()
                                        .sendSuccess(
                                            () ->
                                                Component.literal(
                                                    "BigBangMachines • configuração aplicada"),
                                            true);
                                    return 1;
                                  } catch (RuntimeException e) {
                                    ctx.getSource()
                                        .sendFailure(
                                            Component.literal(
                                                "Configuração rejeitada • " + e.getMessage()));
                                    return 0;
                                  }
                                }))));
  }
}
