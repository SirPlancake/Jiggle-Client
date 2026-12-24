package dev.sirplancake.client.screen.profile;

import dev.sirplancake.client.profile.SkyBlockProfile;

object ComingSoonPage {
    private const val SHOWN: String = "Coming Soon";

    fun Draw(Painter: ProfilePainter, @Suppress("UNUSED_PARAMETER") Profile: SkyBlockProfile): Int {
        return Painter.Message(SHOWN);
    }
}
