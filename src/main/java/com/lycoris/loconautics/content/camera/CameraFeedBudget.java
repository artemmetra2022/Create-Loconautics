package com.lycoris.loconautics.content.camera;

/** Capture admission and pacing, independent of the game renderer. Times are monotonic ms. */
final class CameraFeedBudget {
    static final int MAX_FEEDS = 4;
    static final long IDLE_MS = 5000;
    static final long STALE_MS = 4500;
    private static final long RECLAIM_MS = 350;
    private static final long RECLAIM_FRAMES = 3;

    static boolean canReclaim(long framesWithoutRequest, long millisWithoutRequest) {
        return framesWithoutRequest >= RECLAIM_FRAMES && millisWithoutRequest >= RECLAIM_MS;
    }

    private long nextCapture = Long.MIN_VALUE;

    boolean ready(long now) {
        return now >= nextCapture;
    }

    void finish(long now, long duration, boolean success) {
        nextCapture = now + (success ? Math.max(250L, Math.min(1000L, duration * 8)) : 1000L);
    }

    void reset() {
        nextCapture = Long.MIN_VALUE;
    }
}
