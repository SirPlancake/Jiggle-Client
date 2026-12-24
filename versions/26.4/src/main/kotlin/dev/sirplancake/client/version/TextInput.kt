package dev.sirplancake.client.version;

import com.mojang.blaze3d.platform.TextInputManager;
import net.minecraft.client.Minecraft;

object TextInput {
    fun Start(Owner: Any) {
        Manager().startTextInput(Owner);
    }

    fun Stop(Owner: Any) {
        Manager().stopTextInput(Owner);
    }

    fun Place(Left: Int, Top: Int, Right: Int, Bottom: Int) {
        val Scale: Int = Minecraft.getInstance().window.guiScale;
        Manager().setTextInputArea(Left / Scale, Top / Scale, Right / Scale, Bottom / Scale);
    }

    private fun Manager(): TextInputManager {
        return Minecraft.getInstance().textInputManager();
    }
}
