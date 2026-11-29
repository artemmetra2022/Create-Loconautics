package com.lycoris.loconautics.content.blueprint;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.registry.LoconauticsRegistries;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.spawn.SableTrainSpawner;
import com.simibubi.create.content.trains.track.ITrackBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Right-click a track: the blueprint's blocks are placed above it and assembled into a Sable train
 * straight away. The result is an ordinary train, so blocks can be added/removed and the cab changed as usual.
 */
public class TrainBlueprintItem extends Item {

    /** Blueprints offered in the creative tab (the client has no datapack data). Any datapack id also works. */
    public static final List<String> TAB_IDS = List.of("diesel_locomotive", "electric_locomotive", "passenger_car", "boxcar",
            "diesel_locomotive_large", "electric_locomotive_large", "panorama_car", "boxcar_large");

    public TrainBlueprintItem(Properties properties) {
        super(properties);
    }

    public static ItemStack stackOf(String path) {
        ItemStack stack = new ItemStack(LoconauticsRegistries.TRAIN_BLUEPRINT.get());
        stack.set(LoconauticsRegistries.TRAIN_BLUEPRINT_ID.get(), path);
        return stack;
    }

    @Override
    public Component getName(ItemStack stack) {
        String id = stack.get(LoconauticsRegistries.TRAIN_BLUEPRINT_ID.get());
        if (id == null) {
            return super.getName(stack);
        }
        return Component.translatable("item.loconautics.train_blueprint.named",
                Component.translatable("loconautics.blueprint." + id.replace(':', '.').replace('/', '.')));
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        if (!(ctx.getLevel() instanceof ServerLevel level) || !(ctx.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }
        ItemStack stack = ctx.getItemInHand();
        String idStr = stack.get(LoconauticsRegistries.TRAIN_BLUEPRINT_ID.get());
        ResourceLocation id = idStr == null ? null
                : (idStr.contains(":") ? ResourceLocation.tryParse(idStr) : LoconauticsConstants.id(idStr));
        BlueprintTemplate template = id == null ? null : BlueprintLoader.get(id);
        if (template == null) {
            say(player, "blueprint_missing", idStr);
            return InteractionResult.FAIL;
        }
        BlockPos trackPos = ctx.getClickedPos();
        BlockState trackState = level.getBlockState(trackPos);
        if (!(trackState.getBlock() instanceof ITrackBlock track)) {
            say(player, "click_track");
            return InteractionResult.FAIL;
        }

        Vec3 look = player.getViewVector(1.0F);
        Vec3 axis = track.getNearestTrackAxis(level, trackPos, trackState, look).getFirst();
        Direction dir = railDirection(axis, look);
        if (dir == null) {
            say(player, "straight_only");
            return InteractionResult.FAIL;
        }
        Rotation rot = switch (dir) {
            case EAST -> Rotation.CLOCKWISE_90;
            case SOUTH -> Rotation.CLOCKWISE_180;
            case WEST -> Rotation.COUNTERCLOCKWISE_90;
            default -> Rotation.NONE;
        };

        BlockPos origin = trackPos.above();
        List<BlockPos> placed = new ArrayList<>();
        int blocked = 0;
        for (var e : template.blocks()) {
            BlockPos p = origin.offset(e.pos().rotate(rot));
            BlockState existing = level.getBlockState(p);
            if (!existing.isAir() && !existing.canBeReplaced()) {
                blocked++;
            }
        }
        if (blocked > 0) {
            say(player, "no_room", blocked);
            return InteractionResult.FAIL;
        }

        for (var e : template.blocks()) {
            BlockPos p = origin.offset(e.pos().rotate(rot));
            level.setBlock(p, e.state().rotate(rot), 2);
            placed.add(p);
            if (e.material() != null) {
                BlockEntity be = level.getBlockEntity(p);
                if (be != null) {
                    BlueprintMaterials.apply(be, e.material());
                }
            }
        }

        BlockPos anchor = template.anchor() != null ? origin.offset(template.anchor().rotate(rot)) : placed.get(0);
        SableTrain train = SableTrainSpawner.assembleAt(level, anchor, Vec3.atLowerCornerOf(dir.getNormal()),
                player.getUUID(), template.name());
        if (train == null) {
            for (BlockPos p : placed) {
                level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
            }
            say(player, "assemble_failed");
            return InteractionResult.FAIL;
        }
        if (!player.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return InteractionResult.CONSUME;
    }

    /** Horizontal rail direction facing the way the player looks, or null for diagonal/sloped rails. */
    private static Direction railDirection(Vec3 axis, Vec3 look) {
        double ax = Math.abs(axis.x), az = Math.abs(axis.z);
        double len = Math.sqrt(ax * ax + az * az);
        if (len < 1e-6 || Math.max(ax, az) / len < 0.95) {
            return null;
        }
        if (ax > az) {
            return look.x >= 0 ? Direction.EAST : Direction.WEST;
        }
        return look.z >= 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static void say(ServerPlayer player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("loconautics.blueprint.error." + key, args), true);
    }
}
