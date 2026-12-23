package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.hud.chat.ChatInput;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EditBox.class)
public class EditBoxMixin {
    @Unique private boolean Resized;

    @Inject(method = "extractWidgetRenderState", at = @At("HEAD"))
    private void OnDraw(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        Resized = ChatInput.Owns(this);
        if (Resized) ChatInput.Begin(Graphics, (EditBox) (Object) this);
    }

    @Inject(method = "extractWidgetRenderState", at = @At("RETURN"))
    private void OnDrawn(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        if (Resized) Graphics.pose().popMatrix();
        Resized = false;
    }

    @ModifyVariable(method = "findClickedPositionInText", at = @At("HEAD"), argsOnly = true)
    private MouseButtonEvent OnFind(MouseButtonEvent Event) {
        return ChatInput.Owns(this) ? ChatInput.Unscaled(Event, (EditBox) (Object) this) : Event;
    }

    @ModifyReturnValue(method = "getScreenX", at = @At("RETURN"))
    private int OnScreenX(int Position) {
        return ChatInput.Owns(this) ? ChatInput.Scaled(Position, (EditBox) (Object) this) : Position;
    }
}