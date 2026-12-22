package dev.sirplancake.client.mixin;

import dev.sirplancake.client.command.ProfileCommand;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ChatScreen.class)
public class ChatScreenMixin {
    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void OnChatInput(String Message, boolean AddToRecent, CallbackInfo Info) {
        if (!ProfileCommand.Handle(Message)) return;
        if (AddToRecent) Minecraft.getInstance().gui.hud.getChat().addRecentChat(Message.trim());
        Info.cancel();
    }
}
