package com.lycoris.loconautics.content.blueprint;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.lycoris.loconautics.LoconauticsConstants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Loads data/&lt;ns&gt;/train_blueprints/*.json (server side). Add a file and /reload to add a train. */
public final class BlueprintLoader extends SimpleJsonResourceReloadListener {

    private static final Gson GSON = new Gson();
    public static final String DIRECTORY = "train_blueprints";

    private static volatile Map<ResourceLocation, BlueprintTemplate> loaded = Map.of();

    public BlueprintLoader() {
        super(GSON, DIRECTORY);
    }

    @Nullable
    public static BlueprintTemplate get(ResourceLocation id) {
        return loaded.get(id);
    }

    @Override
    protected void apply(Map<ResourceLocation, JsonElement> files, ResourceManager manager, ProfilerFiller profiler) {
        Map<ResourceLocation, BlueprintTemplate> parsed = new HashMap<>();
        for (var e : files.entrySet()) {
            try {
                parsed.put(e.getKey(), BlueprintTemplate.fromJson(GSON.fromJson(e.getValue(), JsonObject.class)));
            } catch (RuntimeException ex) {
                LoconauticsConstants.LOGGER.error("[Blueprint] bad blueprint {}", e.getKey(), ex);
            }
        }
        loaded = Map.copyOf(parsed);
        LoconauticsConstants.LOGGER.info("[Blueprint] loaded {} train blueprints", loaded.size());
    }
}
