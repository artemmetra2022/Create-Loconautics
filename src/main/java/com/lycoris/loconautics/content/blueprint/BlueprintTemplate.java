package com.lycoris.loconautics.content.blueprint;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lycoris.loconautics.LoconauticsConstants;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * A train blueprint: blocks in template space. Template (0,0,0) is the block right above the rail on the rail's
 * centre line, +Y is up and the front of the train points to -Z (north). Placement rotates it to the rail direction.
 */
public record BlueprintTemplate(String name, List<Entry> blocks, @Nullable BlockPos anchor) {

    /** @param material block that a copycat should copy, or null for non-copycat blocks */
    public record Entry(BlockPos pos, BlockState state, @Nullable BlockState material) {}

    public static BlueprintTemplate fromJson(JsonObject root) {
        String name = root.has("name") ? root.get("name").getAsString() : "Train";
        Map<String, BlockState> palette = new HashMap<>();
        if (root.has("palette")) {
            for (var e : root.getAsJsonObject("palette").entrySet()) {
                palette.put(e.getKey(), parse(e.getValue().getAsString()));
            }
        }
        List<Entry> out = new ArrayList<>();
        for (JsonElement el : root.getAsJsonArray("blocks")) {
            JsonObject o = el.getAsJsonObject();
            BlockState state;
            try {
                state = parse(o.get("state").getAsString());
            } catch (RuntimeException ex) {
                LoconauticsConstants.LOGGER.warn("[Blueprint] {}: skipped unknown block '{}': {}", name,
                        o.get("state").getAsString(), ex.getMessage());
                continue;
            }
            BlockState material = null;
            if (o.has("material")) {
                String m = o.get("material").getAsString();
                material = palette.containsKey(m) ? palette.get(m) : parse(m);
            }
            BlockPos from = readPos(o.has("pos") ? o.getAsJsonArray("pos") : o.getAsJsonArray("from"));
            BlockPos to = o.has("to") ? readPos(o.getAsJsonArray("to")) : from;
            for (int x = Math.min(from.getX(), to.getX()); x <= Math.max(from.getX(), to.getX()); x++) {
                for (int y = Math.min(from.getY(), to.getY()); y <= Math.max(from.getY(), to.getY()); y++) {
                    for (int z = Math.min(from.getZ(), to.getZ()); z <= Math.max(from.getZ(), to.getZ()); z++) {
                        out.add(new Entry(new BlockPos(x, y, z), state, material));
                    }
                }
            }
        }
        // later entries override earlier ones at the same cell, so a box can be carved with a second entry
        Map<BlockPos, Entry> cells = new java.util.LinkedHashMap<>();
        for (Entry e : out) {
            cells.remove(e.pos());
            cells.put(e.pos(), e);
        }
        BlockPos anchor = root.has("anchor") ? readPos(root.getAsJsonArray("anchor")) : null;
        cells.values().removeIf(e -> e.state().isAir());
        return new BlueprintTemplate(name, List.copyOf(cells.values()), anchor);
    }

    private static BlockPos readPos(JsonArray a) {
        return new BlockPos(a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt());
    }

    private static BlockState parse(String s) {
        try {
            return BlockStateParser.parseForBlock(BuiltInRegistries.BLOCK.asLookup(), s, false).blockState();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new IllegalArgumentException(e.getMessage(), e);
        }
    }
}
