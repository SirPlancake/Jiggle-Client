package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.hud.ChatHUD;
import dev.sirplancake.client.hud.ChatStack;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import java.util.List;
import net.minecraft.client.gui.ActiveTextCollector;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatComponent.class)
public abstract class ChatComponentMixin {
    @Shadow @Final private List<GuiMessage> allMessages;
    @Shadow @Final private List<GuiMessage.Line> trimmedMessages;
    @Shadow private int chatScrollbarPos;
    @Shadow private boolean newMessageSinceScroll;

    @Shadow public abstract boolean isChatFocused();

    @Inject(method = {
        "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;IIILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V",
        "extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;Lnet/minecraft/client/gui/Font;ILnet/minecraft/client/gui/components/ChatComponent$DisplayMode;Z)V"
    }, at = @At("HEAD"), cancellable = true)
    private void OnDraw(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics, @Local(argsOnly = true) ChatComponent.DisplayMode Mode, @Local(argsOnly = true) boolean Insertions) {
        if (!ChatHUD.Sync() || Restricted(Mode)) return;
        ChatHUD.DrawChat(Graphics, trimmedMessages, chatScrollbarPos, newMessageSinceScroll, Mode.foreground, Insertions);
        Info.cancel();
    }

    @Inject(method = "captureClickableText", at = @At("HEAD"), cancellable = true)
    private void OnCapture(ActiveTextCollector Collector, int Height, int Ticks, ChatComponent.DisplayMode Mode, CallbackInfo Info) {
        if (!CustomChatModule.INSTANCE.getEnabled() || Restricted(Mode)) return;
        ChatHUD.Capture(Collector, trimmedMessages);
        Info.cancel();
    }

    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component OnAdd(Component Content) {
        return ChatStack.Merge(Content, allMessages, trimmedMessages, chatScrollbarPos);
    }

    @Inject(method = "getWidth()I", at = @At("HEAD"), cancellable = true)
    private void OnWidth(CallbackInfoReturnable<Integer> Info) {
        if (CustomChatModule.INSTANCE.getEnabled()) Info.setReturnValue(ChatHUD.WrapWidth());
    }

    @Inject(method = "getScale", at = @At("HEAD"), cancellable = true)
    private void OnScale(CallbackInfoReturnable<Double> Info) {
        if (CustomChatModule.INSTANCE.getEnabled()) Info.setReturnValue(1.0);
    }

    @Inject(method = "getLinesPerPage", at = @At("HEAD"), cancellable = true)
    private void OnLinesPerPage(CallbackInfoReturnable<Integer> Info) {
        if (CustomChatModule.INSTANCE.getEnabled()) Info.setReturnValue(ChatHUD.PageLines(isChatFocused()));
    }

    @Unique
    private static boolean Restricted(ChatComponent.DisplayMode Mode) {
        return Mode != ChatComponent.DisplayMode.BACKGROUND && Mode != ChatComponent.DisplayMode.FOREGROUND;
    }
}