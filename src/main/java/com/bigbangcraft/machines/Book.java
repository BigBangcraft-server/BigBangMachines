package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Kind.*;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import java.util.*;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Only plain materials enter industrial processes. No bypass through data-bearing items. */
final class Book {
  record Recipe(Map<Item, Integer> inputs, Item output, int count, int ticks, int water) {
    int[] match(List<ItemStack> slots) {
      int[] use = new int[4];
      for (var entry : inputs.entrySet()) {
        int needed = entry.getValue();
        for (int i = 0; i < 4 && needed > 0; i++) {
          ItemStack s = slots.get(i);
          if (s.is(entry.getKey()) && s.getComponentsPatch().isEmpty()) {
            use[i] = Math.min(s.getCount(), needed);
            needed -= use[i];
          }
        }
        if (needed > 0) return null;
      }
      return use;
    }

    String key() {
      return Parts.id(output);
    }
  }

  final Map<Kind, List<Recipe>> table = new EnumMap<>(Kind.class);
  final Map<Kind, Set<Item>> valid = new EnumMap<>(Kind.class);
  private final UnmodifiableConfig config;

  Book(Rules rules, UnmodifiableConfig config) {
    this.config = config;
    for (Kind k : Kind.values()) {
      table.put(k, new ArrayList<>());
      valid.put(k, new HashSet<>());
      for (var fuel : rules.specs.get(k).fuels())
        if (fuel.item() != null) valid.get(k).add(fuel.item());
    }
    for (String m : rules.metals) {
      add(PURIFIER, 80, 250, "@washed_" + m, 1, "raw_" + m);
      add(CRUSHER, 90, 0, "@" + m + "_dust", 3, "2*raw_" + m);
      add(CRUSHER, 60, 0, "@" + m + "_dust", 2, "@washed_" + m);
      add(FURNACE, 70, 0, m + "_ingot", 1, "@" + m + "_dust");
    }
    for (String m : List.of("iron", "copper", "gold")) {
      add(FURNACE, 100, 0, m + "_ingot", 1, "raw_" + m);
      add(PRESS, 80, 0, "@" + m + "_plate", 1, m + "_ingot");
    }
    add(FURNACE, 80, 0, "glass", 1, "sand");
    add(FURNACE, 80, 0, "stone", 1, "cobblestone");
    add(FURNACE, 80, 0, "brick", 1, "clay_ball");
    add(FURNACE, 80, 0, "smooth_stone", 1, "stone");
    add(FURNACE, 80, 0, "charcoal", 1, "oak_log");
    add(PURIFIER, 80, 250, "@refined_redstone", 1, "4*redstone");
    add(COMPACTOR, 100, 0, "@carbon_briquette", 1, "4*coal");
    add(COMPACTOR, 100, 0, "@carbon_briquette", 1, "4*charcoal");
    add(COMPACTOR, 80, 0, "@biomass", 1, "4*wheat");
    add(COMPRESSOR, 60, 4000, "@pressurized_water", 1);
    add(REFINERY, 100, 0, "@lubricant", 1, "4*@seed_oil");
    add(ASSEMBLER, 100, 0, "@circuit", 2, "@copper_plate", "redstone", "@iron_plate");
    add(ASSEMBLER, 100, 0, "@rotor", 1, "3*@iron_plate", "@copper_plate");
    add(ASSEMBLER, 100, 0, "@alloy", 1, "@gold_plate", "@iron_plate");
    add(ASSEMBLER, 80, 0, "@feed", 2, "3*wheat", "@extract");
    add(ASSEMBLER, 80, 0, "@rich_feed", 1, "2*@feed", "cobblemon:oran_berry");
    add(ASSEMBLER, 120, 0, "@premium_feed", 1, "2*@rich_feed", "cobblemon:sitrus_berry");
    add(GREENHOUSE, 600, 500, "wheat", 4, "wheat_seeds");
    for (String crop :
        List.of(
            "carrot",
            "potato",
            "cobblemon:oran_berry",
            "cobblemon:sitrus_berry",
            "cobblemon:medicinal_leek")) add(GREENHOUSE, 900, 500, crop, 3, crop, "bone_meal");
    for (String color : Parts.COLORS) {
      String fruit = "cobblemon:" + color + "_apricorn";
      add(ORCHARD, 800, 500, fruit, 4, fruit, "bone_meal");
      add(MOLDER, 60, 0, "@" + color + "_shell", 1, fruit);
    }
    add(EXTRACTOR, 60, 0, "@seed_oil", 1, "4*wheat_seeds");
    for (String berry : List.of("oran", "sitrus", "leppa", "pecha", "cheri"))
      add(EXTRACTOR, 80, 0, "@extract", 1, "2*cobblemon:" + berry + "_berry");
    for (String crop : List.of("wheat", "wheat_seeds", "carrot", "potato", "kelp", "beetroot"))
      add(COMPOSTER, 150, 0, "bone_meal", 1, "6*" + crop);
    add(
        LAB,
        160,
        250,
        "cobblemon:potion",
        1,
        "@extract",
        "glass_bottle",
        "cobblemon:medicinal_leek");
    add(
        LAB,
        240,
        250,
        "cobblemon:super_potion",
        1,
        "cobblemon:potion",
        "cobblemon:sitrus_berry",
        "@extract");
    add(
        LAB,
        300,
        250,
        "cobblemon:revive",
        1,
        "2*@extract",
        "gold_ingot",
        "cobblemon:medicinal_leek");
    String[] vitamins = {"hp_up", "protein", "iron", "calcium", "zinc", "carbos"};
    String[] bases = {
      "golden_apple", "blaze_powder", "iron_block", "bone_block", "amethyst_shard", "sugar"
    };
    for (int i = 0; i < 6; i++)
      add(
          SYNTHESIZER,
          400,
          500,
          "cobblemon:" + vitamins[i],
          1,
          "4*@extract",
          "2*diamond",
          bases[i],
          "cobblemon:medicinal_leek");
    ball("poke", "copper", "4*@red_shell");
    ball("great", "iron", "2*@blue_shell", "2*@red_shell");
    ball("ultra", "gold", "2*@black_shell", "2*@yellow_shell");
    ball("quick", "gold", "2*@blue_shell", "2*@yellow_shell");
    ball("dusk", "gold", "2*@green_shell", "2*@black_shell");
    ball("timer", "gold", "@black_shell", "2*@white_shell", "@red_shell");
    ball("heal", "copper", "2*@pink_shell", "2*@white_shell");
    ball("dive", "iron", "3*@blue_shell", "@white_shell");
    add(FURNACE, 120, 0, "iron_nugget", 1, "4*@scrap");
  }

  private void ball(String name, String metal, String... shells) {
    List<String> inputs = new ArrayList<>(List.of(shells));
    inputs.add("@" + metal + "_plate");
    add(BALL_ASSEMBLER, 100, 0, "cobblemon:" + name + "_ball", 4, inputs.toArray(String[]::new));
    add(RECYCLER, 80, 0, "@scrap", 1, "cobblemon:" + name + "_ball");
  }

  static Item resolve(String key) {
    return key.startsWith("@") ? Parts.part(key.substring(1)) : Parts.item(key);
  }

  void add(Kind k, int ticks, int water, String output, int count, String... ingredients) {
    Map<Item, Integer> inputs = new LinkedHashMap<>();
    for (String line : ingredients) {
      var pair = line.split("\\*");
      Item i = resolve(pair[pair.length - 1]);
      inputs.merge(i, pair.length == 1 ? 1 : Integer.parseInt(pair[0]), Integer::sum);
      valid.get(k).add(i);
    }
    int time = config.getOrElse("recipes." + k.id + "_ticks", ticks);
    if (time <= 0 || time > 72000) throw new IllegalArgumentException(k.id);
    table.get(k).add(new Recipe(Map.copyOf(inputs), resolve(output), count, time, water));
  }
}
