package com.lycoris.loconautics.content.trainlighting;

import org.joml.Vector3d;

import java.util.UUID;

/**
 * Where the locomotive headlight glow goes.
 *
 * The real implementation lives behind Veil, which is an optional dependency, so this
 * interface is what the renderer talks to. Keeping Veil out of the renderer's own class
 * is what stops the client from failing to load when Veil is not installed: a JVM only
 * resolves the classes of an implementation once something actually constructs one.
 */
interface HeadlightSink {

    HeadlightSink NONE = new HeadlightSink() {
        @Override
        public void update(UUID id, Vector3d position, float radius, float brightness) {
        }

        @Override
        public void disable(UUID id) {
        }

        @Override
        public void disableAll() {
        }
    };

    void update(UUID id, Vector3d position, float radius, float brightness);

    void disable(UUID id);

    void disableAll();
}
