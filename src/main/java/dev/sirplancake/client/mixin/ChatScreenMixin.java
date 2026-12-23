package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.command.ProfileCommand;
import dev.sirplancake.client.hud.chat.ChatChannels;
import dev.sirplancake.client.hud.chat.ChatHUD;
import dev.sirplancake.client.hud.chat.ChatInput;
import dev.sirplancake.client.module.misc.render.CustomChatModule;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Shadow protected EditBox input;
    @Shadow private ChatComponent.DisplayMode displayMode;

    @Inject(method = "init", at = @At("TAIL"))
    private void OnInit(CallbackInfo Info) {
        if (Styled()) ChatInput.Attach(input);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void OnRemoved(CallbackInfo Info) {
        ChatInput.Detach();
    }

    @Inject(method = "insertText", at = @At("HEAD"))
    private void OnInsert(CallbackInfo Info) {
        ChatInput.EndSearch();
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void OnKey(KeyEvent Event, CallbackInfoReturnable<Boolean> Info) {
        if (Styled() && ChatInput.Press(Event.key(), Event.modifiers())) Info.setReturnValue(true);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void OnClick(MouseButtonEvent Event, boolean Twice, CallbackInfoReturnable<Boolean> Info) {
        if (Styled() && ChatHUD.Click(Event)) Info.setReturnValue(true);
    }

    @WrapOperation(method = "mouseClicked", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/CommandSuggestions;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;)Z"))
    private boolean OnSuggestionClick(CommandSuggestions Suggestions, MouseButtonEvent Event, Operation<Boolean> Original) {
        return Original.call(Suggestions, Styled() ? ChatInput.Lifted(Event) : Event);
    }

    @WrapOperation(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fill(IIIII)V"), require = 0)
    private void OnBackground(GuiGraphicsExtractor Graphics, int Left, int Top, int Right, int Bottom, int Color, Operation<Void> Original) {
        if (!Styled()) Original.call(Graphics, Left, Top, Right, Bottom, Color);
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void OnDrawn(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        if (Styled()) ChatHUD.DrawMenu(Graphics);
    }

    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void OnChatInput(String Message, boolean AddToRecent, CallbackInfo Info) {
        if (!ProfileCommand.Handle(Message)) return;
        if (AddToRecent) Minecraft.getInstance().gui.hud.getChat().addRecentChat(Message.trim());
        Info.cancel();
    }

    @WrapOperation(method = "handleChatInput", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;sendChat(Ljava/lang/String;)V"))
    private void OnSend(ClientPacketListener Connection, String Message, Operation<Void> Original) {
        if (!Styled() || !ChatChannels.Deliver(Connection, Message)) Original.call(Connection, Message);
    }

    @Unique
    private boolean Styled() {
        return CustomChatModule.INSTANCE.getEnabled() && displayMode == ChatComponent.DisplayMode.FOREGROUND;
    }
}