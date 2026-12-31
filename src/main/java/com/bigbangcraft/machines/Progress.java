package com.bigbangcraft.machines;

import net.minecraft.nbt.CompoundTag;

/** One-minute buckets; rolling windows are independent of chunk lifetime. */
final class Progress {
  static final int MADE = 0, USED = 1, GENERATED = 2, CONSUMED = 3;
  private final long[][] bins = new long[5][1440];

  void count(long minute, int field, long delta) {
    int i = Math.floorMod(minute, 1440);
    if (bins[4][i] != minute) {
      for (int f = 0; f < 4; f++) bins[f][i] = 0;
      bins[4][i] = minute;
    }
    bins[field][i] += delta;
  }

  long[] totals(long minute, int window) {
    long[] result = new long[4];
    for (int i = 0; i < 1440; i++)
      if (bins[4][i] <= minute && minute - bins[4][i] < window)
        for (int f = 0; f < 4; f++) result[f] += bins[f][i];
    return result;
  }

  CompoundTag save() {
    CompoundTag data = new CompoundTag();
    for (int f = 0; f < 5; f++) data.putLongArray("b" + f, bins[f].clone());
    return data;
  }

  void load(CompoundTag data) {
    for (int f = 0; f < 5; f++) {
      long[] values = data.getLongArray("b" + f);
      if (values.length == 1440) bins[f] = values.clone();
    }
  }
}
