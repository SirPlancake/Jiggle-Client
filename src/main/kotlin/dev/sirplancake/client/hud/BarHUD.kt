package dev.sirplancake.client.hud;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.module.misc.render.CustomHotbarModule;
import dev.sirplancake.client.util.RenderUtil;
import dev.sirplancake.client.util.ThemeUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import kotlin.math.roundToInt;

abstract class BarHUD(ID: String, Label: String, private val Rise: Int, private val Option: BooleanSetting, private val Sample: BarReading, private val Wide: Boolean = false, private val OnRight: Boolean = false) : HotbarPart(ID, Label) {
    companion object {
        private const val HEIGHT: Int = 9;
        private const val STACK: Int = 35;
        private const val EDGE: Int = 1;
        private const val RADIUS: Int = 3;
    }

    private var OwnSize: Int = 100;
    override var Size: Int
        get() = if (Attached()) HotbarHUD.Size else OwnSize;
        set(Value) {
            OwnSize = Value;
        }

    protected abstract fun Read(Self: LocalPlayer): BarReading;

    protected open fun Applies(Mode: MultiPlayerGameMode, Self: LocalPlayer): Boolean {
        return Mode.canHurtPlayer();
    }

    override fun Editable(): Boolean {
        return CustomHotbarModule.Enabled && Option.Value;
    }

    override fun Visible(): Boolean {
        val Self: LocalPlayer = Minecraft.getInstance().player ?: return false;
        val Mode: MultiPlayerGameMode = Minecraft.getInstance().gameMode ?: return false;
        return Editable() && !InMenu() && Applies(Mode, Self);
    }

    override fun Bounds(): IntArray {
        return intArrayOf(Scaled(Length()), Scaled(HEIGHT));
    }

    override fun HomeLeft(): Int {
        return HotbarHUD.Left() + if (OnRight) HotbarHUD.Bounds()[0] - Scaled(Length(), HotbarHUD.Size) else 0;
    }

    override fun HomeTop(): Int {
        val Top: Int = HotbarHUD.Top();
        val Space: Int = Scaled(Rise, HotbarHUD.Size);
        return if (Top < Scaled(STACK, HotbarHUD.Size)) Top + HotbarHUD.Bounds()[1] + Space else Top - Space - Scaled(HEIGHT, HotbarHUD.Size);
    }

    override fun Group(): HUDElement {
        return if (Attached()) HotbarHUD else this;
    }

    override fun Move(Left: Int, Top: Int) {
        if (Attached()) OwnSize = HotbarHUD.Size;
        super.Move(Left, Top);
    }

    override fun Drag(Left: Int, Top: Int) {
        if (EditGrid.IsNear(HomeLeft(), Left) && EditGrid.IsNear(HomeTop(), Top)) Attach() else super.Drag(Left, Top);
    }

    override fun Draw(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        Paint(Graphics, Minecraft.getInstance().player?.let(::Read) ?: Sample, Left, Top);
    }

    override fun Preview(Graphics: GuiGraphicsExtractor, Left: Int, Top: Int) {
        Paint(Graphics, Sample, Left, Top);
    }

    private fun Paint(Graphics: GuiGraphicsExtractor, Shown: BarReading, Left: Int, Top: Int) {
        val Bounds: IntArray = Bounds();
        val Edge: Int = Scaled(EDGE);
        val Filled: Int = ((Bounds[0] - Edge * 2) * Shown.Share.coerceIn(0.0f, 1.0f)).roundToInt();
        DrawBox(Graphics, Left, Top, Left + Bounds[0], RADIUS);
        if (Filled > 0) RenderUtil.RoundedFill(Graphics, Left + Edge, Top + Edge, Left + Edge + Filled, Top + Bounds[1] - Edge, Scaled(RADIUS - EDGE), Shown.Color);
        RenderUtil.CenteredText(Graphics, Minecraft.getInstance().font, Shown.Text, Left + Bounds[0] / 2.0f, Top + Bounds[1] / 2.0f, ThemeUtil.FOREGROUND, TextScale());
    }

    private fun Length(): Int {
        return if (Wide) HotbarHUD.Length() else (HotbarHUD.Length() - GAP) / 2;
    }
}
