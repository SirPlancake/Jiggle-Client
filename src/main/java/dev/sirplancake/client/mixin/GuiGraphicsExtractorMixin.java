package dev.sirplancake.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.sirplancake.client.module.misc.render.TooltipScrollingModule;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.joml.Matrix3x2fStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

@Mixin(GuiGraphicsExtractor.class)
public class GuiGraphicsExtractorMixin {
    @ModifyVariable(method = "tooltip", at = @At("HEAD"), argsOnly = true)
    private List<ClientTooltipComponent> FoldTooltip(List<ClientTooltipComponent> Lines) {
        return TooltipScrollingModule.Fold(Lines);
    }

    @ModifyExpressionValue(method = "tooltip", at = @At(value = "INVOKE", target = "Lorg/joml/Matrix3x2fStack;pushMatrix()Lorg/joml/Matrix3x2fStack;"))
    private Matrix3x2fStack MoveTooltip(Matrix3x2fStack Pose) {
        TooltipScrollingModule.Move(Pose);
        return Pose;
    }
}