package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.SkyBlockProfile;
import dev.sirplancake.client.util.ThemeUtil;

object ComingSoonPage {
    private const val SHOWN: String = "Coming Soon";

    fun Draw(Painter: ProfilePainter, @Suppress("UNUSED_PARAMETER") Profile: SkyBlockProfile): Int {
        Painter.Text(SHOWN, (Painter.Width - Painter.TextWidth(SHOWN)) / 2, Painter.Height / 2, ThemeUtil.MUTED_FOREGROUND);
        return Painter.Height;
    }
}
