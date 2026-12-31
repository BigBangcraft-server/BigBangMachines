package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Kind.*;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import java.util.*;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.Blocks;

public class FactoryTests implements FabricGameTest {
  static Plant add(GameTestHelper h, Kind kind, int x, int z) {
    var pos = new BlockPos(x, 2, z);
    h.setBlock(pos, Machines.BLOCKS.get(kind));
    return (Plant) h.getLevel().getBlockEntity(h.absolutePos(pos));
  }

  static void assign(GameTestHelper h, ServerPlayer p, Plant n, String name) {
    var mon = PokemonProperties.Companion.parse(name + " level=30").create();
    var party = Cobblemon.INSTANCE.getStorage().getParty(p);
    party.set(0, mon);
    h.assertTrue(
        Workers.instance.assign(n, p, 0),
        "Depósito "
            + name
            + " em "
            + n.kind
            + " • "
            + Access.check(n.world(), n.pos(), p.getUUID(), false));
    h.assertTrue(party.get(0) == null && n.worker.equals(mon.getUuid()), "Vínculo exclusivo");
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void registry(GameTestHelper h) {
    for (Kind k : Kind.values()) {
      h.assertTrue(Machines.BLOCKS.get(k) != null, k.id);
      if (k.processor())
        h.assertTrue(!Rules.current.book.table.get(k).isEmpty(), k.id + " sem receitas");
    }
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void receipt(GameTestHelper h) {
    var n = add(h, CRUSHER, 1, 1);
    n.energy = 700;
    n.elapsed = 2300;
    n.inventory.setItem(0, new ItemStack(Items.RAW_GOLD, 9));
    n.inventory.setItem(6, new ItemStack(Parts.part("speed_module")));
    var s = Shipments.of(n.world());
    var it = s.pack(n);
    h.setBlock(1, 2, 1, Blocks.AIR);
    var b = add(h, CRUSHER, 1, 1);
    h.assertTrue(
        s.restore(b, it.copy())
            && b.energy == 700
            && b.elapsed == 2300
            && b.stack(0).getCount() == 9
            && b.module("speed"),
        "Transporte");
    var copy = add(h, CRUSHER, 2, 1);
    h.assertTrue(!s.restore(copy, it) && copy.inventory.isEmpty(), "Recibo repetido");
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void custody(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    var n = add(h, WIND, 1, 1);
    assign(h, p, n, "charizard");
    var j = Workers.instance.at(n);
    j.stamina = .25;
    var food = new ItemStack(Parts.part("feed"), 2);
    h.assertTrue(
        Workers.instance.feed(n, p, food) && food.getCount() == 1 && j.stamina == .5,
        "Alimentação manual");
    Workers.instance.release(n);
    Workers.instance.release(n);
    var pc = Cobblemon.INSTANCE.getStorage().getPC(p);
    h.assertTrue(pc.get(j.id) != null && n.worker == null, "Retorno ao PC");
    h.assertTrue(
        pc.get(j.id).getPersistentData().getDouble("BigBangMachinesStamina") == .5,
        "Desgaste preservado");
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 350)
  public void cable(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    var g = add(h, THERMAL, 1, 1);
    add(h, CABLE, 2, 1);
    var n = add(h, CRUSHER, 3, 1);
    assign(h, p, g, "charmander");
    assign(h, p, n, "geodude");
    g.inventory.setItem(0, new ItemStack(Items.COAL, 2));
    n.inventory.setItem(0, new ItemStack(Items.RAW_IRON, 5));
    h.runAfterDelay(
        225,
        () -> {
          h.assertTrue(
              n.stack(4).is(Parts.part("iron_dust"))
                  && n.stack(4).getCount() == 6
                  && n.stack(0).getCount() == 1,
              "Três pós por par • " + n.status + " / " + g.status + " / " + n.stack(4));
          double stamina = Workers.instance.at(n).stamina;
          long fuel = g.fuel;
          h.runAfterDelay(
              30,
              () -> {
                h.assertTrue(
                    g.fuel == fuel && fuel > 0 && Workers.instance.at(n).stamina == stamina,
                    "Espera sem desgaste");
                h.succeed();
              });
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 180)
  public void pump(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    var n = add(h, PUMP, 1, 1);
    n.energy = 2000;
    assign(h, p, n, "squirtle");
    for (int x = 1; x <= 2; x++)
      for (int z = 1; z <= 2; z++)
        h.setBlock(x, 1, z, x == 2 && z == 2 ? Blocks.STONE : Blocks.WATER);
    h.runAfterDelay(
        30,
        () -> {
          h.assertTrue(n.energy == 2000 && n.water == 0, "Fonte incompleta");
          h.setBlock(2, 1, 2, Blocks.WATER);
          h.runAfterDelay(
              60,
              () -> {
                h.assertTrue(
                    n.water >= 1000 && n.energy < 2000 && new Operations(n).source(),
                    "Captação • " + n.status);
                h.succeed();
              });
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 100)
  public void pipe(GameTestHelper h) {
    h.setBlock(1, 2, 1, Blocks.CHEST);
    var chest =
        (net.minecraft.world.Container)
            h.getLevel().getBlockEntity(h.absolutePos(new BlockPos(1, 2, 1)));
    chest.setItem(0, new ItemStack(Items.RAW_IRON, 8));
    var pipe = add(h, PIPE, 2, 1);
    var a = add(h, CRUSHER, 3, 1);
    var b = add(h, CRUSHER, 2, 2);
    h.runAfterDelay(
        20,
        () -> {
          h.assertTrue(chest.getItem(0).getCount() == 8, "Extração não autorizada");
          pipe.portModes[Direction.WEST.ordinal()] = 2;
          h.runAfterDelay(
              20,
              () -> {
                h.assertTrue(
                    chest.isEmpty() && a.stack(0).getCount() == 4 && b.stack(0).getCount() == 4,
                    "Divisão igual");
                h.succeed();
              });
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 300)
  public void advancedLine(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var a = add(h, PURIFIER, 1, 1);
    add(h, PIPE, 2, 1);
    var b = add(h, CRUSHER, 3, 1);
    add(h, PIPE, 4, 1);
    var c = add(h, FURNACE, 5, 1);
    assign(h, p, a, "squirtle");
    assign(h, p, b, "geodude");
    assign(h, p, c, "charmander");
    a.energy = b.energy = c.energy = 16000;
    a.water = 250;
    a.inventory.setItem(0, new ItemStack(Items.RAW_GOLD));
    h.runAfterDelay(
        280,
        () -> {
          h.assertTrue(
              c.stack(4).is(Items.GOLD_INGOT) && c.stack(4).getCount() == 2 && a.water == 0,
              "2× • " + a.status + " / " + b.status + " / " + c.status + " / " + c.stack(4));
          h.assertTrue(
              !a.accepts(c.stack(4))
                  && !b.accepts(c.stack(4))
                  && !a.accepts(new ItemStack(Parts.part("gold_dust"))),
              "Sem reciclagem de metais");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 180)
  public void pending(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var other = h.makeMockServerPlayerInLevel();
    var pc = Cobblemon.INSTANCE.getStorage().getPC(p);
    pc.resize(1, false, x -> kotlin.Unit.INSTANCE);
    var first = PokemonProperties.Companion.parse("rattata").create();
    pc.add(first);
    for (int i = 1; i < 30; i++) pc.add(PokemonProperties.Companion.parse("rattata").create());
    h.assertTrue(pc.getFirstAvailablePosition() == null, "PC de teste cheio");
    var n = add(h, BIO, 1, 1);
    assign(h, p, n, "bulbasaur");
    var id = n.worker;
    Workers.instance.release(n);
    h.assertTrue(n.worker == null && pc.get(id) == null, "Vaga liberada");
    assign(h, other, n, "chikorita");
    var next = n.worker;
    pc.remove(first);
    h.runAfterDelay(
        40,
        () -> {
          h.assertTrue(
              pc.get(id) != null
                  && next.equals(n.worker)
                  && Cobblemon.INSTANCE.getStorage().getPC(other).get(id) == null,
              "Entrega ao dono e novo posto intacto");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, timeoutTicks = 220)
  public void controller(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var hub = add(h, CONTROLLER, 1, 1);
    add(h, CABLE, 2, 1);
    var a = add(h, FURNACE, 3, 1);
    var store = add(h, CHEST, 2, 2);
    assign(h, p, hub, "abra");
    assign(h, p, a, "charmander");
    a.controlled = true;
    a.watched = new long[] {store.pos().asLong()};
    a.target = "minecraft:iron_ingot";
    a.min = 2;
    a.max = 8;
    store.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 8));
    a.energy = 16000;
    a.inventory.setItem(0, new ItemStack(Items.RAW_IRON, 5));
    h.runAfterDelay(
        20,
        () -> {
          h.assertTrue(a.paused && !a.refilling && a.energy == 16000, "Limite máximo");
          store.inventory.removeItem(0, 3);
          h.runAfterDelay(
              20,
              () -> {
                h.assertTrue(a.paused && !a.refilling && a.energy == 16000, "Histerese");
                store.inventory.removeItem(0, 3);
                h.runAfterDelay(
                    20,
                    () -> {
                      h.assertTrue(a.refilling && a.active && a.energy < 16000, "Limite mínimo");
                      int energy = a.energy;
                      Workers.instance.release(hub);
                      h.runAfterDelay(
                          30,
                          () -> {
                            h.assertTrue(a.paused && energy == a.energy, "Controlador inativo");
                            h.succeed();
                          });
                    });
              });
        });
  }
}
