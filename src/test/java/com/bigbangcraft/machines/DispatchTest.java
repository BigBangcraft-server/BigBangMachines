package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Dispatch.Mode.*;
import static org.junit.jupiter.api.Assertions.*;

import java.util.*;
import org.junit.jupiter.api.Test;

class DispatchTest {
  @Test
  void catalogue() {
    assertEquals(32, Kind.values().length);
    assertEquals(25, Arrays.stream(Kind.values()).filter(Kind::worker).count());
    assertEquals(5, Arrays.stream(Kind.values()).filter(Kind::generator).count());
  }

  @Test
  void priority() {
    int[] max = {60, 60, 60}, rank = {3, 2, 1};
    assertArrayEquals(new int[] {20, 20, 20}, Dispatch.allocate(60, max, rank, BALANCED, false, 0));
    assertArrayEquals(new int[] {30, 20, 10}, Dispatch.allocate(60, max, rank, WEIGHTED, false, 0));
    assertArrayEquals(new int[] {60, 0, 0}, Dispatch.allocate(60, max, rank, STRICT, false, 0));
    assertArrayEquals(
        new int[] {20, 60},
        Dispatch.allocate(80, new int[] {40, 120}, new int[] {1, 1}, BALANCED, true, 0));
    assertArrayEquals(
        new int[] {0, 80},
        Dispatch.allocate(80, new int[] {40, 120}, new int[] {1, 3}, STRICT, true, 0));
  }

  @Test
  void conservation() {
    Random random = new Random(1211);
    for (int run = 0; run < 30000; run++) {
      int n = random.nextInt(31) + 1;
      int[] max = random.ints(n, 0, 10000).toArray(), rank = random.ints(n, 1, 4).toArray();
      int input = random.nextInt(n * 10000);
      int[] out = Dispatch.allocate(input, max, rank, values()[run % 3], random.nextBoolean(), run);
      assertEquals(Math.min(input, Arrays.stream(max).sum()), Arrays.stream(out).sum());
      for (int i = 0; i < n; i++) assertTrue(out[i] >= 0 && out[i] <= max[i]);
    }
  }

  @Test
  void stock() {
    assertFalse(Dispatch.refill(true, 128, 32, 128));
    assertFalse(Dispatch.refill(false, 80, 32, 128));
    assertTrue(Dispatch.refill(false, 32, 32, 128));
    assertTrue(Dispatch.refill(true, 80, 32, 128));
  }

  @Test
  void generator() {
    assertEquals(0, Dispatch.fatigue(1000, 0, 100, 144000));
    assertEquals(1, Dispatch.fatigue(288000, 50, 100, 144000));
    assertEquals(0.25, Dispatch.fatigue(144000, 25, 100, 144000));
  }

  @Test
  void singleItemShares() {
    int[] total = new int[3];
    for (int i = 0; i < 60; i++) {
      var grants =
          Dispatch.allocate(1, new int[] {10, 10, 10}, new int[] {3, 2, 1}, WEIGHTED, false, i);
      for (int j = 0; j < 3; j++) total[j] += grants[j];
    }
    assertArrayEquals(new int[] {30, 20, 10}, total);
  }
}
