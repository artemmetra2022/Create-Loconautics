package com.lycoris.loconautics.content.schedule.map.client;

public class MapCamera {

    public static final double MIN_ZOOM = 1.0;
    public static final double MAX_ZOOM = 8.0;
    public static final double ZOOM_STEP = 1.25;

    private static final float CAM_LERP_SPEED = 0.25f;
    private static CameraState savedCameraState;

    public record CameraState(double camX, double camZ, double zoom) {}

    private double camX, camZ, zoom;
    private double targetCamX, targetCamZ, targetZoom;
    private double viewportAspect = 1.0;
    private final int viewOriginX, viewOriginZ, gridChunks;

    public MapCamera(int viewOriginX, int viewOriginZ, int gridChunks, int centerChunkX, int centerChunkZ) {
        this.viewOriginX = viewOriginX;
        this.viewOriginZ = viewOriginZ;
        this.gridChunks = gridChunks;

        CameraState saved = savedCameraState;
        if (saved != null) {
            this.camX = saved.camX;
            this.camZ = saved.camZ;
            this.zoom = saved.zoom;
        } else {
            this.camX = centerChunkX;
            this.camZ = centerChunkZ;
            this.zoom = MIN_ZOOM;
        }
        this.targetCamX = camX;
        this.targetCamZ = camZ;
        this.targetZoom = zoom;
    }

    public void setViewportAspect(double aspect) {
        viewportAspect = Math.max(0.1, aspect);
        clampCamera();
    }

    public void tick() {
        double dx = targetCamX - camX, dz = targetCamZ - camZ, dZm = targetZoom - zoom;
        if (dx * dx + dz * dz > 1e-6) { camX += dx * CAM_LERP_SPEED; camZ += dz * CAM_LERP_SPEED; }
        else if (dx != 0 || dz != 0) { camX = targetCamX; camZ = targetCamZ; }

        if (Math.abs(dZm) > 1e-7) zoom += dZm * CAM_LERP_SPEED;
        else if (dZm != 0) zoom = targetZoom;

        clampCamera();
    }

    public void saveState() {
        savedCameraState = new CameraState(camX, camZ, zoom);
    }

    public void zoomAt(double mx, double my, double sy, int mapAreaX, int mapAreaY,
                       int mapAreaWidth, int mapAreaHeight) {
        double aspect = mapAreaWidth / (double) Math.max(1, mapAreaHeight);
        double oldVZ = gridChunks / zoom;
        double oldVX = oldVZ * aspect;
        double ccx = camX - oldVX / 2 + ((mx - mapAreaX) / mapAreaWidth) * oldVX;
        double ccz = camZ - oldVZ / 2 + ((my - mapAreaY) / (double) mapAreaHeight) * oldVZ;
        double old = targetZoom;
        if (sy > 0) targetZoom = Math.min(MAX_ZOOM, targetZoom * ZOOM_STEP);
        else if (sy < 0) targetZoom = Math.max(minZoom(), targetZoom / ZOOM_STEP);
        if (targetZoom != old) {
            double newVZ = gridChunks / targetZoom;
            double newVX = newVZ * aspect;
            targetCamX = ccx - ((mx - mapAreaX) / mapAreaWidth - 0.5) * newVX;
            targetCamZ = ccz - ((my - mapAreaY) / (double) mapAreaHeight - 0.5) * newVZ;
        }
    }

    /** Smoothly recenter the camera without snapping while following a moving train. */
    public void setTargetCenter(double x, double z) {
        this.targetCamX = x;
        this.targetCamZ = z;
        clampCamera();
    }


    public void setImmediate(double x, double z) {
        this.camX = x;
        this.camZ = z;
        this.targetCamX = x;
        this.targetCamZ = z;
        clampCamera();
    }

    private double minZoom() {
        return Math.max(MIN_ZOOM, viewportAspect);
    }

    private void clampCamera() {
        zoom = Math.max(minZoom(), zoom);
        targetZoom = Math.max(minZoom(), targetZoom);
        // Horizontal coverage follows the map viewport aspect ratio. The camera
        // itself remains in chunk coordinates, so panning/zooming stays geographic.
        double aspect = viewportAspect;
        double hvX = gridChunks / zoom * aspect / 2.0;
        double hvZ = gridChunks / zoom / 2.0;
        double mnX = viewOriginX + hvX, mxX = viewOriginX + gridChunks - hvX;
        camX = mnX > mxX ? viewOriginX + gridChunks / 2.0 : Math.max(mnX, Math.min(mxX, camX));
        double mnZ = viewOriginZ + hvZ, mxZ = viewOriginZ + gridChunks - hvZ;
        camZ = mnZ > mxZ ? viewOriginZ + gridChunks / 2.0 : Math.max(mnZ, Math.min(mxZ, camZ));

        double thX = gridChunks / targetZoom * aspect / 2.0;
        double thZ = gridChunks / targetZoom / 2.0;
        double tnX = viewOriginX + thX, txX = viewOriginX + gridChunks - thX;
        targetCamX = tnX > txX ? viewOriginX + gridChunks / 2.0 : Math.max(tnX, Math.min(txX, targetCamX));
        double tnZ = viewOriginZ + thZ, txZ = viewOriginZ + gridChunks - thZ;
        targetCamZ = tnZ > txZ ? viewOriginZ + gridChunks / 2.0 : Math.max(tnZ, Math.min(txZ, targetCamZ));
    }

    public double getCamX() { return camX; }
    public double getCamZ() { return camZ; }
    public double getZoom() { return zoom; }
}
