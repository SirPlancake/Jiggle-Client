package dev.sirplancake.client.mixin;

import net.minecraft.client.gui.Hud;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Hud.class)
public interface HudAccessor {
    @Accessor("title")
    Component Title();

    @Accessor("title")
    void SetTitle(Component Text);

    @Accessor("subtitle")
    Component Subtitle();

    @Accessor("subtitle")
    void SetSubtitle(Component Text);

    @Accessor("overlayMessageString")
    Component ActionBar();
}