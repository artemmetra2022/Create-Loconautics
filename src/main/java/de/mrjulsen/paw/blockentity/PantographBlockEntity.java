package de.mrjulsen.paw.blockentity;

import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.function.UnaryOperator;

import net.minecraft.core.HolderLookup;
import org.joml.Vector3d;
import org.joml.Vector3f;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import de.mrjulsen.paw.util.Const;
import de.mrjulsen.wires.graph.NewWireCollision;
import de.mrjulsen.wires.graph.WireGraph;
import dev.ryanhcode.sable.Sable;
import dev.ryanhcode.sable.sublevel.ServerSubLevel;
import de.mrjulsen.wires.WiresApi;
import de.mrjulsen.wires.debug.WireDebugRenderer;
import de.mrjulsen.wires.graph.WireGraphClient;
import de.mrjulsen.wires.graph.WireGraphManager;
import de.mrjulsen.wires.graph.NewWireCollision.WireBlockCollision;
import com.lycoris.loconautics.trainphysics.fx.ParticleWorldLock;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.createmod.catnip.math.VecHelper;
import software.bernie.geckolib.animatable.GeoAnimatable;
import software.bernie.geckolib.animatable.GeoBlockEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.loading.math.MathParser;
import software.bernie.geckolib.util.GeckoLibUtil;

public class PantographBlockEntity extends SmartBlockEntity implements GeoBlockEntity  {

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
	private static final RawAnimation ANIM_WIRE_CONTACT = RawAnimation.begin().thenPlayAndHold("wire_contact");
	private static final RawAnimation ANIM_EXPAND = RawAnimation.begin().thenPlay("expand").thenPlayAndHold("wire_contact");
	private static final RawAnimation ANIM_COLLAPSE = RawAnimation.begin().thenPlayAndHold("collapse");    

    public static final String NBT_EXPANDABLE = "IsExpandable";
    private static final String NBT_EXPANDED = "IsExpanded";
    private static final String NBT_CONTACT_HEIGHT = "ContactHeight";
    private static final String NBT_WIRE_CONTACT = "WireContact";
    private static final int SABLE_CONTACT_CHECK_INTERVAL = 2;
    
    public static final double MAX_HEIGHT = 3.6D;
    public static final double MAX_HEIGHT_PIXELS = MAX_HEIGHT / Const.PIXEL;
    public static final double MIN_HEIGHT_PIXELS = 13D + Const.PIXEL;
    public static final double MIN_HEIGHT = Const.PIXEL * MIN_HEIGHT_PIXELS;
    public static final double FORWARD_OFFSET = Const.PIXEL * 4;
    public static final double MAX_WIDTH = 2.5D;
    public static final double DELTA_HEIGHT = MAX_HEIGHT - MIN_HEIGHT;
    public static final double DELTA_HEIGHT_PIXELS = MAX_HEIGHT_PIXELS - MIN_HEIGHT_PIXELS;
    public static final double ARM_LENGTH = 36;
    public static final double ARM_LENGTH_DOUBLE_POW = 2 * Math.pow(ARM_LENGTH, 2);
    public static final double BASE_ANGLE = Math.toDegrees(Math.acos((ARM_LENGTH_DOUBLE_POW - Math.pow(1.5, 2)) / ARM_LENGTH_DOUBLE_POW));
    public static final double START_ANGLE = Math.toDegrees(Math.acos((ARM_LENGTH_DOUBLE_POW - Math.pow(((0.04) * DELTA_HEIGHT_PIXELS), 2)) / ARM_LENGTH_DOUBLE_POW));
    public static final Vector3d BASE_UP_VECTOR = new Vector3d(0, 1, 0).normalize().mul(MAX_HEIGHT);
    public static final Vector3d BASE_RIGHT_VECTOR = new Vector3d(1, 0, 0).normalize().mul(MAX_WIDTH / 2d);
    public static final Vector3d BASE_FORWARD_VECTOR = new Vector3d(0, 0, 1).normalize().mul(FORWARD_OFFSET);

    // Client only, unsaved
    private Vector3d currentPos;
    private UnaryOperator<Vector3d> rotationFunc = v -> v;
    private double catenaryWireHeight = DELTA_HEIGHT;
    private final LerpedFloat animationTransition = LerpedFloat.linear().startWithValue(catenaryWireHeight);
 
    // state
    private boolean expanded = false;
    private boolean wireContact = false;
    // NBT restores the visual state; traction waits for a fresh Sable wire check.
    private boolean tractionContact;
    private boolean stateChanged = false;
    // Client-only visual effect throttle. Sparks are emitted only while the collector
    // is raised and the wire collision check reports actual contact.
    private int contactSparkTicks = 0;
    private int sparkTransitionTicks = 0;
    private boolean sparkTransitionContact = false;

    // properties
    private boolean expandable = false;

    // Debug
    public Vector3f debug_wireCollisionA = new Vector3f();
    public Vector3f debug_wireCollisionB = new Vector3f();
    public double debug_hitHeight = 0;

    public PantographBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    public Vector3d getCurrentPos() {
        return currentPos;
    }

    public Vector3d rotate(Vector3d vec) {
        return rotationFunc.apply(vec);
    }

    public void toggleExpandable() {
        setExpandable(!isExpandable());
        notifyUpdate();
    }

    public void setExpandable(boolean b) {
        if (level != null && level.isClientSide && this.expandable != b) {
            // A short effect window is opened only by an explicit raise/lower command.
            // Changes in wire height while the train moves do not trigger sparks.
            sparkTransitionTicks = 15;
            sparkTransitionContact = this.wireContact;
            contactSparkTicks = 0;
        }
        if (this.expandable != b) tractionContact = false;
        this.expandable = b;
    }

    public boolean isExpandable() {
        return this.expandable;
    }

    protected void setExpanded(boolean b) {        
        this.stateChanged = this.expanded != b;
        this.expanded = b;
    }

    public boolean isExpanded() {
        return this.expanded;
    }

    /** True only when the raised collector physically intersects a catenary wire. */
    public boolean isInWireContact() {
        return this.wireContact;
    }

    public boolean hasTractionContact() {
        return !isRemoved() && tractionContact;
    }

    private void updateExpandedState(boolean value, double contactHeight, boolean wireContact) {
        boolean stateChanged = this.expanded != value;
        boolean powerChanged = this.wireContact != wireContact;
        boolean heightChanged = Math.abs(this.catenaryWireHeight - Math.max(0, contactHeight)) > 0.05;
        setExpanded(value);
        this.wireContact = wireContact;
        this.catenaryWireHeight = Math.max(0, contactHeight);
        if ((stateChanged || powerChanged || heightChanged) && level != null && !level.isClientSide) {
            notifyUpdate();
            if (stateChanged || powerChanged) {
                level.updateNeighborsAt(worldPosition, getBlockState().getBlock());
            }
        }
        // Always update the target: if the wire leaves the reachable area, the
        // collector must retract instead of freezing at its previous height.
        animationTransition.chase(expanded ? this.catenaryWireHeight : 0, 0.2, Chaser.LINEAR);
    }

    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        tag.putBoolean(NBT_EXPANDABLE, expandable);
        tag.putBoolean(NBT_EXPANDED, expanded);
        tag.putBoolean(NBT_WIRE_CONTACT, wireContact);
        tag.putDouble(NBT_CONTACT_HEIGHT, catenaryWireHeight);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean(NBT_EXPANDABLE, expandable);
        tag.putBoolean(NBT_EXPANDED, expanded);
        tag.putBoolean(NBT_WIRE_CONTACT, wireContact);
        tag.putDouble(NBT_CONTACT_HEIGHT, catenaryWireHeight);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        setExpandable(tag.getBoolean(NBT_EXPANDABLE));
        setExpanded(tag.getBoolean(NBT_EXPANDED));
        wireContact = tag.getBoolean(NBT_WIRE_CONTACT);
        if (!clientPacket) tractionContact = false;
        catenaryWireHeight = tag.contains(NBT_CONTACT_HEIGHT)
                ? tag.getDouble(NBT_CONTACT_HEIGHT) : (expanded ? DELTA_HEIGHT : 0);
        animationTransition.chase(expanded ? catenaryWireHeight : 0, 0.2, Chaser.LINEAR);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, state -> {
            if (state.getController().getCurrentRawAnimation() == null && isExpanded()) {
                state.setAnimation(ANIM_WIRE_CONTACT);
            }
            if (stateChanged) {
                if (isExpanded()) {
                    state.setAnimation(ANIM_EXPAND);
                } else {
                    state.setAnimation(ANIM_COLLAPSE);
                }
                stateChanged = false;
            }
            return PlayState.CONTINUE;
        })
            .setAnimationSpeed(0.25f)
        );
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }


    @Override
    public AABB getRenderBoundingBox() {
        AABB aabb = new AABB(worldPosition.offset(-2, 0, -2));
        return aabb.expandTowards(4, 4, 4);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}


    @Override
    public void tick() {
        // Loconautics trains are Sable sublevels rather than ordinary Create contraptions.
        // Resolve their world-space transform and query the same PAW wire graph on the server.
        if (level != null && !level.isClientSide
                && Math.floorMod(level.getGameTime() + worldPosition.asLong(), SABLE_CONTACT_CHECK_INTERVAL) == 0) {
            ServerSubLevel subLevel = Sable.HELPER.getContaining(this) instanceof ServerSubLevel serverSubLevel
                    ? serverSubLevel : null;
            if (subLevel != null && !subLevel.isRemoved()) {
                updateSableContact(subLevel);
            } else {
                tractionContact = false;
                // Preserve upstream behaviour for a standalone block; moving Create contraptions
                // are updated by PantographMovementBehaviour on the client.
                // A standalone collector can still animate upward, but does not claim electrical contact.
                updateExpandedState(isExpandable(), isExpandable() ? DELTA_HEIGHT : 0, false);
            }
        }
        // Stationary/Sable pantographs are ticked here. Moving contraptions emit
        // their transition effect from contraptionTick() exactly once per movement tick.
        if (level != null && level.isClientSide && currentPos == null) {
            tickContactSparks();
        }
        commonTick();
    }

    private void updateSableContact(ServerSubLevel subLevel) {
        Vec3 localAnchor = Vec3.atCenterOf(worldPosition).add(0, MIN_HEIGHT - 0.5D, 0);
        Vec3 worldAnchor = Sable.HELPER.projectOutOfSubLevel(level, localAnchor);
        if (worldAnchor == null) {
            tractionContact = false;
            updateExpandedState(false, 0, false);
            return;
        }

        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        if (facing.getAxis() == Axis.X) {
            facing = facing.getOpposite();
        }
        final double yRot = facing.toYRot();
        final Vec3 anchor = worldAnchor;
        final UnaryOperator<Vector3d> transform = vector -> {
            Vec3 localVector = VecHelper.rotate(
                    new Vec3(vector.x(), vector.y(), vector.z()), yRot, Axis.Y);
            Vec3 projected = Sable.HELPER.projectOutOfSubLevel(level, localAnchor.add(localVector));
            return projected == null
                    ? new Vector3d(vector)
                    : new Vector3d(projected.x - anchor.x, projected.y - anchor.y, projected.z - anchor.z);
        };

        Vector3d position = new Vector3d(worldAnchor.x, worldAnchor.y, worldAnchor.z);
        Vector3d up = transform.apply(BASE_UP_VECTOR);
        Vector3d right = transform.apply(BASE_RIGHT_VECTOR);
        Vector3d forward = transform.apply(BASE_FORWARD_VECTOR);
        Vector3d contactOrigin = new Vector3d(position).add(forward);
        double contactHeight = calculateWireContact(subLevel.getLevel(), contactOrigin, up, right);
        boolean contact = isExpandable() && contactHeight >= 0;
        tractionContact = contact;
        updateExpandedState(contact, contactHeight, contact);
    }

    public void contraptionTick() {
        // As a moving Create contraption, movement behaviour updates the wire-contact
        // geometry client-side; emit the sparks from that same client tick.
        if (level != null && level.isClientSide) {
            tickContactSparks();
        }
        commonTick();
    }

    protected void commonTick() {
        super.tick();
        animationTransition.tickChaser();
    }


    public void updateContraptionValues(Vector3d worldPos, UnaryOperator<Vector3d> rotationFunc) {
        this.currentPos = worldPos;
        this.rotationFunc = rotationFunc;
        
        final Vector3d currPos = this.currentPos == null
                ? new Vector3d(getBlockPos().getX(), getBlockPos().getY(), getBlockPos().getZ())
                : new Vector3d(this.currentPos);
        final Vector3d upVec = this.rotationFunc == null ? BASE_UP_VECTOR : this.rotationFunc.apply(BASE_UP_VECTOR);
        final Vector3d rightVec = this.rotationFunc == null ? BASE_RIGHT_VECTOR : this.rotationFunc.apply(BASE_RIGHT_VECTOR);
        final Vector3d forwardVec = this.rotationFunc == null ? BASE_FORWARD_VECTOR : this.rotationFunc.apply(BASE_FORWARD_VECTOR);
        currPos.add(forwardVec);
        
        // Keep the raw collision result until after the contact flag is calculated.
        // Clamping -1 to 0 first would make every raised pantograph look connected,
        // producing sparks continuously while the train is moving.
        double detectedHeight = calculateWireContact(level, currPos, upVec, rightVec);
        boolean hasWireContact = detectedHeight >= 0;
        this.wireContact = this.expandable && hasWireContact;
        this.setExpanded(this.wireContact);
        this.catenaryWireHeight = hasWireContact ? Math.min(detectedHeight, DELTA_HEIGHT) : 0;

        // Retarget every movement tick so the head follows rising/falling wire spans
        // and retracts smoothly if the wire temporarily leaves the detection volume.
        animationTransition.chase(this.expanded ? this.catenaryWireHeight : 0, 0.2, Chaser.LINEAR);
    }
    
    /** Emits a small arc only during the explicit raising/lowering animation window. */
    private void tickContactSparks() {
        if (level == null || !level.isClientSide || sparkTransitionTicks <= 0) {
            contactSparkTicks = 0;
            return;
        }

        // Latch contact at the start of lowering; during raising, contact may
        // become true a few ticks after the command reaches the client.
        sparkTransitionContact |= wireContact;
        sparkTransitionTicks--;
        if (!sparkTransitionContact) {
            return;
        }
        if (++contactSparkTicks < 3) {
            return;
        }
        contactSparkTicks = 0;

        Vec3 contact = getSparkContactPosition();
        if (contact == null) {
            return;
        }

        // Three lightweight particles per burst, emitted every third tick.
        for (int i = 0; i < 3; i++) {
            double offsetX = (level.random.nextDouble() - 0.5D) * 0.045D;
            double offsetY = level.random.nextDouble() * 0.045D;
            double offsetZ = (level.random.nextDouble() - 0.5D) * 0.045D;
            double velocityX = (level.random.nextDouble() - 0.5D) * 0.045D;
            double velocityY = 0.015D + level.random.nextDouble() * 0.035D;
            double velocityZ = (level.random.nextDouble() - 0.5D) * 0.045D;
            ParticleWorldLock.addParticle(level, ParticleTypes.ELECTRIC_SPARK,
                    contact.x + offsetX, contact.y + offsetY, contact.z + offsetZ,
                    velocityX, velocityY, velocityZ);
        }
    }

    /** World-space position at the collector head; supports moving Create contraptions and Sable sublevels. */
    private Vec3 getSparkContactPosition() {
        if (currentPos != null) {
            Vector3d up = rotationFunc.apply(new Vector3d(BASE_UP_VECTOR)).normalize();
            Vector3d forward = rotationFunc.apply(new Vector3d(BASE_FORWARD_VECTOR));
            Vector3d point = new Vector3d(currentPos).add(forward).add(up.mul(catenaryWireHeight));
            return new Vec3(point.x, point.y, point.z);
        }

        Vec3 localAnchor = Vec3.atCenterOf(worldPosition).add(0, MIN_HEIGHT - 0.5D, 0);
        Vec3 worldAnchor = Sable.HELPER.projectOutOfSubLevel(level, localAnchor);
        if (worldAnchor == null) {
            return null;
        }
        Direction facing = getBlockState().getValue(HorizontalDirectionalBlock.FACING);
        if (facing.getAxis() == Axis.X) {
            facing = facing.getOpposite();
        }
        double yRot = facing.toYRot();
        Vec3 up = VecHelper.rotate(new Vec3(BASE_UP_VECTOR.x, BASE_UP_VECTOR.y, BASE_UP_VECTOR.z), yRot, Axis.Y).normalize();
        Vec3 forward = VecHelper.rotate(new Vec3(BASE_FORWARD_VECTOR.x, BASE_FORWARD_VECTOR.y, BASE_FORWARD_VECTOR.z), yRot, Axis.Y);
        Vec3 contactOrigin = worldAnchor.add(forward);
        return contactOrigin.add(up.scale(catenaryWireHeight));
    }


    public void applyMolangVariables() {
        MathParser.setVariable("query.height_percentage", () -> {
            double p = 1D / DELTA_HEIGHT * animationTransition.getValue(AnimationTickHolder.getPartialTicks(level));
            return p;
        });
        MathParser.setVariable("query.func", () -> {
            double p = MathParser.getVariableFor("query.height_percentage").get();
            return getArmAngle(p);
        });
        MathParser.setVariable("query.head_rotation", () -> {
            return 0;//calculateWireContactSlope(currentPos, upVec, rightVec);
        });
    } 

    public static final double getArmAngle(double heightPercentage) {
        return Math.toDegrees(Math.acos((ARM_LENGTH_DOUBLE_POW - Math.pow(((heightPercentage + 0.04) * DELTA_HEIGHT_PIXELS), 2)) / ARM_LENGTH_DOUBLE_POW));
    }

    private double calculateWireContact(Level graphLevel, Vector3d worldPosition, Vector3d upVec, Vector3d rightVec) {
        if (WireDebugRenderer.enabled()) {
            debug_hitHeight = 0;
            debug_wireCollisionA = new Vector3f();
            debug_wireCollisionB = new Vector3f();
        }
        
        Vector3d pA = new Vector3d(worldPosition).sub(rightVec);
        Vector3d pB = new Vector3d(worldPosition).add(rightVec);
        Iterator<BlockPos> poses = findIntersectingBlocks(pA, pB, upVec).iterator();
        double result = MAX_HEIGHT;
        boolean hasWire = false;
        while (poses.hasNext()) {
            BlockPos pos = poses.next();
            Iterable<WireBlockCollision> collisions = getWireCollisions(graphLevel, pos);
            for (WireBlockCollision c : collisions) {
                Vector3d d = checkWireIntersection(
                    new Vector3d(c.getAbsoluteInVector().x, c.getAbsoluteInVector().y, c.getAbsoluteInVector().z),
                    new Vector3d(c.getAbsoluteOutVector().x, c.getAbsoluteOutVector().y, c.getAbsoluteOutVector().z),
                    pA,
                    pB,
                    upVec
                );
                if (d != null) {
                    // Measure distance along the pantograph's transformed up axis.
                    // Using only world-Y made the displayed height incorrect whenever
                    // the contraption was rotated and could appear locked to one height.
                    double rY = new Vector3d(d).sub(worldPosition)
                            .dot(new Vector3d(upVec).normalize());
                    if (rY < 0) {
                        continue;
                    }
                    if (rY < result) {
                        result = rY;
                        if (WireDebugRenderer.enabled()) {
                            debug_hitHeight = rY;
                            debug_wireCollisionA = new Vector3f((float)c.getAbsoluteInVector().x, (float)c.getAbsoluteInVector().y, (float)c.getAbsoluteInVector().z);
                            debug_wireCollisionB = new Vector3f((float)c.getAbsoluteOutVector().x, (float)c.getAbsoluteOutVector().y, (float)c.getAbsoluteOutVector().z);
                        }
                    }
                    hasWire = true;
                }
            }
        }
        return hasWire ? result : -1;
    }
    
    private Iterable<WireBlockCollision> getWireCollisions(Level graphLevel, BlockPos pos) {
        if (graphLevel.isClientSide) {
            WireGraphClient graph = WireGraphManager.getClient(graphLevel, WiresApi.PAW_CATENARY_WIRES);
            return graph.getCollisionsInBlock(pos).stream()
                    .flatMap(collision -> collision.collisionsInBlock(pos).stream()).toList();
        }
        WireGraph graph = WireGraphManager.get(graphLevel, WiresApi.PAW_CATENARY_WIRES);
        return graph.getCollisionsInBlock(pos).stream()
                .flatMap(collision -> collision.collisionsInBlock(pos).stream()).toList();
    }

    private double calculateWireContactSlope(Vector3d worldPosition, Vector3d upVec, Vector3d rightVec) {
        Vector3d pA = new Vector3d(worldPosition).sub(rightVec);
        Vector3d pB = new Vector3d(worldPosition).add(rightVec);
        Iterator<BlockPos> poses = findIntersectingBlocks(pA, pB, upVec).iterator();
        WireGraphClient net = WireGraphManager.getClient(level, WiresApi.PAW_CATENARY_WIRES);
        while (poses.hasNext()) {
            BlockPos pos = poses.next();
            for (WireBlockCollision c : net.getCollisionsInBlock(pos).stream().flatMap(x -> x.collisionsInBlock(pos).stream()).toList()) {
                Vector3d d = checkWireIntersection(
                    new Vector3d(c.getAbsoluteInVector().x, c.getAbsoluteInVector().y, c.getAbsoluteInVector().z),
                    new Vector3d(c.getAbsoluteOutVector().x, c.getAbsoluteOutVector().y, c.getAbsoluteOutVector().z),
                    pA,
                    pB,
                    upVec
                );
                if (d != null) {
                    return slope(new Vector3d(c.getAbsoluteInVector().x, c.getAbsoluteInVector().y, c.getAbsoluteInVector().z), new Vector3d(c.getAbsoluteOutVector().x, c.getAbsoluteOutVector().y, c.getAbsoluteOutVector().z));
                }
            }
        }        
        return 0;
    }
    
    protected static Vector3d checkWireIntersection(Vector3d c, Vector3d d, Vector3d a, Vector3d b, Vector3d direction) {
        Vector3d AB = new Vector3d(b).sub(a);
        Vector3d vDir = new Vector3d(direction);
    
        Vector3d normal = new Vector3d();
        AB.cross(vDir, normal);
        Vector3d CD = new Vector3d(d).sub(c);
        double numerator = normal.dot(new Vector3d(a).sub(c));
        double denominator = normal.dot(CD);
        if (Math.abs(denominator) < 1e-8) {
            return null;
        }
    
        double t = numerator / denominator;
        if (t < 0 || t > 1) {
            return null;
        }
    
        Vector3d intersection = new Vector3d(c).add(CD.mul(t));
        Vector3d AP = new Vector3d(intersection).sub(a);
        double u = AP.dot(AB) / AB.lengthSquared();
        double v = AP.dot(vDir) / vDir.lengthSquared();
    
        if (u < 0 || u > 1 || v < 0 || v > 1) {
            return null;
        }
        
        return intersection;
    }
    
    private static double slope(Vector3d pointA, Vector3d pointB) {
        Vector3d direction = new Vector3d();
        pointB.sub(pointA, direction);
        double projectionXY = Math.sqrt(direction.x * direction.x + direction.y * direction.y);
        double slopeAngle = Math.atan2(direction.z, projectionXY);
        return Math.toDegrees(slopeAngle) + 90;
    }

    protected static Set<BlockPos> findIntersectingBlocks(Vector3d a, Vector3d b, Vector3d v) {
        Set<BlockPos> intersections = new HashSet<>();
        Vector3d ab = new Vector3d(b).sub(a);
        Vector3d normal = new Vector3d(ab).cross(v);
        Vector3d min = new Vector3d(a);
        Vector3d max = new Vector3d(a);

        min.min(b).min(new Vector3d(a).add(v)).min(new Vector3d(b).add(v));
        max.max(b).max(new Vector3d(a).add(v)).max(new Vector3d(b).add(v));

        for (int x = (int) Math.floor(min.x); x <= Math.ceil(max.x); x++) {
            for (int y = (int) Math.floor(min.y); y <= Math.ceil(max.y); y++) {
                for (int z = (int) Math.floor(min.z); z <= Math.ceil(max.z); z++) {
                    Vector3d blockCenter = new Vector3d(x + 0.5, y + 0.5, z + 0.5);
                    double distance = Math.abs(blockCenter.sub(a, new Vector3d()).dot(normal)) / normal.length();
                    if (distance <= Math.sqrt(3) / 2) {
                        intersections.add(new BlockPos(x, y, z));
                    }
                }
            }
        }

        return intersections;
    }
}
