package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.NameStyle;
import dev.sirplancake.client.screen.Box;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import java.util.function.Supplier;

class PlayerFigure(val Name: String, val RankColor: String = NameStyle.NO_RANK) {
    companion object {
        private const val SIZE: Float = 0.47f;
        private const val MIDDLE: Float = 0.965f;
        private const val HALF_TURN: Float = 180.0f;
        private const val DRAG_SPEED: Float = 2.5f;
        private const val MAX_TILT: Float = 50.0f;
        private const val UNUSED_ID: Int = -1;
        private val SLOTS: List<EquipmentSlot> = listOf(EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET);
    }

    private class Doll(World: ClientLevel, Name: String, private val Look: Supplier<PlayerSkinRenderCache.RenderInfo>) : RemotePlayer(World, UUIDUtil.createOfflineProfile(Name)) {
        init {
            id = UNUSED_ID;
        }

        override fun getSkin(): PlayerSkin {
            return Look.get().playerSkin();
        }

        override fun isModelPartShown(Part: PlayerModelPart): Boolean {
            return true;
        }
    }

    private val Owner: ResolvableProfile = ResolvableProfile.createUnresolved(Name);
    private val Skin: Supplier<PlayerSkinRenderCache.RenderInfo> = Minecraft.getInstance().playerSkinRenderCache().createLookup(Owner);
    private val Model: Doll? = Minecraft.getInstance().level?.let {
        World: ClientLevel -> Doll(World, Name, Skin);
    };
    private var Area: Box = Box(0, 0, 0, 0);
    private var Turn: Float = 30.0f;
    private var Tilt: Float = -5.0f;
    private var Held: Boolean = false;
    val Head: ItemStack = ItemStack(Items.PLAYER_HEAD).also {
        Stack: ItemStack -> Stack.set(DataComponents.PROFILE, Owner);
    };

    fun Draw(Graphics: GuiGraphicsExtractor, Place: Box, Worn: List<ItemStack>) {
        Area = Place;
        val Shown: Doll = Model ?: return;
        SLOTS.forEachIndexed {
            Index: Int, Slot: EquipmentSlot -> Shown.setItemSlot(Slot, Worn.getOrNull(Index) ?: ItemStack.EMPTY);
        };
        val State: EntityRenderState = Minecraft.getInstance().entityRenderDispatcher.extractEntity(Shown, 1.0f);
        State.nameTag = null;
        State.scoreText = null;
        State.outlineColor = EntityRenderState.NO_OUTLINE;
        State.shadowPieces.clear();
        if (State is LivingEntityRenderState) State.bodyRot = HALF_TURN - Turn;
        val Rotation: Quaternionf = Quaternionf().rotateZ(Math.PI.toFloat()).rotateX(Math.toRadians(Tilt.toDouble()).toFloat());
        Graphics.entity(State, Place.Height * SIZE, Rotation.transform(Vector3f(0.0f, -MIDDLE, 0.0f)), Rotation, null, Place.Left, Place.Top, Place.Right, Place.Bottom);
    }

    fun Press(PointX: Double, PointY: Double) {
        Held = Area.Contains(PointX, PointY);
    }

    fun Drag(DeltaX: Double, DeltaY: Double) {
        if (!Held) return;
        Turn += DeltaX.toFloat() * DRAG_SPEED;
        Tilt = (Tilt - DeltaY.toFloat() * DRAG_SPEED).coerceIn(-MAX_TILT, MAX_TILT);
    }

    fun Release() {
        Held = false;
    }
}
