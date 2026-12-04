package com.lycoris.loconautics.trainphysics.visual;

import com.lycoris.loconautics.LoconauticsConstants;
import com.lycoris.loconautics.config.BogeyRenderConfig;
import com.lycoris.loconautics.trainphysics.state.SableTrainClientRegistry;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlock;
import com.simibubi.create.content.trains.bogey.AbstractBogeyBlockEntity;
import dev.ryanhcode.sable.sublevel.ClientSubLevel;
import net.minecraft.core.Direction;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.joml.Quaterniondc;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

@OnlyIn(Dist.CLIENT)
public final class BogeyRenderFrame {

    public record Frame(Quaternionf local, Vector3f sway, Vector3f railOffset, Vector3f bodyCounter,
                        boolean railed) { }

    private static final Set<AbstractBogeyBlockEntity> RAILED_BACKWARDS =
            Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    /** Unit axes, read only. Kept here so the frame path does not allocate them per bogey. */
    private static final Vector3f UNIT_Y = new Vector3f(0.0f, 1.0f, 0.0f);
    private static final Vector3f UNIT_Z = new Vector3f(0.0f, 0.0f, 1.0f);

    /**
     * Reusable scratch for the intermediates of {@link #of}.
     *
     * That method runs once per bogey per frame from two render mixins, and every intermediate
     * used to be a fresh Quaternionf or Vector3f. Only the four values that end up inside the
     * returned Frame have to be new; everything else is written into this holder instead.
     * Client rendering is single threaded, so a ThreadLocal is enough and needs no locking.
     */
    private static final class Scratch {
        final Quaternionf swing = new Quaternionf();
        final Quaternionf interp = new Quaternionf();
        final Quaternionf body = new Quaternionf();
        final Quaternionf bodyInverse = new Quaternionf();
        final Quaternionf worldFrame = new Quaternionf();
        final Quaternionf lean = new Quaternionf();
        final Quaternionf level = new Quaternionf();
        final Vector3f forwardCar = new Vector3f();
        final Vector3f up = new Vector3f();
        final Vector3f carUp = new Vector3f();
        final Vector3f turn = new Vector3f();
    }

    private static final ThreadLocal<Scratch> SCRATCH = ThreadLocal.withInitial(Scratch::new);

    private BogeyRenderFrame() {
    }

    static boolean facesBackwards(AbstractBogeyBlockEntity be) {
        return RAILED_BACKWARDS.contains(be);
    }

    public static Frame of(AbstractBogeyBlockEntity be, ClientSubLevel sub, float partialTick) {
        Scratch scratch = SCRATCH.get();
        Vector3f offset = BogeyYawVisual.getRailLocalOffset(be, new Vector3f());
        Quaternionf local = new Quaternionf();
        Vector3f sway = new Vector3f(offset);
        // the server publishes a swing for exactly the bogeys that are off the rail, one loose bogey on an otherwise
        Quaternionf swing = BogeyYawVisual.getWheelSwing(be, scratch.swing);
        BogeyRailPoints.Chord walked = sub == null || derailed(sub) || swing != null
                ? null : BogeyRailPoints.chordAt(be, sub);
        boolean railed = walked != null;

        boolean axisX = be.getBlockState().getValue(AbstractBogeyBlock.AXIS) == Direction.Axis.X;
        if (walked == null) {
            double yaw = (axisX ? 90.0 : 0.0) + (RAILED_BACKWARDS.contains(be) ? 180.0 : 0.0);
            local.rotationY((float) Math.toRadians(yaw));
            if (swing != null) {
                local.premul(BogeySwingSmoother.interp(be, swing, partialTick, scratch.interp)).normalize();
            }
            sway.zero();
        } else {
            Quaterniondc bodyQ = sub.renderPose().orientation();
            Quaternionf body = scratch.body.set((float) bodyQ.x(), (float) bodyQ.y(),
                    (float) bodyQ.z(), (float) bodyQ.w());
            Quaternionf bodyInverse = scratch.bodyInverse.set(body).conjugate();
            Vector3f forwardCar = bodyInverse.transform(scratch.forwardCar.set((float) walked.forward().x,
                    (float) walked.forward().y, (float) walked.forward().z), scratch.forwardCar);
            boolean backwards = (axisX ? forwardCar.x : forwardCar.z) < 0.0f;
            if (backwards ? RAILED_BACKWARDS.add(be) : RAILED_BACKWARDS.remove(be)) {
                LoconauticsConstants.TRACE.warn("[bogeyroll] bogey={} now faces {} along its axis", be.getBlockPos(),
                        backwards ? "backwards" : "forwards");
            }
            Vector3f up = scratch.up.set((float) walked.up().x, (float) walked.up().y, (float) walked.up().z);
            if (BogeyRenderConfig.rolling()) {
                Quaternionf lean = SableTrainClientRegistry.lean(sub.getUniqueId(), partialTick);
                Quaternionf level = lean == null ? scratch.level.set(body)
                        : scratch.level.set(body).mul(scratch.lean.set(lean).conjugate());
                Vector3f carUp = level.transform(UNIT_Y, scratch.carUp);
                if (carUp.dot(up) > 0.0f) {
                    up.set(carUp);
                }
            }
            local.set(bodyInverse.mul(BogeyRailPoints.worldFrame(walked, up, scratch.worldFrame)));
            scaleTurn(local, scratch);
        }

        Vector3f counter = railed ? BogeyYawVisual.getBodyCounter(be, new Vector3f()) : new Vector3f();
        return new Frame(local, sway, offset, counter, railed);
    }

    private static boolean derailed(ClientSubLevel sub) {
        SableTrainClientRegistry.TrainMarker marker = SableTrainClientRegistry.get(sub.getUniqueId());
        return marker != null && marker.derailed();
    }

    private static void scaleTurn(Quaternionf localFrame, Scratch scratch) {
        float gain = BogeyTurnTweak.gain();
        if (gain == 0.0f) {
            return;
        }
        Vector3f f = localFrame.transform(UNIT_Z, scratch.turn);
        float yaw = (float) Math.atan2(f.x, f.z);
        localFrame.rotateY(yaw * gain).normalize();
    }
}
