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
    h.assertTrue(s.pack(n).isEmpty(), "Segunda embalagem bloqueada");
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

  @GameTest(template = EMPTY_STRUCTURE, batch = "ftb", timeoutTicks = 160)
  public void claims(GameTestHelper h) {
    var employee = h.makeMockServerPlayerInLevel();
    var owner = h.makeMockServerPlayerInLevel();
    var n = add(h, CRUSHER, 1, 1);
    assign(h, employee, n, "geodude");
    var id = n.worker;
    var w = n.world();
    var a = n.pos();
    var manager = dev.ftb.mods.ftbchunks.api.FTBChunksAPI.api().getManager();
    var data = manager.getOrCreateData(owner);
    var key =
        new dev.ftb.mods.ftblibrary.math.ChunkDimPos(w.dimension(), a.getX() >> 4, a.getZ() >> 4);
    data.getTeam()
        .setProperty(
            dev.ftb.mods.ftbchunks.api.FTBChunksProperties.BLOCK_INTERACT_MODE,
            dev.ftb.mods.ftbteams.api.property.PrivacyMode.PRIVATE);
    data.setExtraClaimChunks(4);
    var result = data.claim(owner.createCommandSourceStack(), key, false);
    h.assertTrue(result.isSuccess(), "Claim de teste " + result);
    h.assertTrue(!Access.can(employee, n) && Access.can(owner, n), "Acesso pela equipe");
    h.runAfterDelay(
        60,
        () -> {
          h.assertTrue(
              n.worker == null && Cobblemon.INSTANCE.getStorage().getPC(employee).get(id) != null,
              "Revogação automática");
          data.unclaim(owner.createCommandSourceStack(), key, false);
          h.assertTrue(Access.can(employee, n), "Área livre");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = "safety")
  public void blastAndBreak(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
    var n = add(h, FURNACE, 3, 3);
    var w = n.world();
    var q = n.pos();
    assign(h, p, n, "charmander");
    var id = n.worker;
    n.inventory.setItem(0, new ItemStack(Items.RAW_GOLD, 5));
    n.elapsed = 200;
    w.explode(
        null,
        q.getX() + .5,
        q.getY() + .6,
        q.getZ() + .5,
        1.2f,
        net.minecraft.world.level.Level.ExplosionInteraction.TNT);
    h.assertTrue(
        w.getBlockEntity(q) == n && id.equals(n.worker) && n.stack(0).getCount() == 5, "Explosão");
    p.setItemInHand(
        net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.DIAMOND_PICKAXE));
    h.assertTrue(p.gameMode.destroyBlock(q), "Quebra");
    var drops =
        w.getEntitiesOfClass(
            net.minecraft.world.entity.item.ItemEntity.class,
            new net.minecraft.world.phys.AABB(q).inflate(1));
    h.assertTrue(
        drops.size() == 1 && Cobblemon.INSTANCE.getStorage().getPC(p).get(id) != null,
        "Somente um item • " + drops.size());
    var it = drops.getFirst().getItem();
    var next = add(h, FURNACE, 4, 3);
    h.assertTrue(
        Shipments.of(w).restore(next, it)
            && next.worker == null
            && next.elapsed == 200
            && next.stack(0).getCount() == 5,
        "Retomada única");
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void filters(GameTestHelper h) {
    var store = add(h, CHEST, 1, 1);
    var pipe = add(h, FILTER, 2, 1);
    var a = add(h, CRUSHER, 3, 1);
    store.inventory.setItem(0, new ItemStack(Items.RAW_IRON, 8));
    store.inventory.setItem(1, new ItemStack(Items.RAW_GOLD, 8));
    pipe.portModes[Direction.WEST.ordinal()] = 2;
    pipe.filter = "minecraft:raw_gold";
    h.runAfterDelay(
        25,
        () -> {
          h.assertTrue(a.stack(0).is(Items.RAW_GOLD) && store.stack(0).getCount() == 8, "Filtro");
          pipe.portModes[Direction.WEST.ordinal()] = 4;
          pipe.filter = "";
          h.runAfterDelay(
              20,
              () -> {
                h.assertTrue(store.stack(0).getCount() == 8, "Face desativada");
                h.succeed();
              });
        });
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void idleAndPower(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var a = add(h, HYDRAULIC, 1, 1);
    var b = add(h, BATTERY, 3, 1);
    add(h, CABLE, 2, 1);
    assign(h, p, a, "squirtle");
    a.water = 1000;
    b.energy = b.capacity() - 60;
    var job = Workers.instance.at(a);
    var rate = new Operations(a);
    rate.prepare();
    h.runAfterDelay(
        30,
        () -> {
          h.assertTrue(
              b.energy == b.capacity() && a.water == 0 && a.fuel == rate.charge() - 60,
              "Potência parcial");
          double expected =
              1 - Dispatch.fatigue(Rules.current.period, 60, rate.rated, job.endurance());
          h.assertTrue(Math.abs(job.stamina - expected) < 1e-9, "Desgaste proporcional");
          h.succeed();
        });
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void stopped(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var a = add(h, CRUSHER, 1, 1);
    assign(h, p, a, "geodude");
    a.energy = 1000;
    var job = Workers.instance.at(a);
    job.stamina = 0;
    a.inventory.setItem(0, new ItemStack(Items.RAW_COPPER, 2));
    a.inventory.setItem(4, new ItemStack(Items.STONE, 64));
    a.inventory.setItem(5, new ItemStack(Items.STONE, 64));
    h.runAfterDelay(
        20,
        () -> {
          h.assertTrue(
              a.status.contains("alimento") && job.stamina == 0 && a.energy == 1000, "Exausto");
          Workers.instance.feed(a, p, new ItemStack(Parts.part("feed")));
          h.runAfterDelay(
              20,
              () -> {
                h.assertTrue(
                    a.status.contains("cheia") && job.stamina == .25 && a.energy == 1000,
                    "Bloqueado");
                h.succeed();
              });
        });
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = "performance")
  public void scale(GameTestHelper h) {
    var grid = new Grid(h.getLevel());
    var nodes = new LinkedHashSet<Plant>();
    for (int x = 0; x < 8; x++)
      for (int z = 0; z < 8; z++) {
        var n = add(h, (z % 2 == 0 ? CABLE : BATTERY), x, z);
        nodes.add(n);
        grid.track(n);
      }
    for (int i = 0; i < 20; i++) grid.sweep();
    long start = System.nanoTime();
    for (int i = 0; i < 200; i++) grid.sweep();
    System.out.println("BBM QA 64 nodes x 200 cycles ns=" + (System.nanoTime() - start));
    h.assertTrue(nodes.stream().allMatch(n -> n.energy == 0), "Energia fantasma");
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE, batch = "recipes", timeoutTicks = 180)
  public void recipes(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var workers =
        Map.ofEntries(
            Map.entry("rock", "geodude"),
            Map.entry("water", "squirtle"),
            Map.entry("fire", "charmander"),
            Map.entry("fighting", "machop"),
            Map.entry("steel", "magnemite"),
            Map.entry("ground", "diglett"),
            Map.entry("grass", "bulbasaur"),
            Map.entry("poison", "ekans"),
            Map.entry("bug", "caterpie"),
            Map.entry("psychic", "abra"));
    int tested = 0;
    for (Kind k : Kind.values()) {
      if (!k.processor()) continue;
      var n = add(h, k, 1, 1);
      assign(h, p, n, workers.get(k.types.getFirst()));
      var list = Rules.current.book.table.get(k);
      for (int i = 0; i < list.size(); i++) {
        var r = list.get(i);
        n.inventory.clearContent();
        n.selected = i;
        n.water = r.water();
        n.elapsed = 0;
        int slot = 0;
        for (var e : r.inputs().entrySet())
          n.inventory.setItem(slot++, new ItemStack(e.getKey(), e.getValue()));
        for (int t = 0; t <= r.ticks() && n.stack(4).isEmpty(); t += Rules.current.period) {
          n.energy = 16000;
          var op = new Operations(n);
          op.prepare();
          op.process();
        }
        h.assertTrue(
            n.stack(4).is(r.output()) && n.stack(4).getCount() == r.count() && n.water == 0,
            k.id + " -> " + r.key());
        for (int a = 0; a < 4; a++) h.assertTrue(n.stack(a).isEmpty(), "Sobra " + r.key());
        tested++;
      }
      Workers.instance.release(n);
      h.setBlock(1, 2, 1, Blocks.AIR);
    }
    catalogue();
    System.out.println("BBM QA recipes=" + tested);
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void withdrawalByVisitor(GameTestHelper h) {
    var a = h.makeMockServerPlayerInLevel();
    var visitor = h.makeMockServerPlayerInLevel();
    var n = add(h, CRUSHER, 1, 1);
    assign(h, a, n, "geodude");
    var id = n.worker;
    visitor.teleportTo(n.pos().getX() + .5, n.pos().getY() + 1, n.pos().getZ() + .5);
    var menu = new ConsoleMenu(1, visitor.getInventory(), CRUSHER, n);
    h.assertTrue(menu.clickMenuButton(visitor, 6), "Retirada pública");
    var storage = Cobblemon.INSTANCE.getStorage();
    h.assertTrue(
        storage.getPC(a).get(id) != null && storage.getPC(visitor).get(id) == null,
        "Somente o dono");
    h.setBlock(1, 2, 1, Blocks.AIR);
    h.assertTrue(!menu.stillValid(visitor), "Menu obsoleto bloqueado");
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void closedLoop(GameTestHelper h) {
    var p = h.makeMockServerPlayerInLevel();
    var g = add(h, HYDRAULIC, 1, 1);
    var pump = add(h, PUMP, 3, 1);
    add(h, CABLE, 2, 1);
    add(h, DUCT, 1, 2);
    add(h, DUCT, 2, 2);
    add(h, DUCT, 3, 2);
    for (int x = 3; x <= 4; x++) for (int z = 1; z <= 2; z++) h.setBlock(x, 1, z, Blocks.WATER);
    assign(h, p, g, "squirtle");
    assign(h, p, pump, "squirtle");
    g.water = 1000;
    h.runAfterDelay(
        85,
        () -> {
          h.assertTrue(
              g.water >= 1000 && g.fuel > 0 && g.lastGenerated > 0,
              "Bomba repõe a água do gerador");
          h.succeed();
        });
  }

  private static void catalogue() {
    var doc = new StringBuilder("# Catálogo industrial\n\n");
    doc.append(
        "Gerado pelo GameTest a partir das regras padrão do servidor. Tempos em ticks de trabalho"
            + " antes dos bônus. Um balde contém 1.000 mB. A potência em E/t indica a produção dos"
            + " geradores ou o consumo das outras máquinas.\n\n");
    for (var k : Kind.values()) {
      if (!k.worker()) continue;
      var spec = Rules.of(k);
      doc.append("## ").append(k.title).append(" · `").append(k.id).append("`\n\n");
      doc.append(String.join(" ou ", spec.types()))
          .append(" · ")
          .append(spec.seconds() / 3600)
          .append(" h · ")
          .append(spec.power())
          .append(" E/t\n\n");
      if (k.generator()) {
        doc.append("| Recurso | Quantidade | Duração | Potência |\n|---|---:|---:|---:|\n");
        for (var f : spec.fuels())
          doc.append("| ")
              .append(f.item() == null ? "Água (mB)" : Parts.id(f.item()))
              .append(" | ")
              .append(f.units())
              .append(" | ")
              .append(f.ticks())
              .append(" | ")
              .append(f.powerPercent())
              .append("% |\n");
      } else if (k.processor()) {
        doc.append("| Entrada | Água em mB | Saída | Ticks |\n|---|---:|---|---:|\n");
        for (var r : Rules.current.book.table.get(k)) {
          var inputs =
              r.inputs().entrySet().stream()
                  .map(e -> e.getValue() + " × " + Parts.id(e.getKey()))
                  .sorted()
                  .toList();
          doc.append("| ")
              .append(inputs.isEmpty() ? "Só água" : String.join(", ", inputs))
              .append(" | ")
              .append(r.water())
              .append(" | ")
              .append(r.count())
              .append(" × ")
              .append(r.key())
              .append(" | ")
              .append(r.ticks())
              .append(" |\n");
        }
      } else if (k == PUMP)
        doc.append("Capta 1.000 mB a cada 40 ticks sobre quatro fontes em 2 × 2.\n");
      else if (k == IRRIGATOR)
        doc.append(
            "Gasta 100 mB por estágio de cultivo a cada 100 ticks, em 7 × 7 no nível da"
                + " máquina.\n");
      else doc.append("Consulte o [guia de operação](GUIA.md).\n");
      doc.append("\n");
    }
    try {
      java.nio.file.Files.writeString(java.nio.file.Path.of("RECEITAS.md"), doc);
    } catch (java.io.IOException ex) {
      throw new java.io.UncheckedIOException(ex);
    }
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void stockLoss(GameTestHelper h) {
    var c = add(h, CONTROLLER, 1, 1).control;
    var store = add(h, CHEST, 2, 1);
    var n = add(h, CRUSHER, 3, 1);
    var other = add(h, PRESS, 4, 1);
    c.online = true;
    c.stores = List.of(store.pos());
    n.controlled = true;
    n.min = 8;
    n.max = 32;
    n.target = "minecraft:iron_ingot";
    n.watched = new long[] {store.pos().asLong()};
    store.inventory.setItem(0, new ItemStack(Items.IRON_INGOT, 20));
    n.refilling = true;
    c.evaluate(n);
    h.assertTrue(!n.paused, "Reposição iniciada");
    c.stores = List.of();
    c.evaluate(n);
    c.evaluate(other);
    h.assertTrue(n.paused && n.refilling && !other.paused, "Perda seletiva do estoque");
    c.stores = List.of(store.pos());
    c.evaluate(n);
    h.assertTrue(!n.paused, "Retomada da decisão anterior");
    h.succeed();
  }

  @GameTest(template = EMPTY_STRUCTURE)
  public void window(GameTestHelper h) {
    Progress history = new Progress();
    history.count(2000, 0, 10);
    history.count(2059, 0, 1);
    history.count(2060, 0, 4);
    var copy = new Progress();
    copy.load(history.save());
    h.assertTrue(
        copy.totals(2060, 60)[0] == 5
            && copy.totals(2060, 1440)[0] == 15
            && copy.totals(3440, 1440)[0] == 5,
        "Janelas móveis");
    h.succeed();
  }
}
