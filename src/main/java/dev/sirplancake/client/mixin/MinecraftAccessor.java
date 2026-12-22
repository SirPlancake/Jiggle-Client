package dev.sirplancake.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
    @Invoker("startUseItem")
    void StartUseItem();

    @Invoker("startAttack")
    boolean StartAttack();

    @Accessor("rightClickDelay")
    void SetRightClickDelay(int Ticks);

    @Accessor("missTime")
    void SetMissTime(int Ticks);
}
