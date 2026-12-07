package com.lycoris.loconautics.client.ponder;

import net.minecraft.network.chat.Component;

/** Resolves storyboard titles and captions from the active game language. */
final class PonderText {
    private PonderText() {
    }

    static String get(String key) {
        return Component.translatable(key).getString();
    }
}
