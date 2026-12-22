package dev.sirplancake.client.screen;

import dev.sirplancake.client.util.AnimationUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;

class ScreenMotion {
    companion object {
        private const val OPEN_SECONDS: Float = 0.28f;
        private const val CLOSE_SECONDS: Float = 0.1f;
        private const val OPEN_SCALE: Float = 0.9f;
        private const val CLOSE_SCALE: Float = 0.96f;
    }

    private val OpenedAt: Long = System.nanoTime();
    private var ClosedAt: Long? = null;
    private var CloseFrom: Float = 1.0f;
    private var Zoom: Float = OPEN_SCALE;
    var Opacity: Float = 0.0f
        private set;

    fun Close() {
        if (ClosedAt != null) return;
        CloseFrom = Opacity;
        ClosedAt = System.nanoTime();
    }

    fun Closed(): Boolean {
        val Since: Long = ClosedAt ?: return false;
        return AnimationUtil.SecondsSince(Since) >= CLOSE_SECONDS;
    }

    fun Update() {
        val Since: Long? = ClosedAt;
        if (Since == null) {
            val Progress: Float = AnimationUtil.SecondsSince(OpenedAt) / OPEN_SECONDS;
            Opacity = AnimationUtil.EaseOutCubic(Progress);
            Zoom = OPEN_SCALE + (1.0f - OPEN_SCALE) * AnimationUtil.EaseOutBack(Progress);
            return;
        }
        val Progress: Float = (AnimationUtil.SecondsSince(Since) / CLOSE_SECONDS).coerceIn(0.0f, 1.0f);
        Opacity = CloseFrom * (1.0f - Progress);
        Zoom = 1.0f - (1.0f - CLOSE_SCALE) * Progress;
    }

    fun Begin(Graphics: GuiGraphicsExtractor, Width: Int, Height: Int) {
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(Width / 2.0f, Height / 2.0f);
        Graphics.pose().scale(Zoom, Zoom);
        Graphics.pose().translate(-Width / 2.0f, -Height / 2.0f);
    }

    fun End(Graphics: GuiGraphicsExtractor) {
        Graphics.pose().popMatrix();
    }
}
