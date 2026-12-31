package com.bigbangcraft.machines;

import java.util.List;
import java.util.Locale;

/** Stable registry keys. Durations are defaults at rated power, before individual bonuses. */
public enum Kind {
  ELECTRIC("Gerador elétrico", "electric", 4, 40),
  THERMAL("Gerador térmico", "fire", 2, 120),
  HYDRAULIC("Gerador hidráulico", "water", 2, 60),
  WIND("Gerador eólico", "flying", 8, 80),
  BIO("Gerador biológico", "grass", 4, 100),
  PUMP("Bomba hidráulica", "water", 8, -10),
  CRUSHER("Triturador", "rock", 2, -24),
  FURNACE("Fornalha elétrica", "fire", 4, -16),
  PRESS("Prensa hidráulica", "fighting", 2, -32),
  PURIFIER("Purificador", "water", 4, -16),
  ASSEMBLER("Montadora", "steel", 4, -20),
  COMPACTOR("Compactadora", "ground", 2, -30),
  COMPRESSOR("Compressor industrial", "fighting", 2, -32),
  REFINERY("Refinaria", "poison", 4, -24),
  GREENHOUSE("Estufa", "grass", 8, -8),
  ORCHARD("Cultivadora de Apricorns", "grass", 8, -12),
  EXTRACTOR("Extratora de berries", "bug", 4, -16),
  IRRIGATOR("Irrigador", "water", 8, -6),
  COMPOSTER("Composteira industrial", "poison", 8, -8),
  MOLDER("Moldadora de Apricorns", "fighting", 4, -18),
  BALL_ASSEMBLER("Montadora de Pokébolas", "steel", 4, -20),
  LAB("Laboratório químico", "poison", 4, -25),
  SYNTHESIZER("Sintetizador de vitaminas", "psychic", 4, -36),
  RECYCLER("Recicladora", "steel", 4, -16),
  CABLE("Cabo de energia"),
  PIPE("Tubo de itens"),
  DUCT("Tubo de líquidos"),
  BATTERY("Bateria"),
  TANK("Tanque"),
  CHEST("Baú industrial"),
  FILTER("Filtro de itens"),
  CONTROLLER("Controlador avançado", "psychic,normal", 8, 0);
  public final String title, id;
  public final List<String> types;
  public final int hours, power;

  Kind(String title) {
    this(title, "", 0, 0);
  }

  Kind(String title, String accepted, int hours, int power) {
    this.title = title;
    this.id = name().toLowerCase(Locale.ROOT);
    this.types = accepted.isBlank() ? List.of() : List.of(accepted.split(","));
    this.hours = hours;
    this.power = power;
  }

  public boolean generator() {
    return power > 0;
  }

  public boolean worker() {
    return hours > 0;
  }

  public boolean conduit() {
    return this == CABLE || this == PIPE || this == DUCT || this == FILTER;
  }

  public boolean processor() {
    return power < 0 && this != PUMP && this != IRRIGATOR;
  }
}
