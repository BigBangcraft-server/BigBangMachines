package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Kind.*;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import java.nio.file.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.*;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Compiled only into QA artifacts, never shipped. */
public final class Showroom implements ClientModInitializer {
  int step, wait;
  volatile boolean ready;
  final BlockPos focus = new BlockPos(0, 80, 0);

  @Override
  public void onInitializeClient() {
    if (Boolean.getBoolean("bbm.qa")) ClientTickEvents.END_CLIENT_TICK.register(this::tick);
  }

  static Plant block(ServerPlayer p, BlockPos pos, Kind k) {
    var state = Machines.BLOCKS.get(k).defaultBlockState();
    if (!k.conduit()) state = state.setValue(MachineBlock.FACING, Direction.SOUTH);
    else state = Block.updateFromNeighbourShapes(state, p.serverLevel(), pos);
    p.serverLevel().setBlockAndUpdate(pos, state);
    var n = (Plant) p.serverLevel().getBlockEntity(pos);
    n.placedBy = p.getUUID();
    return n;
  }

  void setUp(ServerPlayer p) {
    var w = p.serverLevel();
    w.setDayTime(1200);
    w.setWeatherParameters(50000, 0, false, false);
    for (int x = -17; x <= 17; x++)
      for (int z = -14; z <= 9; z++)
        w.setBlockAndUpdate(
            focus.offset(x, -1, z),
            (Math.floorMod(x, 4) == 0 || Math.floorMod(z, 4) == 0
                    ? Blocks.POLISHED_ANDESITE
                    : Blocks.SMOOTH_STONE)
                .defaultBlockState());
    for (int i = 0; i < 32; i++) {
      var q = focus.offset((i % 8) * 2 - 8, i / 8, -3 - (i / 8) * 2);
      for (int y = 0; y <= i / 8; y++)
        w.setBlockAndUpdate(q.below(y + 1), Blocks.DEEPSLATE_TILES.defaultBlockState());
      block(p, q, Kind.values()[i]);
    }
    var g = block(p, focus.west(2), THERMAL);
    block(p, focus.west(), CABLE);
    var m = block(p, focus, CRUSHER);
    block(p, focus.east(), PIPE);
    var c = block(p, focus.east(2), CONTROLLER);
    g.inventory.setItem(0, new ItemStack(Items.COAL, 64));
    m.inventory.setItem(0, new ItemStack(Items.RAW_IRON, 64));
    String[] species = {"charmander", "geodude", "abra", "squirtle", "bulbasaur", "pidgey"};
    var party = Cobblemon.INSTANCE.getStorage().getParty(p);
    for (int i = 0; i < 6; i++)
      party.set(i, PokemonProperties.Companion.parse(species[i] + " level=45").create());
    if (!Workers.instance.assign(g, p, 0)
        || !Workers.instance.assign(m, p, 1)
        || !Workers.instance.assign(c, p, 2)) throw new AssertionError("Operadores");
    var packed = block(p, focus.east(5), CHEST);
    packed.inventory.setItem(0, new ItemStack(Items.DIAMOND, 7));
    var parcel = Shipments.of(p.serverLevel()).pack(packed);
    p.getInventory().setItem(13, parcel);
    p.getInventory().setItem(14, parcel.copy());
    w.removeBlock(packed.pos(), false);
    p.getAbilities().flying = true;
    p.onUpdateAbilities();
    p.teleportTo(.5, 83, -0.5 + 7);
    p.connection.teleport(-.5, 84, 6.5, 180, 17);
    ready = true;
  }

  void shot(Minecraft mc, String name) {
    Screenshot.grab(
        mc.gameDirectory,
        name + ".png",
        mc.getMainRenderTarget(),
        x -> System.out.println("BBM QA " + x.getString()));
  }

  void tick(Minecraft mc) {
    if (wait-- > 0 || mc.getOverlay() != null) return;
    if (step == 0 && mc.screen instanceof TitleScreen) {
      step = 1;
      if (Files.exists(Path.of("first.ok"))) {
        mc.createWorldOpenFlows()
            .openWorld(
                "Mostruario",
                () -> {
                  throw new AssertionError("Reabertura cancelada");
                });
        return;
      }
      var settings =
          new LevelSettings(
              "Mostruario",
              GameType.CREATIVE,
              false,
              Difficulty.PEACEFUL,
              true,
              new GameRules(),
              WorldDataConfiguration.DEFAULT);
      mc.createWorldOpenFlows()
          .createFreshLevel(
              "Mostruario",
              settings,
              new WorldOptions(123L, false, false),
              a ->
                  a.registryOrThrow(Registries.WORLD_PRESET)
                      .getOrThrow(WorldPresets.FLAT)
                      .createWorldDimensions(),
              mc.screen);
      return;
    }
    if (mc.player == null || mc.level == null || mc.getSingleplayerServer() == null) return;
    var server = mc.getSingleplayerServer();
    var id = mc.player.getUUID();
    if (step == 1) {
      mc.setScreen(null);
      mc.options.hideGui = true;
      step = 2;
      wait = 100;
      if (Files.exists(Path.of("first.ok"))) {
        step = 9;
        ready = true;
        return;
      }
      server.execute(() -> setUp(server.getPlayerList().getPlayer(id)));
      return;
    }
    if (!ready) return;
    if (mc.screen != null && !(mc.screen instanceof ConsoleScreen)) mc.setScreen(null);
    switch (step) {
      case 2 -> {
        shot(mc, "galeria");
        server.execute(
            () ->
                server.getPlayerList().getPlayer(id).connection.teleport(-.4, 80.5, 3.8, 195, 18));
        wait = 55;
        step = 3;
      }
      case 3 -> {
        shot(mc, "linha");
        mc.getToasts().clear();
        server.execute(
            () -> {
              var p = server.getPlayerList().getPlayer(id);
              ConsoleMenu.open(p, (Plant) p.serverLevel().getBlockEntity(focus));
            });
        wait = 35;
        step = 4;
      }
      case 4 -> {
        if (!(mc.screen instanceof ConsoleScreen s) || s.getMenu().display.length < 14)
          throw new AssertionError("Painel ausente");
        shot(mc, "painel");
        mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId, 7);
        wait = 12;
        step = 40;
      }
      case 40 -> {
        if (!(mc.screen instanceof ConsoleScreen s) || !s.getMenu().display[2].equals("Desligada"))
          throw new AssertionError("Desligamento remoto");
        mc.gameMode.handleInventoryButtonClick(s.getMenu().containerId, 7);
        wait = 12;
        step = 41;
      }
      case 41 -> {
        if (!(mc.screen instanceof ConsoleScreen s) || !s.getMenu().display[2].equals("Ligada"))
          throw new AssertionError("Retomada");
        mc.player.closeContainer();
        wait = 12;
        step = 5;
      }
      case 5 -> {
        server.execute(
            () -> {
              var p = server.getPlayerList().getPlayer(id);
              ConsoleMenu.open(p, (Plant) p.serverLevel().getBlockEntity(focus.east(2)));
            });
        wait = 35;
        step = 6;
      }
      case 6 -> {
        if (!(mc.screen instanceof ConsoleScreen s) || s.getMenu().display.length < 42)
          throw new AssertionError("Controlador ausente");
        shot(mc, "controle");
        mc.player.closeContainer();
        wait = 30;
        step = 7;
      }
      case 7 -> {
        try {
          Files.writeString(Path.of("first.ok"), "ok");
        } catch (Exception e) {
          throw new RuntimeException(e);
        }
        step = 8;
        mc.stop();
      }
      case 9 -> {
        step = 10;
        ready = false;
        server.execute(
            () -> {
              var p = server.getPlayerList().getPlayer(id);
              var n = (Plant) p.serverLevel().getBlockEntity(focus);
              var j = Workers.instance.at(n);
              if (j == null || n.stack(4).getCount() < 3 || !j.owner.equals(id))
                throw new AssertionError("Falha de persistência");
              Workers.instance.release(n);
              Workers.instance.release(n);
              if (Cobblemon.INSTANCE.getStorage().getPC(p).get(j.id) == null
                  || Cobblemon.INSTANCE.getStorage().getParty(p).get(j.id) != null)
                throw new AssertionError("Devolução após reinício");
              var a = block(p, focus.east(5), CHEST);
              var b = block(p, focus.east(6), CHEST);
              var cargo = Shipments.of(p.serverLevel());
              if (!cargo.restore(a, p.getInventory().getItem(13))
                  || cargo.restore(b, p.getInventory().getItem(14))
                  || a.stack(0).getCount() != 7
                  || !b.inventory.isEmpty()) throw new AssertionError("Recibo após reinício");
              System.out.println("BBM QA RESTART OK");
              ready = true;
            });
      }
      case 10 -> {
        try {
          Files.writeString(Path.of("qa.ok"), "ok");
        } catch (Exception e) {
          throw new RuntimeException(e);
        }
        step = 11;
        mc.stop();
      }
    }
  }
}
