package com.bigbangcraft.machines;

import static com.bigbangcraft.machines.Kind.*;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.material.Fluids;

/**
 * Prepared and consumed on a single server tick. Materials stay in the input slots until
 * completion.
 */
final class Operations {
  final Plant n;
  final Workers.Job job;
  int cost, ticks, advance, offer, rated;
  Book.Recipe recipe;
  int[] use;
  Rules.Fuel fuel;
  int slot;
  BlockPos crop;

  Operations(Plant n) {
    this.n = n;
    job = Workers.instance.at(n);
  }

  boolean ready() {
    if (!n.enabled) return idle("Desligada");
    if (n.paused) return false;
    if (job == null) return idle(n.worker == null ? "Sem operador" : "Verificando acesso");
    if (Access.check(n.world(), n.pos(), job.owner, false) != Access.Decision.ALLOW)
      return idle("Acesso suspenso");
    if (job.stamina <= 0) return idle("Precisa de alimento");
    if (!job.compatible()) return idle("Tipo incompatível");
    return true;
  }

  boolean idle(String msg) {
    n.mark(msg, false);
    return false;
  }

  void prepare() {
    if (!ready()) return;
    ticks = Rules.current.period;
    int speed = 100 + job.bonus() + (n.module("speed") ? 25 : 0);
    if (n.kind.generator()) {
      int factor = n.fuelFactor;
      long available = n.fuel;
      if (available == 0) {
        fuel = findFuel();
        if (fuel == null) {
          idle(n.kind == HYDRAULIC ? "Sem água" : "Sem combustível");
          return;
        }
        factor = fuel.powerPercent();
      }
      rated = Math.max(1, (int) ((long) Rules.of(n.kind).power() * speed * factor / 10000)) * ticks;
      if (fuel != null) available = charge();
      offer = (int) Math.min(available, rated);
      return;
    }
    if (n.kind == PUMP) {
      if (n.volume() - n.water < Rules.current.pumpFlow) {
        idle("Tanque cheio");
        return;
      }
      if (!source()) {
        idle("Falta fonte 2×2");
        return;
      }
    } else if (n.kind == IRRIGATOR) {
      if (n.water < Rules.current.irrigation) {
        idle("Sem água");
        return;
      }
      crop = findCrop();
      if (crop == null) {
        idle("Sem cultivo próximo");
        return;
      }
    } else {
      var list = Rules.current.book.table.get(n.kind);
      for (int i = 0; i < list.size(); i++) {
        var r = list.get(i);
        if (n.selected >= 0 && i != n.selected || n.controlled && !r.key().equals(n.target))
          continue;
        use = r.match(n.inventory.getItems());
        if (use != null) {
          recipe = r;
          break;
        }
      }
      if (recipe == null) {
        idle("Faltam insumos");
        return;
      }
      if (n.water < recipe.water()) {
        idle("Sem água");
        return;
      }
      if (n.space(new ItemStack(recipe.output()), 4, 6) < recipe.count()) {
        idle("Saída cheia");
        return;
      }
      String key = recipe.key() + "#" + list.indexOf(recipe);
      if (!key.equals(n.recipe)) {
        n.elapsed = 0;
        n.recipe = key;
        n.setChanged();
      }
    }
    int duration = recipe != null ? recipe.ticks() : n.kind == PUMP ? 40 : 100;
    int left = Math.max(1, duration * 100 - n.elapsed);
    ticks = Math.min(ticks, Math.ceilDiv(left, speed));
    ticks = Math.min(ticks, Math.max(1, n.capacity() / Rules.of(n.kind).power()));
    advance = Math.min(left, ticks * speed);
    cost = Math.max(1, ticks * Rules.of(n.kind).power() * (n.module("economy") ? 80 : 100) / 100);
  }

  Rules.Fuel findFuel() {
    var fuels = Rules.of(n.kind).fuels();
    for (slot = 0; slot < 4; slot++) {
      var s = n.stack(slot);
      if (!s.isEmpty() && s.getComponentsPatch().isEmpty())
        for (var f : fuels)
          if (f.item() != null && s.is(f.item()) && s.getCount() >= f.units()) return f;
    }
    for (var f : fuels) if (f.item() == null && n.water >= f.units()) return f;
    return null;
  }

  long charge() {
    return (long) rated / ticks * fuel.ticks() * (n.module("economy") ? 120 : 100) / 100;
  }

  void generate(int amount) {
    if (amount == 0) {
      if (offer > 0) idle("Sem demanda");
      return;
    }
    if (amount > offer) throw new IllegalArgumentException();
    if (fuel != null) {
      if (fuel.item() == null) n.water -= fuel.units();
      else {
        n.inventory.removeItem(slot, fuel.units());
        n.counter(Progress.USED, fuel.units());
      }
      n.fuelFactor = fuel.powerPercent();
      n.fuel = charge();
    }
    n.fuel -= amount;
    job.use(ticks, amount, rated);
    n.counter(Progress.GENERATED, amount);
    n.lastGenerated = amount;
    n.mark("Gerando", true);
    n.setChanged();
  }

  boolean source() {
    var w = n.world();
    var p = n.pos().below();
    for (int dx : new int[] {-1, 1})
      for (int dz : new int[] {-1, 1}) {
        boolean ok = true;
        for (int i = 0; i < 4; i++) {
          var q = p.offset(dx * (i & 1), 0, dz * (i >> 1));
          if (!w.hasChunkAt(q)
              || !Access.sameZone(w, n.pos(), q)
              || !w.getBlockState(q).is(Blocks.WATER)
              || !w.getFluidState(q).isSourceOfType(Fluids.WATER)) {
            ok = false;
            break;
          }
        }
        if (ok) return true;
      }
    return false;
  }

  BlockPos findCrop() {
    var w = n.world();
    for (var q : BlockPos.betweenClosed(n.pos().offset(-3, 0, -3), n.pos().offset(3, 0, 3))) {
      if (!w.hasChunkAt(q) || !Access.sameZone(w, n.pos(), q)) continue;
      var s = w.getBlockState(q);
      if (s.getBlock() instanceof CropBlock c
          && !c.isMaxAge(s)
          && Access.check(w, q, job.owner, true) == Access.Decision.ALLOW) return q.immutable();
    }
    return null;
  }

  void process() {
    if (cost == 0) return;
    if (n.energy < cost) {
      idle("Falta energia");
      return;
    }
    if (recipe != null) {
      use = recipe.match(n.inventory.getItems());
      if (use == null
          || n.water < recipe.water()
          || n.space(new ItemStack(recipe.output()), 4, 6) < recipe.count()) {
        idle("Insumos alterados");
        return;
      }
    }
    if (crop != null) {
      var state = n.world().getBlockState(crop);
      if (!(state.getBlock() instanceof CropBlock c) || c.isMaxAge(state)) {
        idle("Cultivo maduro");
        return;
      }
    }
    n.energy -= cost;
    n.lastConsumed = cost;
    n.counter(Progress.CONSUMED, cost);
    job.use(ticks, 1, 1);
    n.elapsed += advance;
    n.setChanged();
    n.mark("Produzindo", true);
    if (n.elapsed < (recipe != null ? recipe.ticks() : n.kind == PUMP ? 40 : 100) * 100) return;
    n.elapsed = 0;
    if (n.kind == PUMP) n.water += Rules.current.pumpFlow;
    else if (crop != null) {
      var s = n.world().getBlockState(crop);
      CropBlock c = (CropBlock) s.getBlock();
      n.water -= Rules.current.irrigation;
      n.world().setBlockAndUpdate(crop, c.getStateForAge(c.getAge(s) + 1));
    } else {
      for (int i = 0; i < 4; i++)
        if (use[i] > 0) {
          n.inventory.removeItem(i, use[i]);
          n.counter(Progress.USED, use[i]);
        }
      n.water -= recipe.water();
      n.insert(new ItemStack(recipe.output()), recipe.count(), 4, 6);
      n.counter(Progress.MADE, recipe.count());
    }
  }
}
