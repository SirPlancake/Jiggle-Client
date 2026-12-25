package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.sirplancake.client.hud.chat.ChatInput;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(CommandSuggestions.SuggestionsList.class)
public class SuggestionsListMixin {
    @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), argsOnly = true, ordinal = 0, require = 0)
    private int OnHoverX(int MouseX) {
        return (int) ChatInput.ListX(MouseX);
    }

    @ModifyVariable(method = "extractRenderState", at = @At("HEAD"), argsOnly = true, ordinal = 1, require = 0)
    private int OnHoverY(int MouseY) {
        return (int) ChatInput.ListY(MouseY);
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;mouseX()I"), require = 0)
    private int OnMouseX(int MouseX) {
        return (int) ChatInput.ListX(MouseX);
    }

    @ModifyExpressionValue(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;mouseY()I"), require = 0)
    private int OnMouseY(int MouseY) {
        return (int) ChatInput.ListY(MouseY);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;II)V"))
    private void OnTooltip(GuiGraphicsExtractor Graphics, Font Letters, Component Text, int MouseX, int MouseY, Operation<Void> Original) {
        Minecraft Game = Minecraft.getInstance();
        Original.call(Graphics, Letters, Text, (int) Game.mouseHandler.getScaledXPos(Game.getWindow()), (int) Game.mouseHandler.getScaledYPos(Game.getWindow()));
    }

    @ModifyExpressionValue(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D"))
    private double OnWheelX(double MouseX) {
        return ChatInput.ListX(MouseX);
    }

    @ModifyExpressionValue(method = "mouseScrolled", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D"))
    private double OnWheelY(double MouseY) {
        return ChatInput.ListY(MouseY);
    }
}