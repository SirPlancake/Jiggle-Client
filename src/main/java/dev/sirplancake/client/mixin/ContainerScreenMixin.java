package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.sirplancake.client.module.dungeons.misc.ChestProfitModule;
import dev.sirplancake.client.module.dungeons.misc.LeapMenuModule;
import dev.sirplancake.client.module.dungeons.solver.TerminalSolverModule;
import dev.sirplancake.client.module.misc.automation.AutoExperimentsModule;
import dev.sirplancake.client.module.misc.automation.MuseumCrafterModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public class ContainerScreenMixin {
    @Inject(method = "extractContents", at = @At("TAIL"))
    private void OnContents(CallbackInfo Info, @Local(argsOnly = true) GuiGraphicsExtractor Graphics) {
        ChestProfitModule.Draw((AbstractContainerScreen<?>) (Object) this, Graphics);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void OnClick(MouseButtonEvent Event, boolean DoubleClick, CallbackInfoReturnable<Boolean> Info) {
        Screen Self = (Screen) (Object) this;
        if (LeapMenuModule.Handles(Self)) {
            LeapMenuModule.Click(Self, Event.x(), Event.y());
            Info.setReturnValue(true);
            return;
        }
        if (!TerminalSolverModule.Handles(Self)) return;
        TerminalSolverModule.Click(Self, Event.x(), Event.y(), Event.button());
        Info.setReturnValue(true);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void OnKey(KeyEvent Event, CallbackInfoReturnable<Boolean> Info) {
        Screen Self = (Screen) (Object) this;
        if (LeapMenuModule.Handles(Self) && LeapMenuModule.Press(Self, Event.key())) Info.setReturnValue(true);
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void OnManualClose(CallbackInfo Info) {
        AutoExperimentsModule.OnManualClose();
        MuseumCrafterModule.OnManualClose();
    }

    @Inject(method = {"mouseReleased", "mouseDragged"}, at = @At("HEAD"), cancellable = true)
    private void OnRelease(CallbackInfoReturnable<Boolean> Info) {
        Screen Self = (Screen) (Object) this;
        if (LeapMenuModule.Handles(Self) || TerminalSolverModule.Handles(Self)) Info.setReturnValue(true);
    }
}
