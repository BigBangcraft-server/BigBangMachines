package com.bigbangcraft.machines;

import java.util.*;
import java.util.function.BiConsumer;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

class MachineBlock extends Block implements EntityBlock {
  final Kind kind;
  static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

  MachineBlock(Kind kind) {
    super(
        Properties.of()
            .strength(3.5f, 3600000)
            .sound(SoundType.COPPER)
            .noOcclusion()
            .pushReaction(PushReaction.BLOCK)
            .noLootTable());
    this.kind = kind;
    if (!kind.conduit())
      registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
  }

  @Override
  protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
    b.add(FACING);
  }

  @Override
  public BlockState getStateForPlacement(BlockPlaceContext c) {
    return defaultBlockState().setValue(FACING, c.getHorizontalDirection().getOpposite());
  }

  @Override
  public BlockEntity newBlockEntity(BlockPos p, BlockState s) {
    return new Plant(p, s);
  }

  @Override
  protected void onExplosionHit(
      BlockState s, Level l, BlockPos p, Explosion e, BiConsumer<ItemStack, BlockPos> out) {}

  @Override
  public void setPlacedBy(Level l, BlockPos p, BlockState s, LivingEntity who, ItemStack it) {
    if (l instanceof ServerLevel w && w.getBlockEntity(p) instanceof Plant n) {
      Shipments.of(w).restore(n, it);
      n.placedBy = who == null ? null : who.getUUID();
      n.sync();
    }
  }

  @Override
  protected void onRemove(BlockState s, Level l, BlockPos p, BlockState next, boolean moving) {
    if (!s.is(next.getBlock())
        && l instanceof ServerLevel
        && Workers.instance != null
        && l.getBlockEntity(p) instanceof Plant n) Workers.instance.release(n);
    super.onRemove(s, l, p, next, moving);
  }

  @Override
  public void playerDestroy(
      Level l, Player player, BlockPos p, BlockState state, BlockEntity old, ItemStack tool) {
    if (l instanceof ServerLevel w && old instanceof Plant n && !player.getAbilities().instabuild) {
      ItemStack drop =
          kind.conduit() && n.filter.isEmpty() && Arrays.stream(n.portModes).allMatch(m -> m == 0)
              ? new ItemStack(this)
              : Shipments.of(w).pack(n);
      popResource(l, p, drop);
    }
  }

  @Override
  protected ItemInteractionResult useItemOn(
      ItemStack it,
      BlockState state,
      Level l,
      BlockPos p,
      Player player,
      InteractionHand hand,
      BlockHitResult hit) {
    if (hand != InteractionHand.MAIN_HAND)
      return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
    if (l.isClientSide) return ItemInteractionResult.SUCCESS;
    if (!(player instanceof ServerPlayer who)
        || !(l.getBlockEntity(p) instanceof Plant n)
        || !Access.can(who, n)) return ItemInteractionResult.FAIL;
    if (it.is(Items.WATER_BUCKET) && n.takesWater()) {
      if (n.volume() - n.water >= 1000) {
        n.water += 1000;
        n.setChanged();
        who.setItemInHand(hand, ItemUtils.createFilledResult(it, who, new ItemStack(Items.BUCKET)));
      }
      return ItemInteractionResult.CONSUME;
    }
    if (it.is(Items.BUCKET) && n.water >= 1000) {
      n.water -= 1000;
      n.setChanged();
      who.setItemInHand(
          hand, ItemUtils.createFilledResult(it, who, new ItemStack(Items.WATER_BUCKET)));
      return ItemInteractionResult.CONSUME;
    }
    if (Rules.current.foods.containsKey(it.getItem()) && n.worker != null) {
      if (Workers.instance.feed(n, who, it)) {
        var job = Workers.instance.at(n);
        who.displayClientMessage(
            Component.literal("Disposição • " + Math.round(job.stamina * 100) + "%"), true);
        who.serverLevel()
            .sendParticles(
                net.minecraft.core.particles.ParticleTypes.HEART,
                p.getX() + .5,
                p.getY() + 1.3,
                p.getZ() + .5,
                3,
                .2,
                .1,
                .2,
                0);
      }
      return ItemInteractionResult.CONSUME;
    }
    if (kind.conduit() && it.is(Parts.part("wrench"))) {
      var rel = hit.getLocation().subtract(p.getCenter());
      Direction face = Direction.getNearest(rel.x, rel.y, rel.z);
      int i = face.ordinal(),
          mode = n.portModes[i] = who.isShiftKeyDown() ? 0 : (n.portModes[i] + 1) % 5;
      n.placedBy = who.getUUID();
      n.sync();
      who.displayClientMessage(
          Component.literal(
              face.getName()
                  + " • "
                  + List.of("Automático", "Entrada", "Saída", "Ambos", "Desconectado").get(mode)),
          true);
      return ItemInteractionResult.CONSUME;
    }
    if (kind == Kind.FILTER) {
      n.filter = it.isEmpty() ? "" : Parts.id(it.getItem());
      n.sync();
      who.displayClientMessage(
          Component.literal("Filtro • " + (n.filter.isEmpty() ? "Todos" : n.filter)), true);
      return ItemInteractionResult.CONSUME;
    }
    return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
  }

  @Override
  protected InteractionResult useWithoutItem(
      BlockState s, Level l, BlockPos p, Player player, BlockHitResult hit) {
    if (kind.conduit()) return InteractionResult.PASS;
    if (player instanceof ServerPlayer who
        && l.getBlockEntity(p) instanceof Plant n
        && Access.can(who, n)) ConsoleMenu.open(who, n);
    return InteractionResult.sidedSuccess(l.isClientSide);
  }

  static final class Pipe extends MachineBlock {
    static final Map<Direction, BooleanProperty> SIDES = PipeBlock.PROPERTY_BY_DIRECTION;
    private static final Map<BlockState, VoxelShape> SHAPES = new IdentityHashMap<>();
    static final VoxelShape CORE = box(4, 4, 4, 12, 12, 12);

    Pipe(Kind k) {
      super(k);
      var state = defaultBlockState();
      for (var side : SIDES.values()) state = state.setValue(side, false);
      registerDefaultState(state);
      for (BlockState variant : getStateDefinition().getPossibleStates())
        SHAPES.put(variant, shape(variant));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
      SIDES.values().forEach(b::add);
    }

    private boolean connects(BlockState s) {
      if (s.getBlock() instanceof MachineBlock b)
        return !b.kind.conduit() || channel(b.kind) == channel(kind);
      return channel(kind) == Kind.PIPE && s.getBlock() instanceof ChestBlock;
    }

    static Kind channel(Kind k) {
      return k == Kind.FILTER ? Kind.PIPE : k;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
      BlockState s = defaultBlockState();
      for (Direction d : Direction.values())
        s =
            s.setValue(
                SIDES.get(d), connects(c.getLevel().getBlockState(c.getClickedPos().relative(d))));
      return s;
    }

    @Override
    protected BlockState updateShape(
        BlockState s, Direction d, BlockState other, LevelAccessor l, BlockPos p, BlockPos q) {
      return s.setValue(SIDES.get(d), connects(other));
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter w, BlockPos p, CollisionContext c) {
      return SHAPES.getOrDefault(s, CORE);
    }

    static VoxelShape shape(BlockState s) {
      var shape = CORE;
      for (Direction d : Direction.values())
        if (s.getValue(SIDES.get(d))) {
          int x = d.getStepX() * 4, y = d.getStepY() * 4, z = d.getStepZ() * 4;
          shape = Shapes.or(shape, box(4 + x, 4 + y, 4 + z, 12 + x, 12 + y, 12 + z));
        }
      return shape;
    }
  }
}
