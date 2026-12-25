package dev.sirplancake.client.module.misc.automation;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.mixin.MinecraftAccessor;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.dungeons.misc.SpiritBowPull;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Filling;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.widget.SelectWidget;
import dev.sirplancake.client.screen.widget.SliderWidget;
import dev.sirplancake.client.util.HypixelUtil;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import java.util.concurrent.ThreadLocalRandom;

object AutoClickerModule : Module {
    private const val USE: String = "Use";
    private const val ATTACK: String = "Attack";
    private const val BOTH: String = "Both";
    private val BUTTONS: List<String> = listOf(USE, ATTACK, BOTH);
    private const val SLOWEST_CPS: Int = 1;
    private const val FASTEST_CPS: Int = 20;
    private const val MOST_RANDOMNESS: Int = 50;
    private const val MILLIS_PER_SECOND: Double = 1000.0;
    private const val PERCENT: Double = 100.0;
    private const val MAX_CATCH_UP_MILLIS: Long = 250L;
    private const val HOLD_VANILLA_REPEAT: Int = 20;
    private const val IDLE: Double = -1.0;

    override val ID: String = "auto_clicker";
    override val Name: String = "Auto Clicker";
    override val Description: String = "Clicks for you while you hold use or attack, at a set speed.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Automation";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    override val Dangerous: Boolean = true;
    private val Button: StringSetting = StringSetting("button", ATTACK);
    private val Cps: IntSetting = IntSetting("cps", 8);
    private val Randomness: IntSetting = IntSetting("randomness", 20);
    override val Stored: List<Setting<*>> = listOf(Button, Cps, Randomness);

    private var NextUse: Double = IDLE;
    private var NextAttack: Double = IDLE;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        val Chosen: String = if (Button.Value in BUTTONS) Button.Value else ATTACK;
        return linkedMapOf("Clicking" to listOf(
            Fixed("Button", SelectWidget(BUTTONS, setOf(Chosen)) {
                Picked: Set<String> -> Picked.firstOrNull()?.let {
                    Value: String -> Button.Value = Value;
                };
            }, SelectWidget.WIDTH, SelectWidget.HEIGHT),
            Slider("CPS", Cps, SLOWEST_CPS, FASTEST_CPS),
            Slider("Randomness (%)", Randomness, 0, MOST_RANDOMNESS)
        ));
    }

    private fun Slider(Label: String, Option: IntSetting, Minimum: Int, Maximum: Int): SettingRow {
        return Filling(Label, SliderWidget(Minimum, Maximum, Option.Value.coerceIn(Minimum, Maximum)) {
            Value: Int -> Option.Value = Value;
        }, SliderWidget.HEIGHT);
    }

    private fun Tick(Game: Minecraft) {
        val Self: LocalPlayer? = Game.player;
        val Ready: Boolean = Enabled && Self != null && Game.gui.screen() == null && HypixelUtil.IsHypixel() && !LeftAlone(Self.mainHandItem);
        if (Ready && Self != null && Button.Value != ATTACK) Use(Game, Self) else NextUse = IDLE;
        if (Ready && Self != null && Button.Value != USE) Attack(Game, Self) else NextAttack = IDLE;
    }

    private fun Use(Game: Minecraft, Self: LocalPlayer) {
        if (!Game.options.keyUse.isDown || Consuming(Self) || SpiritBowPull.Pulling) {
            NextUse = IDLE;
            return;
        }
        val Accessor: MinecraftAccessor = Game as MinecraftAccessor;
        Accessor.SetRightClickDelay(HOLD_VANILLA_REPEAT);
        NextUse = ClicksDue(NextUse) {
            if (Self.isUsingItem) Game.gameMode?.releaseUsingItem(Self);
            Accessor.StartUseItem();
        };
    }

    private fun Attack(Game: Minecraft, Self: LocalPlayer) {
        if (!Game.options.keyAttack.isDown || Self.isUsingItem) {
            NextAttack = IDLE;
            return;
        }
        val Accessor: MinecraftAccessor = Game as MinecraftAccessor;
        NextAttack = ClicksDue(NextAttack) {
            Accessor.SetMissTime(0);
            Accessor.StartAttack();
        };
    }

    private fun Consuming(Self: LocalPlayer): Boolean {
        if (!Self.isUsingItem) return false;
        val Animation: ItemUseAnimation = Self.useItem.useAnimation;
        return Animation == ItemUseAnimation.EAT || Animation == ItemUseAnimation.DRINK;
    }

    private fun LeftAlone(Item: ItemStack): Boolean {
        val Animation: ItemUseAnimation = Item.useAnimation;
        return Item.`is`(ItemTags.PICKAXES) || Item.`is`(ItemTags.AXES) || Item.`is`(ItemTags.SHOVELS) || Item.`is`(ItemTags.HOES) || Animation == ItemUseAnimation.EAT || Animation == ItemUseAnimation.DRINK;
    }

    private fun ClicksDue(Planned: Double, Click: () -> Unit): Double {
        val Now: Long = System.currentTimeMillis();
        if (Planned == IDLE) return Now + Gap();
        var Next: Double = if (Now - Planned > MAX_CATCH_UP_MILLIS) Now.toDouble() else Planned;
        while (Now >= Next) {
            Click();
            Next += Gap();
        }
        return Next;
    }

    private fun Gap(): Double {
        val Base: Double = MILLIS_PER_SECOND / Cps.Value.coerceIn(SLOWEST_CPS, FASTEST_CPS);
        val Spread: Double = Randomness.Value.coerceIn(0, MOST_RANDOMNESS) / PERCENT;
        return Base * (1 + Spread * (ThreadLocalRandom.current().nextDouble() * 2 - 1));
    }
}
