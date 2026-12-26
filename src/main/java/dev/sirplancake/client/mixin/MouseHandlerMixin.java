package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.sirplancake.client.hud.chat.ChatPeek;
import dev.sirplancake.client.module.dungeons.misc.PartyFinderModule;
import dev.sirplancake.client.module.misc.other.AuctionBazaarModule;
import dev.sirplancake.client.module.misc.render.TooltipScrollingModule;
import dev.sirplancake.client.screen.ScreenCover;
import net.minecraft.client.MouseHandler;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = MouseHandler.class, priority = 2000)
public class MouseHandlerMixin {
    @Shadow
    private boolean mouseGrabbed;
    @Shadow
    private double xpos;
    @Shadow
    private double ypos;
    @Unique
    private double KeptLeft;
    @Unique
    private double KeptTop;

    @WrapMethod(method = "grabMouse")
    private void OnGrab(Operation<Void> Original) {
        if (!mouseGrabbed) {
            KeptLeft = xpos;
            KeptTop = ypos;
        }
        Original.call();
    }

    @WrapMethod(method = "releaseMouse")
    private void OnFree(Operation<Void> Original) {
        boolean Grabbed = mouseGrabbed;
        Original.call();
        if (!Grabbed || !ScreenCover.KeepsMouse()) return;
        mouseGrabbed = true;
        Original.call();
    }

    @ModifyExpressionValue(method = "releaseMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getScreenWidth()I"))
    private int OnFreeLeft(int Width) {
        return ScreenCover.KeepsMouse() ? (int) Math.round(KeptLeft * 2.0) : Width;
    }

    @ModifyExpressionValue(method = "releaseMouse", at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getScreenHeight()I"))
    private int OnFreeTop(int Height) {
        return ScreenCover.KeepsMouse() ? (int) Math.round(KeptTop * 2.0) : Height;
    }

    @WrapMethod(method = "onScroll")
    private void OnWheel(long Window, double Across, double Up, Operation<Void> Original) {
        if (!TooltipScrollingModule.Scroll(Up == 0.0 ? -Across : Up) && !ChatPeek.Scroll(Up)) Original.call(Window, Across, Up);
    }

    @WrapOperation(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseClicked(Lnet/minecraft/client/input/MouseButtonEvent;Z)Z"))
    private boolean OnClick(Screen Open, MouseButtonEvent Event, boolean DoubleClick, Operation<Boolean> Original) {
        return ScreenCover.Covers(Open) ? Open.mouseClicked(Event, DoubleClick) : Original.call(Open, Event, DoubleClick);
    }

    @WrapOperation(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseReleased(Lnet/minecraft/client/input/MouseButtonEvent;)Z"))
    private boolean OnRelease(Screen Open, MouseButtonEvent Event, Operation<Boolean> Original) {
        return ScreenCover.Covers(Open) ? Open.mouseReleased(Event) : Original.call(Open, Event);
    }

    @WrapOperation(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseDragged(Lnet/minecraft/client/input/MouseButtonEvent;DD)Z"))
    private boolean OnDrag(Screen Open, MouseButtonEvent Event, double MovedX, double MovedY, Operation<Boolean> Original) {
        return ScreenCover.Covers(Open) ? Open.mouseDragged(Event, MovedX, MovedY) : Original.call(Open, Event, MovedX, MovedY);
    }

    @WrapOperation(method = "onScroll", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;mouseScrolled(DDDD)Z"))
    private boolean OnScroll(Screen Open, double MouseX, double MouseY, double ScrollX, double ScrollY, Operation<Boolean> Original) {
        if (PartyFinderModule.Handles(Open)) return PartyFinderModule.Scroll(ScrollY);
        if (AuctionBazaarModule.Handles(Open)) return AuctionBazaarModule.Scroll(ScrollY);
        return ScreenCover.Covers(Open) ? Open.mouseScrolled(MouseX, MouseY, ScrollX, ScrollY) : Original.call(Open, MouseX, MouseY, ScrollX, ScrollY);
    }
}