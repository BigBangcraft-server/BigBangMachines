package com.bigbangcraft.machines;

/** Integer allocation with saturated endpoints and rotating remainders. Amounts are per cycle. */
public final class Dispatch {
  private Dispatch() {}

  public enum Mode {
    BALANCED,
    WEIGHTED,
    STRICT
  }

  public static int[] allocate(
      int available, int[] limits, int[] ranks, Mode mode, boolean byPower, int cursor) {
    int n = limits.length;
    if (n != ranks.length || available < 0 || n > 4096) throw new IllegalArgumentException();
    int[] out = new int[n];
    for (int i = 0; i < n; i++)
      if (limits[i] < 0 || ranks[i] < 1 || ranks[i] > 3) throw new IllegalArgumentException();
    for (int tier = mode == Mode.STRICT ? 3 : 0; tier >= 0 && available > 0; tier--) {
      if (mode == Mode.STRICT && tier == 0) break;
      while (available > 0) {
        long sum = 0;
        for (int i = 0; i < n; i++)
          if (out[i] < limits[i] && (tier == 0 || tier == ranks[i]))
            sum += weight(limits[i], ranks[i], mode, byPower);
        if (sum == 0) break;
        int budget = available;
        for (int i = 0; i < n; i++)
          if (out[i] < limits[i] && (tier == 0 || tier == ranks[i])) {
            int part =
                (int)
                    Math.min(
                        limits[i] - out[i],
                        budget * weight(limits[i], ranks[i], mode, byPower) / sum);
            out[i] += part;
            available -= part;
          }
        if (available == budget) {
          for (int j = 0; j < n && available > 0; j++) {
            int i = (Math.floorMod(cursor, n) + j) % n;
            if (out[i] < limits[i] && (tier == 0 || tier == ranks[i])) {
              out[i]++;
              available--;
            }
          }
        }
      }
    }
    return out;
  }

  private static long weight(int limit, int priority, Mode mode, boolean byPower) {
    return (byPower ? (long) limit : 1L) * (mode == Mode.WEIGHTED ? priority : 1);
  }

  public static boolean refill(boolean running, int stock, int min, int max) {
    if (min < 0 || max <= min || stock < 0) throw new IllegalArgumentException();
    return stock <= min || (stock < max && running);
  }

  public static double fatigue(int ticks, int delivered, int rated, double enduranceTicks) {
    if (ticks < 0 || delivered < 0 || delivered > rated || rated <= 0 || !(enduranceTicks > 0))
      throw new IllegalArgumentException();
    return ticks * ((double) delivered / rated) / enduranceTicks;
  }
}
