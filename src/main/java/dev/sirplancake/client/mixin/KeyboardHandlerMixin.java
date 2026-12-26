package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
import dev.sirplancake.client.screen.ScreenCover;
import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = KeyboardHandler.class, priority = 2000)
public class KeyboardHandlerMixin {
    @WrapOperation(method = "keyPress", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;keyPressed(Lnet/minecraft/client/input/KeyEvent;)Z"))
    private boolean OnKey(Screen Open, KeyEvent Event, Operation<Boolean> Original) {
        if (PartyFinderModule.Handles(Open) && PartyFinderModule.Press(Event)) return true;
        if (AuctionBazaarModule.Handles(Open) && AuctionBazaarModule.Press(Event)) return true;
        return ScreenCover.Covers(Open) ? Open.keyPressed(Event) : Original.call(Open, Event);
    }

    @WrapOperation(method = "charTyped", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;charTyped(Lnet/minecraft/client/input/CharacterEvent;)Z"))
    private boolean OnType(Screen Open, CharacterEvent Event, Operation<Boolean> Original) {
        if (PartyFinderModule.Handles(Open)) return PartyFinderModule.Type(Event.codepointAsString());
        if (AuctionBazaarModule.Handles(Open) && AuctionBazaarModule.Type(Event.codepointAsString())) return true;
        return ScreenCover.Covers(Open) ? Open.charTyped(Event) : Original.call(Open, Event);
    }
}