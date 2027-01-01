package com.bigbangcraft.machines;

import com.cobblemon.mod.common.api.pokemon.PokemonProperties;
import com.cobblemon.mod.common.entity.pokemon.PokemonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;

final class WorkerRenderer implements BlockEntityRenderer<Plant> {
  record Model(String spec, PokemonEntity entity) {}

  static final Map<Plant, Model> models = new WeakHashMap<>();

  public int getViewDistance() {
    return 28;
  }

  @Override
  public void render(
      Plant node, float frame, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
    if (!node.kind.worker() || node.appearance.isEmpty()) {
      if (!models.isEmpty()) models.remove(node);
      return;
    }
    var world = node.getLevel();
    if (world == null) return;
    var m = models.get(node);
    if (m == null || !m.spec.equals(node.appearance)) {
      var entity = PokemonProperties.Companion.parse(node.appearance).createEntity(world);
      entity.setSilent(true);
      entity.setNoGravity(true);
      entity.setInvisible(false);
      m = new Model(node.appearance, entity);
      models.put(node, m);
    }
    var e = m.entity;
    var d = node.getBlockState().getValue(MachineBlock.FACING);
    float yaw = d.toYRot() + 15;
    double t = (world.getGameTime() + frame + Math.floorMod(node.pos().asLong(), 50)) * .28;
    e.tickCount = (int) (world.getGameTime() % 100000);
    e.yBodyRotO = e.yBodyRot = e.yHeadRotO = e.yHeadRot = e.yRotO = yaw;
    e.setYRot(yaw);
    e.xRotO = node.active ? (float) (12 + 9 * Math.sin(t)) : 0;
    e.setXRot(e.xRotO);
    float scale = Math.min(1.0f, .85f / Math.max(e.getBbWidth(), e.getBbHeight()));
    pose.pushPose();
    pose.translate(
        .5 + d.getStepX() * .10,
        1.025 + (node.active ? .06 * Math.abs(Math.sin(t)) : 0),
        .5 + d.getStepZ() * .10);
    pose.scale(scale, scale, scale);
    Minecraft.getInstance()
        .getEntityRenderDispatcher()
        .render(e, 0, 0, 0, yaw, frame, pose, buffers, light);
    pose.popPose();
  }
}
