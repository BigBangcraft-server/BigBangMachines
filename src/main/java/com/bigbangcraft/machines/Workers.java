package com.bigbangcraft.machines;

import com.cobblemon.mod.common.Cobblemon;
import com.cobblemon.mod.common.api.pokemon.stats.Stats;
import com.cobblemon.mod.common.battles.BattleRegistry;
import com.cobblemon.mod.common.pokemon.Pokemon;
import com.cobblemon.mod.common.pokemon.activestate.InactivePokemonState;
import java.io.*;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.LoggerFactory;

/** All transitions run on the server thread. No Pokémon NBT is stored in a machine or a drop. */
final class Workers {
  enum Phase {
    PREPARED,
    EMPLOYED,
    WAITING,
    DELIVERING,
    REVIEW
  }

  private static final String ENDURANCE = "BigBangMachinesStamina";
  private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("BigBangMachines/Custody");
  private final Map<UUID, Job> jobs = new HashMap<>();
  private final LinkedHashSet<UUID> checks = new LinkedHashSet<>();
  private final MinecraftServer server;
  private final Path directory;
  private final Set<UUID> busy = new HashSet<>();
  static Workers instance;

  static final class Job {
    final UUID owner, id;
    final ResourceKey<Level> dim;
    final BlockPos pos;
    final Kind kind;
    final Pokemon pokemon;
    final String display;
    Phase phase;
    double stamina;
    boolean verified, dirty;
    long lastSave;

    Job(UUID owner, ResourceKey<Level> dim, BlockPos pos, Kind kind, Pokemon pokemon) {
      this.owner = owner;
      this.dim = dim;
      this.pos = pos.immutable();
      this.kind = kind;
      this.pokemon = pokemon;
      id = pokemon.getUuid();
      var data = pokemon.getPersistentData();
      stamina = data.contains(ENDURANCE) ? Math.clamp(data.getDouble(ENDURANCE), 0, 1) : 1;
      if (!Double.isFinite(stamina)) stamina = 0;
      display =
          pokemon.getSpecies().getResourceIdentifier().getPath()
              + (pokemon.getShiny() ? " shiny=true" : "");
      phase = Phase.PREPARED;
    }

    boolean matches(Plant plant) {
      return kind == plant.kind && pos.equals(plant.pos()) && dim.equals(plant.world().dimension());
    }

    boolean compatible() {
      for (var type : pokemon.getTypes())
        if (Rules.of(kind).types().contains(type.getName().toLowerCase(Locale.ROOT))) return true;
      return false;
    }

    int bonus() {
      Rules r = Rules.current;
      var stat =
          kind.generator()
              ? Stats.SPECIAL_ATTACK
              : switch (kind) {
                case PRESS, CRUSHER, COMPACTOR, COMPRESSOR -> Stats.ATTACK;
                case GREENHOUSE, ORCHARD, PUMP, IRRIGATOR -> Stats.HP;
                default -> Stats.SPEED;
              };
      int iv = pokemon.getIvs().getEffectiveBattleIV(stat);
      return Math.clamp(
          pokemon.getLevel() * r.staminaLevel / 100
              + iv * r.ivBonus / 31
              + r.abilities.getOrDefault(
                  pokemon.getAbility().getName().toLowerCase(Locale.ROOT), 0),
          0,
          r.maxBoost);
    }

    double endurance() {
      return Rules.of(kind).seconds()
          * 20.0
          * (1.0 + pokemon.getFriendship() * Rules.current.friendship / 25500.0);
    }

    void use(int ticks, int actual, int capacity) {
      stamina = Math.max(0, stamina - Dispatch.fatigue(ticks, actual, capacity, endurance()));
      dirty = true;
    }
  }

  Workers(MinecraftServer server) {
    this.server = server;
    directory = server.getWorldPath(LevelResource.ROOT).resolve("bigbangmachines/workers");
    try {
      Files.createDirectories(directory);
      try (var entries = Files.newDirectoryStream(directory, "*.nbt")) {
        for (var entry : entries) {
          CompoundTag data = NbtIo.readCompressed(entry, NbtAccounter.create(8L << 20));
          Pokemon pokemon =
              new Pokemon().loadFromNBT(server.registryAccess(), data.getCompound("pokemon"));
          Job job =
              new Job(
                  data.getUUID("owner"),
                  ResourceKey.create(
                      Registries.DIMENSION, ResourceLocation.parse(data.getString("dim"))),
                  BlockPos.of(data.getLong("pos")),
                  Kind.valueOf(data.getString("kind")),
                  pokemon);
          job.phase = Phase.valueOf(data.getString("phase"));
          if (!entry.equals(path(job)) || jobs.putIfAbsent(job.id, job) != null)
            throw new IOException("Registro inconsistente " + entry);
          checks.add(job.id);
        }
      }
    } catch (IOException e) {
      throw new UncheckedIOException(e);
    }
  }

  private Path path(Job job) {
    return directory.resolve(job.id + ".nbt");
  }

  private void checkpoint(Job job, Phase phase) {
    try {
      CompoundTag t = new CompoundTag();
      job.pokemon.getPersistentData().putDouble(ENDURANCE, job.stamina);
      t.put("pokemon", job.pokemon.saveToNBT(server.registryAccess(), new CompoundTag()));
      t.putString("phase", phase.name());
      t.putString("dim", job.dim.location().toString());
      t.putUUID("owner", job.owner);
      t.putLong("pos", job.pos.asLong());
      t.putString("kind", job.kind.name());
      Path temp = Files.createTempFile(directory, ".record-", ".tmp");
      try {
        NbtIo.writeCompressed(t, temp);
        try (var ch = FileChannel.open(temp, StandardOpenOption.WRITE)) {
          ch.force(true);
        }
        Files.move(
            temp, path(job), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        job.phase = phase;
        job.dirty = false;
        job.lastSave = server.getTickCount();
      } finally {
        Files.deleteIfExists(temp);
      }
    } catch (IOException e) {
      job.verified = false;
      throw new UncheckedIOException(e);
    }
  }

  private void forget(Job job) throws IOException {
    Files.deleteIfExists(path(job));
    jobs.remove(job.id, job);
  }

  void stop() {
    for (Job job : jobs.values()) if (job.dirty) checkpoint(job, job.phase);
  }

  // An authoritative party entry can supersede a stale receipt after a trade.
  private boolean reserved(UUID id) {
    Job old = jobs.get(id);
    return old != null && old.phase != Phase.REVIEW && old.phase != Phase.DELIVERING;
  }

  boolean assign(Plant node, ServerPlayer player, int slot) {
    if (!server.isSameThread()
        || node.worker != null
        || !node.kind.worker()
        || slot < 0
        || slot > 5
        || !Access.can(player, node)
        || BattleRegistry.getBattleByParticipatingPlayer(player) != null) return false;
    var stores = Cobblemon.INSTANCE.getStorage();
    var party = stores.getParty(player);
    Pokemon mon = party.get(slot);
    if (mon == null
        || mon.getTetheringId() != null
        || mon.isFainted()
        || mon.isBattleClone()
        || !(mon.getState() instanceof InactivePokemonState)
        || mon.getEntity() != null
        || reserved(mon.getUuid())
        || stores.getPC(player).get(mon.getUuid()) != null) return false;
    Job job = new Job(player.getUUID(), node.world().dimension(), node.pos(), node.kind, mon);
    if (!job.compatible() || !busy.add(job.id)) return false;
    try {
      checkpoint(job, Phase.PREPARED);
      jobs.put(job.id, job);
      checks.add(job.id);
      if (!party.remove(mon) || party.get(job.id) != null) {
        if (party.get(job.id) != null) forget(job);
        return false;
      }
      checkpoint(job, Phase.EMPLOYED);
      job.verified = true;
      node.worker = job.id;
      node.appearance = job.display;
      node.sync();
      return true;
    } catch (Exception e) {
      LOG.error("Depósito interrompido. Verificar custódia.", e);
      return false;
    } finally {
      busy.remove(job.id);
    }
  }

  Job at(Plant node) {
    Job job = jobs.get(node.worker);
    return job != null && job.phase == Phase.EMPLOYED && job.matches(node) && job.verified
        ? job
        : null;
  }

  boolean feed(Plant node, ServerPlayer player, ItemStack stack) {
    Job job = at(node);
    if (job == null || job.stamina >= 1 || stack.isEmpty() || !Access.can(player, node))
      return false;
    int amount = Rules.current.foods.getOrDefault(stack.getItem(), 0);
    if (amount == 0) return false;
    if (!player.getAbilities().instabuild) stack.shrink(1);
    job.stamina = Math.min(1, job.stamina + amount / 100.0);
    checkpoint(job, job.phase);
    node.sync();
    return true;
  }

  void release(Plant node) {
    if (node.worker == null) return;
    Job job = jobs.get(node.worker);
    if (job != null && job.matches(node) && job.phase == Phase.EMPLOYED)
      checkpoint(job, Phase.WAITING);
    clear(node);
    if (job != null && job.phase == Phase.WAITING) review(job);
  }

  private void clear(Plant node) {
    node.worker = null;
    node.appearance = "";
    node.active = false;
    node.sync();
  }

  void attached(Plant node) {
    if (node.worker == null) return;
    Job j = jobs.get(node.worker);
    if (j == null || !j.matches(node) || j.phase != Phase.EMPLOYED) {
      clear(node);
      return;
    }
    node.appearance = j.display;
  }

  void tick() {
    if (server.getTickCount() % 10 != 0) return;
    int n = Math.min(checks.size(), 16);
    for (int i = 0; i < n; i++) {
      UUID id = checks.removeFirst();
      Job j = jobs.get(id);
      if (j == null) continue;
      review(j);
      if (jobs.containsKey(id) && j.phase != Phase.REVIEW) checks.addLast(id);
    }
  }

  private void review(Job job) {
    if (!busy.add(job.id)) return;
    try {
      ServerLevel world = server.getLevel(job.dim);
      if (job.phase == Phase.REVIEW) return;
      var stores = Cobblemon.INSTANCE.getStorage();
      if (!job.verified || job.phase != Phase.EMPLOYED) {
        var pc = stores.getPC(job.owner, server.registryAccess());
        var party = stores.getParty(job.owner, server.registryAccess());
        if (pc.get(job.id) != null || party.get(job.id) != null) {
          // Existing physical custody wins over a stale journal entry.
          if (world != null
              && world.hasChunkAt(job.pos)
              && world.getBlockEntity(job.pos) instanceof Plant n
              && job.id.equals(n.worker)) clear(n);
          forget(job);
          return;
        }
        if (job.phase == Phase.DELIVERING || job.phase == Phase.PREPARED) {
          checkpoint(job, Phase.REVIEW);
          LOG.error("Conferir operação interrompida de {}", job.id);
          return;
        }
        if (job.phase == Phase.WAITING) {
          if (pc.getFirstAvailablePosition() == null) return;
          checkpoint(job, Phase.DELIVERING);
          if (pc.add(job.pokemon) && pc.get(job.id) != null) {
            // Keep a delivery receipt until the next boot has observed durable custody.
            jobs.remove(job.id);
          } else if (pc.get(job.id) == null) checkpoint(job, Phase.WAITING);
          return;
        }
      }
      if (world == null) return;
      var access = Access.check(world, job.pos, job.owner, false);
      job.verified = access == Access.Decision.ALLOW;
      if (access == Access.Decision.UNKNOWN) return;
      if (access == Access.Decision.DENY || !job.compatible()) {
        checkpoint(job, Phase.WAITING);
        if (world.hasChunkAt(job.pos)
            && world.getBlockEntity(job.pos) instanceof Plant n
            && job.id.equals(n.worker)) clear(n);
        return;
      }
      if (world.hasChunkAt(job.pos)) {
        if (!(world.getBlockEntity(job.pos) instanceof Plant n)
            || !job.id.equals(n.worker)
            || !job.matches(n)) {
          checkpoint(job, Phase.WAITING);
          return;
        }
      }
      if (job.dirty && server.getTickCount() - job.lastSave > 1200) checkpoint(job, job.phase);
    } catch (Exception ex) {
      job.verified = false;
      LOG.error("Falha ao reconciliar trabalhador {}", job.id, ex);
    } finally {
      busy.remove(job.id);
    }
  }
}
