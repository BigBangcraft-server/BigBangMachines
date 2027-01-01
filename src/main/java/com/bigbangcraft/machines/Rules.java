package com.bigbangcraft.machines;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.world.item.Item;

final class Rules {
  static Rules current;
  final Map<Kind, Spec> specs = new EnumMap<>(Kind.class);
  final Map<Item, Integer> foods = new IdentityHashMap<>();
  final Map<String, Integer> abilities = new HashMap<>();
  final int maxNodes,
      period,
      itemRate,
      fluidRate,
      energyRate,
      staminaLevel,
      friendship,
      ivBonus,
      maxBoost,
      pumpFlow,
      irrigation,
      nodeLimit,
      perCycle,
      tankSize,
      buffer,
      battery,
      controllerRange;
  final List<String> metals;
  final Book book;

  record Spec(List<String> types, int power, int seconds, List<Fuel> fuels) {}

  record Fuel(Item item, int units, int ticks, int powerPercent) {}

  static Spec of(Kind k) {
    return current.specs.get(k);
  }

  static void reload() {
    var file = FabricLoader.getInstance().getConfigDir().resolve("bigbangmachines/config.toml");
    try {
      Files.createDirectories(file.getParent());
      if (!Files.exists(file))
        try (var in = Rules.class.getResourceAsStream("/bigbangmachines.toml")) {
          Files.copy(Objects.requireNonNull(in), file);
        }
      try (var in = Files.newBufferedReader(file)) {
        current = new Rules(new TomlParser().parse(in));
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private static int read(UnmodifiableConfig c, String key, int def, int min, int max) {
    Object raw = c.getOrElse(key, def);
    if (!(raw instanceof Number n)
        || n.doubleValue() != n.intValue()
        || n.intValue() < min
        || n.intValue() > max) throw new IllegalArgumentException("Valor inválido em " + key);
    return n.intValue();
  }

  private static int positive(String value, int max) {
    int n = Integer.parseInt(value);
    if (n <= 0 || n > max) throw new IllegalArgumentException(value);
    return n;
  }

  Rules(UnmodifiableConfig c) {
    period = read(c, "network.period", 10, 2, 20);
    maxNodes = read(c, "network.max_nodes", 192, 4, 512);
    nodeLimit = read(c, "network.max_machines", 64, 2, 128);
    perCycle = read(c, "network.budget", 4096, 128, 32768);
    itemRate = read(c, "network.items", 8, 1, 64);
    fluidRate = read(c, "network.water", 1000, 1, 16000);
    energyRate = read(c, "network.power", 4096, 1, 100000);
    controllerRange = read(c, "network.range", 48, 4, 96);
    staminaLevel = read(c, "bonus.level", 35, 0, 100);
    friendship = read(c, "bonus.friendship", 25, 0, 100);
    ivBonus = read(c, "bonus.iv", 20, 0, 100);
    maxBoost = read(c, "bonus.max", 100, 0, 200);
    pumpFlow = read(c, "water.pump", 1000, 1, 8000);
    irrigation = read(c, "water.irrigation", 100, 1, 1000);
    tankSize = read(c, "water.tank", 64000, 16000, 500000);
    buffer = read(c, "energy.buffer", 16000, 4096, 1000000);
    battery = read(c, "energy.battery", 256000, 4096, 4000000);
    List<String> f = c.get("food.items");
    for (String line : f) {
      var pair = line.split("=");
      foods.put(Parts.item(pair[0]), positive(pair[1], 100));
    }
    List<String> a = c.get("bonus.abilities");
    for (String line : a) {
      var pair = line.split("=");
      abilities.put(pair[0], positive(pair[1], 100));
    }
    metals = List.copyOf(c.<List<String>>get("recipes.metals"));
    if (!List.of("iron", "copper", "gold").containsAll(metals))
      throw new IllegalArgumentException("Metal sem receita válida");
    for (Kind k : Kind.values()) {
      String p = "machines." + k.id + ".";
      List<String> types = c.getOrElse(p + "types", k.types);
      if (k.worker()
          && (types.isEmpty()
              || types.size() > 18
              || types.stream().anyMatch(t -> !t.matches("[a-z_]{1,32}"))))
        throw new IllegalArgumentException(p + "types");
      String tier =
          c.getOrElse(p + "tier", k.hours == 8 ? "light" : k.hours == 2 ? "heavy" : "normal");
      if (!List.of("light", "normal", "heavy").contains(tier))
        throw new IllegalArgumentException(tier);
      int seconds =
          read(
              c,
              p + "seconds",
              read(c, "stamina." + tier, Math.max(1, k.hours) * 3600, 1, 604800),
              1,
              604800);
      int power = read(c, p + "power", Math.abs(k.power), k.power == 0 ? 0 : 1, 10000);
      if (k.power < 0 && power > buffer)
        throw new IllegalArgumentException("Potência maior que a reserva em " + k.id);
      List<Fuel> fuels = new ArrayList<>();
      if (k.generator()) {
        for (String line : c.<List<String>>get(p + "fuels")) {
          var v = line.split(",");
          boolean water = v[0].equals("water");
          if (water && k != Kind.HYDRAULIC
              || k == Kind.HYDRAULIC && !water && !v[0].equals("bigbangmachines:pressurized_water"))
            throw new IllegalArgumentException(line);
          fuels.add(
              new Fuel(
                  water ? null : Parts.item(v[0]),
                  positive(v[1], water ? 16000 : 64),
                  positive(v[2], 720000),
                  positive(v[3], 400)));
        }
        if (fuels.isEmpty()) throw new IllegalArgumentException(p + "fuels");
      }
      specs.put(k, new Spec(List.copyOf(types), power, seconds, List.copyOf(fuels)));
    }
    book = new Book(this, c);
  }
}
