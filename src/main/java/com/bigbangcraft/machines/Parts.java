package com.bigbangcraft.machines;

import java.util.*;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;

final class Parts {
  static final Map<String, Item> ITEMS = new LinkedHashMap<>();
  static final List<String> COLORS =
      List.of("red", "blue", "yellow", "black", "green", "pink", "white");

  static void register() {
    for (String name :
        List.of(
            "wrench",
            "rotor",
            "circuit",
            "speed_module",
            "economy_module",
            "capacity_module",
            "refined_redstone",
            "carbon_briquette",
            "biomass",
            "seed_oil",
            "lubricant",
            "pressurized_water",
            "feed",
            "rich_feed",
            "premium_feed",
            "extract",
            "alloy",
            "scrap")) add(name);
    for (String metal : List.of("copper", "iron", "gold")) {
      add(metal + "_plate");
      add(metal + "_dust");
      add("washed_" + metal);
    }
    COLORS.forEach(c -> add(c + "_shell"));
  }

  static void add(String key) {
    var item = new Item(new Item.Properties().stacksTo(key.equals("wrench") ? 1 : 64));
    Registry.register(BuiltInRegistries.ITEM, Machines.id(key), item);
    ITEMS.put(key, item);
  }

  static String id(Item item) {
    return BuiltInRegistries.ITEM.getKey(item).toString();
  }

  static Item item(String id) {
    return BuiltInRegistries.ITEM
        .getOptional(ResourceLocation.parse(id))
        .filter(i -> i != Items.AIR)
        .orElseThrow(() -> new IllegalArgumentException("Item desconhecido: " + id));
  }

  static Item part(String id) {
    return Objects.requireNonNull(ITEMS.get(id), id);
  }

  private Parts() {}
}
