package com.bigbangcraft.machines;

import dev.ftb.mods.ftbchunks.api.*;
import dev.ftb.mods.ftblibrary.math.ChunkDimPos;
import dev.ftb.mods.ftbteams.api.property.PrivacyMode;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;

final class Access {
  enum Decision {
    ALLOW,
    DENY,
    UNKNOWN
  }

  static ClaimedChunk claim(ServerLevel level, BlockPos pos) {
    return FTBChunksAPI.api()
        .getManager()
        .getChunk(new ChunkDimPos(level.dimension(), pos.getX() >> 4, pos.getZ() >> 4));
  }

  static Decision check(ServerLevel level, BlockPos pos, UUID id, boolean edit) {
    if (id == null || !FTBChunksAPI.api().isManagerLoaded()) return Decision.UNKNOWN;
    var claim = claim(level, pos);
    if (claim == null) return Decision.ALLOW;
    var team = claim.getTeamData().getTeam();
    if (team == null || !team.isValid()) return Decision.UNKNOWN;
    var online = level.getServer().getPlayerList().getPlayer(id);
    if (online != null && online.serverLevel() == level && level.hasChunkAt(pos)) {
      boolean denied =
          FTBChunksAPI.api()
              .getManager()
              .shouldPreventInteraction(
                  online,
                  InteractionHand.MAIN_HAND,
                  pos,
                  edit ? Protection.EDIT_BLOCK : Protection.INTERACT_BLOCK,
                  null);
      return denied ? Decision.DENY : Decision.ALLOW;
    }
    var mode =
        team.getProperty(
            edit
                ? FTBChunksProperties.BLOCK_EDIT_AND_INTERACT_MODE
                : FTBChunksProperties.BLOCK_INTERACT_MODE);
    var rank = team.getRankForPlayer(id);
    return mode == PrivacyMode.PUBLIC
            || claim.getTeamData().isTeamMember(id)
            || mode == PrivacyMode.ALLIES && rank.isAllyOrBetter()
        ? Decision.ALLOW
        : Decision.DENY;
  }

  static boolean can(ServerPlayer who, Plant machine) {
    return who.level() == machine.getLevel()
        && !machine.isRemoved()
        && check(who.serverLevel(), machine.getBlockPos(), who.getUUID(), false) == Decision.ALLOW;
  }

  static boolean sameZone(ServerLevel world, BlockPos a, BlockPos b) {
    if (!FTBChunksAPI.api().isManagerLoaded()) return false;
    if (a.getX() >> 4 == b.getX() >> 4 && a.getZ() >> 4 == b.getZ() >> 4) return true;
    var ca = claim(world, a);
    var cb = claim(world, b);
    return ca == null
        ? cb == null
        : cb != null
            && ca.getTeamData()
                .getTeam()
                .getTeamId()
                .equals(cb.getTeamData().getTeam().getTeamId());
  }
}
