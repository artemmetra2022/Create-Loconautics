package com.lycoris.loconautics.foundation.ui;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** Shared readout formatting and age for screens that poll live server data. */
public final class LiveUi {
    private LiveUi() {}

    public static boolean isStale(long receivedAt) {
        return System.nanoTime() - receivedAt >= TimeUnit.SECONDS.toNanos(3);
    }

    public static Component snapshotStatus(long receivedAt) {
        long age = Math.max(0, TimeUnit.NANOSECONDS.toSeconds(System.nanoTime() - receivedAt));
        return Component.translatable(isStale(receivedAt) ? "gui.loconautics.ui.stale" : "gui.loconautics.ui.fresh", age);
    }

    public static Component speed(double blocksPerSecond) {
        return Component.translatable("gui.loconautics.ui.speed", String.format(Locale.ROOT, "%.1f",
                Math.abs(blocksPerSecond) * 3.6));
    }

    public static String fit(Font font, String text, int pixels) {
        if (text == null || pixels <= 0) return "";
        if (font.width(text) <= pixels) return text;
        String ellipsis = "…";
        int remaining = pixels - font.width(ellipsis);
        return remaining <= 0 ? "" : font.plainSubstrByWidth(text, remaining) + ellipsis;
    }
}
