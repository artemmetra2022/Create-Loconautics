package com.lycoris.loconautics.content.trainlighting;

import foundry.veil.api.client.render.VeilRenderSystem;
import foundry.veil.api.client.render.light.data.PointLightData;
import org.joml.Vector3d;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Veil dynamic light implementation of {@link HeadlightSink}.
 *
 * This is the only class in the mod that touches Veil. It is constructed from a guarded
 * branch in {@link TrainLightingClientRenderer}, so when Veil is absent the JVM never has
 * to resolve any of the types imported here.
 */
final class VeilHeadlightSink implements HeadlightSink {

    private static final int HEADLIGHT_COLOR = 0xFFF2D6;

    private final Map<UUID, PointLightData> lights = new HashMap<>();

    @Override
    public void update(UUID id, Vector3d position, float radius, float brightness) {
        PointLightData light = lights.computeIfAbsent(id, key -> create(radius));
        light.setRadius(radius);
        light.getPositionMutable().set(position);
        light.setBrightness(brightness);
    }

    private static PointLightData create(float radius) {
        PointLightData data = new PointLightData();
        data.setColor(HEADLIGHT_COLOR);
        data.setRadius(radius);
        data.setBrightness(0.0f);
        data.setOcclusionEnabled(true);
        VeilRenderSystem.renderer().getLightRenderer().addLight(data);
        return data;
    }

    @Override
    public void disable(UUID id) {
        PointLightData light = lights.get(id);
        if (light != null) light.setBrightness(0.0f);
    }

    @Override
    public void disableAll() {
        lights.values().forEach(light -> light.setBrightness(0.0f));
    }
}
