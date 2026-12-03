package com.lycoris.loconautics.content.trainlighting;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.block.IBE;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * A locomotive lighting plate that holds up to four small lamps in a 2x2 grid.
 *
 * One block, four sockets, and each socket can hold a headlight, a white marker or
 * a red marker independently. Which socket a click lands in is derived from the hit
 * position, so fitting four lamps is four clicks on four corners of the same block.
 *
 * The fittings themselves live in {@link TrainLightBlockEntity}; this class only owns
 * placement, interaction, the collision shape and the drops.
 */
public final class TrainLightBlock extends HorizontalDirectionalBlock
        implements EntityBlock, IBE<TrainLightBlockEntity> {

    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    /** Half the width of one lamp in block units; four lamps tile the plate exactly. */
    private static final double SOCKET_OFFSET = 3.5 / 16.0;

    private static final VoxelShape PLATE_NORTH = Block.box(0, 0, 13, 16, 16, 16);

    private final MapCodec<TrainLightBlock> codec;

    public TrainLightBlock(Properties properties) {
        super(properties);
        this.codec = simpleCodec(TrainLightBlock::new);
        registerDefaultState(defaultBlockState()
                .setValue(FACING, Direction.NORTH)
                .setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return codec;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    // ------------------------------------------------------------------ placement

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction facing = state.getValue(FACING);
        BlockPos supportPos = pos.relative(facing.getOpposite());
        return level.getBlockState(supportPos).isFaceSturdy(level, supportPos, facing);
    }

    // ------------------------------------------------------------------ interaction

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        TrainLightBlockEntity.Lamp lamp = TrainLightingBlocks.lampFor(stack);
        if (lamp == TrainLightBlockEntity.Lamp.EMPTY) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!(level.getBlockEntity(pos) instanceof TrainLightBlockEntity be)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }

        int socket = socketFromHit(state, pos, hit.getLocation());
        if (be.lamp(socket) != TrainLightBlockEntity.Lamp.EMPTY) {
            socket = firstFreeSocket(be);
            if (socket < 0) return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            be.setLamp(socket, lamp);
            be.setLit(socket, true);
            if (!player.isCreative()) stack.shrink(1);
        }
        return ItemInteractionResult.SUCCESS;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof TrainLightBlockEntity be)) return InteractionResult.PASS;

        int socket = socketFromHit(state, pos, hit.getLocation());
        TrainLightBlockEntity.Lamp current = be.lamp(socket);
        if (current == TrainLightBlockEntity.Lamp.EMPTY) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        if (player.isShiftKeyDown()) {
            // Cycle the fitting: headlight -> white marker -> red marker -> headlight.
            be.setLamp(socket, current.next());
            be.setLit(socket, true);
        } else {
            be.setLit(socket, !be.isLit(socket));
        }
        return InteractionResult.CONSUME;
    }

    /** Which of the four sockets a click landed in. Socket 0 is the upper left one in model space. */
    public static int socketFromHit(BlockState state, BlockPos pos, Vec3 hit) {
        double localX = hit.x - pos.getX() - 0.5;
        double localY = hit.y - pos.getY();
        double localZ = hit.z - pos.getZ() - 0.5;

        // Undo the blockstate's Y rotation to get back to the north-facing model frame.
        double modelX = switch (state.getValue(FACING)) {
            case EAST -> localZ;
            case SOUTH -> -localX;
            case WEST -> -localZ;
            default -> localX;
        };

        boolean upper = localY > 0.5;
        boolean positive = modelX > 0;
        return (upper ? 0 : 2) + (positive ? 1 : 0);
    }

    public static int firstFreeSocket(TrainLightBlockEntity be) {
        for (int i = 0; i < TrainLightBlockEntity.SOCKETS; i++) {
            if (be.lamp(i) == TrainLightBlockEntity.Lamp.EMPTY) return i;
        }
        return -1;
    }

    /** Model-space offset of a socket, in blocks. Shared with the renderer. */
    public static float socketOffsetX(int socket) {
        return (float) ((socket % 2 == 0 ? -1 : 1) * SOCKET_OFFSET);
    }

    public static float socketOffsetY(int socket) {
        return (float) ((socket < 2 ? 1 : -1) * SOCKET_OFFSET);
    }

    /** Yaw the blockstate applies for this facing, in degrees. */
    public static float yawFor(Direction facing) {
        return switch (facing) {
            case EAST -> 90.0f;
            case SOUTH -> 180.0f;
            case WEST -> 270.0f;
            default -> 0.0f;
        };
    }

    // ------------------------------------------------------------------ shape / drops

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(0, 0, 0, 16, 16, 3);
            case EAST -> Block.box(0, 0, 0, 3, 16, 16);
            case WEST -> Block.box(13, 0, 0, 16, 16, 16);
            default -> PLATE_NORTH;
        };
    }

    @Override
    public List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        // The fittings are dropped from the block entity in playerDestroy instead.
        return List.of();
    }

    @Override
    public void playerDestroy(Level level, Player player, BlockPos pos, BlockState state,
                              @Nullable BlockEntity blockEntity, ItemStack tool) {
        if (!level.isClientSide && blockEntity instanceof TrainLightBlockEntity be) {
            List<ItemStack> drops = new ArrayList<>();
            for (int i = 0; i < TrainLightBlockEntity.SOCKETS; i++) {
                TrainLightBlockEntity.Lamp lamp = be.lamp(i);
                if (lamp == TrainLightBlockEntity.Lamp.EMPTY) continue;
                var holder = lamp == TrainLightBlockEntity.Lamp.HEADLIGHT
                        ? TrainLightingBlocks.HEADLIGHT_ITEM
                        : TrainLightingBlocks.MARKER_LIGHT_ITEM;
                drops.add(new ItemStack(holder.get()));
            }
            for (ItemStack drop : drops) {
                popResource(level, pos, drop);
            }
        }
        super.playerDestroy(level, player, pos, state, blockEntity, tool);
    }

    // ------------------------------------------------------------------ block entity

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TrainLightBlockEntity(TrainLightingBlocks.TRAIN_LIGHT_BE.get(), pos, state);
    }

    @Override
    public Class<TrainLightBlockEntity> getBlockEntityClass() {
        return TrainLightBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends TrainLightBlockEntity> getBlockEntityType() {
        return TrainLightingBlocks.TRAIN_LIGHT_BE.get();
    }
}
