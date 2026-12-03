package com.lycoris.loconautics.content.trainlighting;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Independent locomotive headlight / marker-light module.
 *
 * MANUAL is the local switch, POWERED is the redstone input and LIT is the
 * resulting visible state. Marker modules also expose RED for manual colour
 * selection; the train-wide controller can still operate the automatic mode.
 */
public final class TrainLightBlock extends HorizontalDirectionalBlock implements IBE<TrainLightBlockEntity> {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    public static final BooleanProperty MANUAL = BooleanProperty.create("manual");
    public static final BooleanProperty RED = BooleanProperty.create("red");
    public static final BooleanProperty MANUAL_RED = BooleanProperty.create("manual_red");

    private final boolean marker;

    private final MapCodec<TrainLightBlock> codec;

    public TrainLightBlock(Properties properties, boolean marker) {
        super(properties);
        this.marker = marker;
        this.codec = simpleCodec(p -> new TrainLightBlock(p, marker));
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false)
                .setValue(POWERED, false)
                .setValue(MANUAL, false)
                .setValue(RED, false)
                .setValue(MANUAL_RED, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT, POWERED, MANUAL, RED, MANUAL_RED);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean powered = context.getLevel().hasNeighborSignal(context.getClickedPos());
        return defaultBlockState()
                .setValue(FACING, context.getHorizontalDirection().getOpposite())
                .setValue(POWERED, powered)
                .setValue(LIT, powered || marker);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        // A compact lamp housing that sits proud of the locomotive's outer skin.
        // The marker light uses a smaller box than the headlight so the two blocks
        // are told apart at a glance; the outline has to follow the model.
        double low = marker ? 4 : 2;
        double high = marker ? 12 : 14;
        double bottom = marker ? 4 : 3;
        double top = marker ? 12 : 13;
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(low, bottom, 0, high, top, 5);
            case EAST -> Block.box(0, bottom, low, 5, top, high);
            case WEST -> Block.box(11, bottom, low, 16, top, high);
            default -> Block.box(low, bottom, 11, high, top, 16);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;

        BlockState next;
        if (marker && player.isShiftKeyDown()) {
            next = state.setValue(MANUAL_RED, !state.getValue(MANUAL_RED))
                    .setValue(RED, !state.getValue(MANUAL_RED));
        } else {
            boolean manual = !state.getValue(MANUAL);
            next = state.setValue(MANUAL, manual)
                    .setValue(LIT, manual || state.getValue(POWERED));
        }
        level.setBlock(pos, next, Block.UPDATE_ALL);
        return InteractionResult.CONSUME;
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
                                   BlockPos fromPos, boolean movedByPiston) {
        super.neighborChanged(state, level, pos, block, fromPos, movedByPiston);
        if (level.isClientSide) return;
        boolean powered = level.hasNeighborSignal(pos);
        if (powered != state.getValue(POWERED)) {
            level.setBlock(pos, state.setValue(POWERED, powered)
                    .setValue(LIT, powered || state.getValue(MANUAL)), Block.UPDATE_ALL);
        }
    }


    @Override
    public Class<TrainLightBlockEntity> getBlockEntityClass() {
        return TrainLightBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TrainLightBlockEntity> getBlockEntityType() {
        return TrainLightingBlocks.TRAIN_LIGHT_BE.get();
    }

    public boolean isMarker() {
        return marker;
    }
}
