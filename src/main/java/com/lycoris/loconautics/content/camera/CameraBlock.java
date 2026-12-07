package com.lycoris.loconautics.content.camera;

import com.simibubi.create.foundation.block.IBE;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.InteractionResult;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class CameraBlock extends HorizontalDirectionalBlock implements IBE<CameraBlockEntity> {

    public static final MapCodec<CameraBlock> CODEC = simpleCodec(CameraBlock::new);

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    public CameraBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<net.minecraft.world.level.block.Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    private static final VoxelShape[] CAMERA_SHAPES = createShapes();

    private static VoxelShape[] createShapes() {
        VoxelShape[] shapes = new VoxelShape[4];
        for (Direction direction : Direction.Plane.HORIZONTAL) {
            VoxelShape mount = switch (direction) {
                case NORTH -> Shapes.or(box(4, 0, 5, 12, 2, 13), box(7, 2, 7, 9, 6, 11));
                case SOUTH -> Shapes.or(box(4, 0, 3, 12, 2, 11), box(7, 2, 5, 9, 6, 9));
                case WEST -> Shapes.or(box(5, 0, 4, 13, 2, 12), box(7, 2, 7, 11, 6, 9));
                case EAST -> Shapes.or(box(3, 0, 4, 11, 2, 12), box(5, 2, 7, 9, 6, 9));
                default -> throw new IllegalArgumentException("Not horizontal: " + direction);
            };
            VoxelShape shape = Shapes.or(mount, box(4, 6, 4, 12, 12, 12));
            VoxelShape lens = switch (direction) {
                case NORTH -> box(5, 6, 2, 11, 12, 4);
                case SOUTH -> box(5, 6, 12, 11, 12, 14);
                case WEST -> box(2, 6, 5, 4, 12, 11);
                case EAST -> box(12, 6, 5, 14, 12, 11);
                default -> throw new IllegalArgumentException("Not horizontal: " + direction);
            };
            shapes[direction.get2DDataValue()] = Shapes.or(shape, lens);
        }
        return shapes;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return CAMERA_SHAPES[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        player.displayClientMessage(Component.translatable("gui.loconautics.camera_monitor.use_monitor"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    public Class<CameraBlockEntity> getBlockEntityClass() {
        return CameraBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CameraBlockEntity> getBlockEntityType() {
        return CameraBlocks.CAMERA_BE.get();
    }
}
