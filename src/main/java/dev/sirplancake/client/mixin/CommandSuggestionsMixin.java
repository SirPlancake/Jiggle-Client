package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.hud.chat.ChatInput;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(CommandSuggestions.class)
public class CommandSuggestionsMixin {
    @Shadow @Final private EditBox input;
    @Unique private boolean Moved;

    @ModifyExpressionValue(method = {"showSuggestions", "updateUsageInfo", "getScreenX"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;getInnerWidth()I"))
    private int OnRoom(int Width) {
        return ChatInput.Owns(input) ? ChatInput.Room() : Width;
    }

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void OnDraw(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        Moved = ChatInput.Owns(input);
        if (!Moved) return;
        Graphics.pose().pushMatrix();
        Graphics.pose().translate(0.0f, ChatInput.Offset());
    }

    @Inject(method = "extractRenderState", at = @At("RETURN"))
    private void OnDrawn(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        if (Moved) Graphics.pose().popMatrix();
        Moved = false;
    }
}