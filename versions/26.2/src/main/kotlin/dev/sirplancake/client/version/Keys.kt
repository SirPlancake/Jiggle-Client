package dev.sirplancake.client.version;

import com.mojang.blaze3d.platform.InputConstants;

object Keys {
    fun Of(Code: Int): InputConstants.Key {
        return InputConstants.Type.KEYSYM.getOrCreate(Code);
    }
}