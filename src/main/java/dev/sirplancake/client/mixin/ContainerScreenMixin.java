package dev.sirplancake.client.mixin;

import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.misc.automation.AutoExperimentsModule;
import dev.sirplancake.client.module.misc.automation.MuseumCrafterModule;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class ContainerScreenMixin {
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void OnClick(MouseButtonEvent Event, boolean DoubleClick, CallbackInfoReturnable<Boolean> Info) {
        Screen Self = (Screen) (Object) this;
        if (!TerminalSolverModule.Handles(Self)) return;
        TerminalSolverModule.Click(Self, Event.x(), Event.y(), Event.button());
        Info.setReturnValue(true);
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void OnManualClose(CallbackInfo Info) {
        AutoExperimentsModule.OnManualClose();
        MuseumCrafterModule.OnManualClose();
    }

    @Inject(method = {"mouseReleased", "mouseDragged"}, at = @At("HEAD"), cancellable = true)
    private void OnRelease(CallbackInfoReturnable<Boolean> Info) {
        if (TerminalSolverModule.Handles((Screen) (Object) this)) Info.setReturnValue(true);
    }
}
