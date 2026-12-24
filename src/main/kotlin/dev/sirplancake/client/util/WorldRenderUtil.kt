package dev.sirplancake.client.util;

import dev.sirplancake.client.version.WallRenderTypes;
import dev.sirplancake.client.version.WorldContext;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.blockentity.ChestRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

object WorldRenderUtil {
    private const val LINE_WIDTH: Float = 2.0f;
    private const val INFLATE: Double = 0.002;
    private const val PIXEL: Double = 1.0 / 16.0;
    private const val TEXT_SCALE: Float = 0.03f;
    private const val FULL_BRIGHT: Int = 0xF000F0;
    private const val CHEST_HINGE_Y: Double = 9.0 * PIXEL;
    private const val CHEST_HINGE_Z: Double = 1.0 * PIXEL;
    private val CHEST_BOTTOM: AABB = Pixels(1.0, 0.0, 1.0, 15.0, 10.0, 15.0);
    private val CHEST_LID: AABB = Pixels(1.0, 0.0, 0.0, 15.0, 5.0, 14.0);
    private val CHEST_LOCK: AABB = Pixels(7.0, -2.0, 14.0, 9.0, 2.0, 15.0);
    private val EDGES: List<IntArray> = listOf(
        intArrayOf(0, 1), intArrayOf(1, 3), intArrayOf(3, 2), intArrayOf(2, 0),
        intArrayOf(4, 5), intArrayOf(5, 7), intArrayOf(7, 6), intArrayOf(6, 4),
        intArrayOf(0, 4), intArrayOf(1, 5), intArrayOf(2, 6), intArrayOf(3, 7)
    );
    private val FACES: List<IntArray> = listOf(
        intArrayOf(0, 1, 3, 2), intArrayOf(4, 6, 7, 5), intArrayOf(0, 4, 5, 1),
        intArrayOf(2, 3, 7, 6), intArrayOf(0, 2, 6, 4), intArrayOf(1, 5, 7, 3)
    );

    fun Box(Context: WorldContext, Area: AABB, Color: Int, ThroughWalls: Boolean = false) {
        if (ThroughWalls) {
            WallBox(Context, Area, Color);
            return;
        }
        val Camera: Vec3 = Context.levelState().cameraRenderState.pos;
        Box(Context, Context.poseStack(), Area.move(-Camera.x, -Camera.y, -Camera.z), Color);
    }

    fun WallBox(Context: WorldContext, Area: AABB, Color: Int) {
        val Camera: Vec3 = Context.levelState().cameraRenderState.pos;
        Box(Context, Context.poseStack(), Area.move(-Camera.x, -Camera.y, -Camera.z), Color, WallRenderTypes.QUADS, WallRenderTypes.LINES);
    }

    fun BlockBox(Context: WorldContext, Level: ClientLevel, Spot: BlockPos, Color: Int, ThroughWalls: Boolean = true) {
        val Shape: VoxelShape = Level.getBlockState(Spot).getShape(Level, Spot);
        if (Shape.isEmpty) return;
        val Area: AABB = Shape.bounds().move(Spot).inflate(INFLATE);
        Box(Context, Area, Color, ThroughWalls);
    }

    fun EntityBox(Context: WorldContext, Area: AABB, Color: Int, Filled: Boolean, ThroughWalls: Boolean) {
        val Camera: Vec3 = Context.levelState().cameraRenderState.pos;
        val Corners: List<Vec3> = Corners(Area.move(-Camera.x, -Camera.y, -Camera.z));
        if (Filled) Context.submitNodeCollector().submitCustomGeometry(Context.poseStack(), if (ThroughWalls) WallRenderTypes.QUADS else RenderTypes.debugQuads()) {
            Pose: PoseStack.Pose, Buffer: VertexConsumer -> Fill(Pose, Buffer, Corners, Color);
        };
        Context.submitNodeCollector().submitCustomGeometry(Context.poseStack(), if (ThroughWalls) WallRenderTypes.LINES else RenderTypes.lines()) {
            Pose: PoseStack.Pose, Buffer: VertexConsumer -> Outline(Pose, Buffer, Corners, ARGB.opaque(Color));
        };
    }

    fun PointTracer(Context: WorldContext, Target: Vec3, Color: Int, ThroughWalls: Boolean) {
        Tracer(Context, Target, Color, if (ThroughWalls) WallRenderTypes.LINES else RenderTypes.lines());
    }

    fun BlockTracer(Context: WorldContext, Level: ClientLevel, Spot: BlockPos, Color: Int, ThroughWalls: Boolean) {
        if (ThroughWalls) PointTracer(Context, Center(Level, Spot), Color, true) else Tracer(Context, Level, Spot, Color);
    }

    fun Tracer(Context: WorldContext, Level: ClientLevel, Spot: BlockPos, Color: Int) {
        val Point: Vec3 = Center(Level, Spot);
        if (SightUtil.CanSee(Spot, Point)) Tracer(Context, Point, Color);
    }

    fun Tracer(Context: WorldContext, Target: Entity, Color: Int, ThroughWalls: Boolean = false) {
        if (ThroughWalls || SightUtil.CanSee(Target)) PointTracer(Context, Target.boundingBox.center, Color, ThroughWalls);
    }

    private fun Tracer(Context: WorldContext, Target: Vec3, Color: Int, Lines: RenderType = RenderTypes.lines()) {
        val Camera: CameraRenderState = Context.levelState().cameraRenderState;
        val Start: Vec3 = Vec3.directionFromRotation(Camera.xRot, Camera.yRot);
        val End: Vec3 = Target.subtract(Camera.pos);
        Context.submitNodeCollector().submitCustomGeometry(Context.poseStack(), Lines) {
            Pose: PoseStack.Pose, Buffer: VertexConsumer -> Line(Pose, Buffer, Start, End, ARGB.opaque(Color));
        };
    }

    fun Path(Context: WorldContext, Points: List<Vec3>, Color: Int, ThroughWalls: Boolean = false, Width: Float = LINE_WIDTH) {
        if (Points.size < 2) return;
        val Camera: Vec3 = Context.levelState().cameraRenderState.pos;
        val Moved: List<Vec3> = Points.map {
            Point: Vec3 -> Point.subtract(Camera);
        };
        Context.submitNodeCollector().submitCustomGeometry(Context.poseStack(), if (ThroughWalls) WallRenderTypes.LINES else RenderTypes.lines()) {
            Pose: PoseStack.Pose, Buffer: VertexConsumer ->
            for (Index: Int in 0 until Moved.size - 1) Line(Pose, Buffer, Moved[Index], Moved[Index + 1], ARGB.opaque(Color), Width);
        };
    }

    fun Text(Context: WorldContext, Point: Vec3, Text: String, Color: Int, Scale: Float = TEXT_SCALE) {
        val Camera: CameraRenderState = Context.levelState().cameraRenderState;
        val Writer: Font = Minecraft.getInstance().font;
        val Stack: PoseStack = Context.poseStack();
        Stack.pushPose();
        Stack.translate(Point.x - Camera.pos.x, Point.y - Camera.pos.y, Point.z - Camera.pos.z);
        Stack.rotateAround(Camera.orientation, 0.0f, 0.0f, 0.0f);
        Stack.scale(Scale, -Scale, Scale);
        Context.submitNodeCollector().submitText(Stack, -Writer.width(Text) / 2.0f, 0.0f, Component.literal(Text).visualOrderText, true, Font.DisplayMode.SEE_THROUGH, FULL_BRIGHT, ARGB.opaque(Color), 0, 0);
        Stack.popPose();
    }

    fun Center(Level: ClientLevel, Spot: BlockPos): Vec3 {
        val Shape: VoxelShape = Level.getBlockState(Spot).getShape(Level, Spot);
        return if (Shape.isEmpty) Vec3.atCenterOf(Spot) else Shape.bounds().move(Spot).center;
    }

    fun Chest(Context: WorldContext, Level: ClientLevel, Spot: BlockPos, Color: Int, ThroughWalls: Boolean = false) {
        val Quads: RenderType = if (ThroughWalls) WallRenderTypes.QUADS else RenderTypes.debugQuads();
        val Lines: RenderType = if (ThroughWalls) WallRenderTypes.LINES else RenderTypes.lines();
        val Camera: Vec3 = Context.levelState().cameraRenderState.pos;
        val State: BlockState = Level.getBlockState(Spot);
        val Lid: ChestBlockEntity? = Level.getBlockEntity(Spot) as? ChestBlockEntity;
        val Openness: Float = Lid?.getOpenNess(Minecraft.getInstance().deltaTracker.getGameTimeDeltaPartialTick(false)) ?: 0.0f;
        if (Lid == null || Openness <= 0.0f || State.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
            val Shape: VoxelShape = State.getShape(Level, Spot);
            if (!Shape.isEmpty) Box(Context, Context.poseStack(), Shape.bounds().move(Spot).inflate(INFLATE).move(-Camera.x, -Camera.y, -Camera.z), Color, Quads, Lines);
            return;
        }
        val Closed: Float = 1.0f - Openness;
        val Angle: Float = -(1.0f - Closed * Closed * Closed) * Mth.HALF_PI;
        val Stack: PoseStack = Context.poseStack();
        Stack.pushPose();
        Stack.translate(Spot.x - Camera.x, Spot.y - Camera.y, Spot.z - Camera.z);
        Stack.mulPose(ChestRenderer.modelTransformation(State.getValue(ChestBlock.FACING)));
        Box(Context, Stack, CHEST_BOTTOM, Color, Quads, Lines);
        Stack.translate(0.0, CHEST_HINGE_Y, CHEST_HINGE_Z);
        Stack.rotateAround(Quaternionf().rotationX(Angle), 0.0f, 0.0f, 0.0f);
        Box(Context, Stack, CHEST_LID, Color, Quads, Lines);
        Box(Context, Stack, CHEST_LOCK, Color, Quads, Lines);
        Stack.popPose();
    }

    private fun Box(Context: WorldContext, Stack: PoseStack, Area: AABB, Color: Int, Quads: RenderType = RenderTypes.debugQuads(), Lines: RenderType = RenderTypes.lines()) {
        val Corners: List<Vec3> = Corners(Area);
        Context.submitNodeCollector().submitCustomGeometry(Stack, Quads) {
            Pose: PoseStack.Pose, Buffer: VertexConsumer -> Fill(Pose, Buffer, Corners, Color);
        };
        Context.submitNodeCollector().submitCustomGeometry(Stack, Lines) {
            Pose: PoseStack.Pose, Buffer: VertexConsumer -> Outline(Pose, Buffer, Corners, ARGB.opaque(Color));
        };
    }

    private fun Fill(Pose: PoseStack.Pose, Buffer: VertexConsumer, Corners: List<Vec3>, Color: Int) {
        FACES.forEach {
            Face: IntArray -> Face.forEach {
                Index: Int -> Buffer.addVertex(Pose, Corners[Index].x.toFloat(), Corners[Index].y.toFloat(), Corners[Index].z.toFloat()).setColor(Color);
            };
        };
    }

    private fun Outline(Pose: PoseStack.Pose, Buffer: VertexConsumer, Corners: List<Vec3>, Color: Int) {
        EDGES.forEach {
            Edge: IntArray -> Line(Pose, Buffer, Corners[Edge[0]], Corners[Edge[1]], Color);
        };
    }

    private fun Line(Pose: PoseStack.Pose, Buffer: VertexConsumer, Start: Vec3, End: Vec3, Color: Int, Width: Float = LINE_WIDTH) {
        val Normal: Vec3 = End.subtract(Start).normalize();
        listOf(Start, End).forEach {
            Point: Vec3 -> Buffer.addVertex(Pose, Point.x.toFloat(), Point.y.toFloat(), Point.z.toFloat()).setColor(Color).setNormal(Pose, Normal.x.toFloat(), Normal.y.toFloat(), Normal.z.toFloat()).setLineWidth(Width);
        };
    }

    private fun Pixels(MinX: Double, MinY: Double, MinZ: Double, MaxX: Double, MaxY: Double, MaxZ: Double): AABB {
        return AABB(MinX * PIXEL, MinY * PIXEL, MinZ * PIXEL, MaxX * PIXEL, MaxY * PIXEL, MaxZ * PIXEL).inflate(INFLATE);
    }

    private fun Corners(Area: AABB): List<Vec3> {
        return (0 until 8).map {
            Index: Int -> Vec3(if (Index and 4 == 0) Area.minX else Area.maxX, if (Index and 2 == 0) Area.minY else Area.maxY, if (Index and 1 == 0) Area.minZ else Area.maxZ);
        };
    }
}
