package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.NameStyle;
import dev.sirplancake.client.version.Widgets;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerSkinWidget;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.PlayerSkinRenderCache;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import java.util.function.Supplier;

class PlayerFigure(val Name: String, val RankColor: String = NameStyle.NO_RANK) {
    private val Owner: ResolvableProfile = ResolvableProfile.createUnresolved(Name);
    private val Skin: Supplier<PlayerSkinRenderCache.RenderInfo> = Minecraft.getInstance().playerSkinRenderCache().createLookup(Owner);
    private val Model: PlayerSkinWidget = PlayerSkinWidget(0, 0, Minecraft.getInstance().entityModels) {
        Skin.get().playerSkin();
    };
    private var Held: Boolean = false;
    val Head: ItemStack = ItemStack(Items.PLAYER_HEAD).also {
        Stack: ItemStack -> Stack.set(DataComponents.PROFILE, Owner);
    };

    fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int, Width: Int, Height: Int) {
        Model.setRectangle(Width, Height, Left, Top);
        Widgets.Draw(Graphics, Model);
    }

    fun Press(PointX: Double, PointY: Double) {
        Held = Model.isMouseOver(PointX, PointY);
    }

    fun Drag(Event: MouseButtonEvent, DeltaX: Double, DeltaY: Double) {
        if (Held) Model.mouseDragged(Event, DeltaX, DeltaY);
    }

    fun Release() {
        Held = false;
    }
}
