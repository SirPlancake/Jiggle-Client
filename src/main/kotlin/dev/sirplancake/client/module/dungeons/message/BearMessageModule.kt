package dev.sirplancake.client.module.dungeons.message;

import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.dungeons.misc.SpiritBears;
import dev.sirplancake.client.module.dungeons.misc.SpiritESPModule;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.TitleUtil;
import net.minecraft.network.chat.Component;
import net.minecraft.util.ARGB;

object BearMessageModule : MessageModule("bear_message", "Bear Message", "Announces when the Spirit Bear spawns, and when enough mobs have died for the next one.", "F4/M4", true) {
    private const val SPAWN: String = "A Spirit Bear has appeared!";
    private const val SOON: String = "Bear spawning soon!";
    private const val FEWEST_MOBS: Int = 10;
    private const val MOST_MOBS: Int = 50;

    override val Added: String = "1.0.0";
    private val NeededMobs: IntSetting = IntSetting("needed_mobs", 30);
    override val Stored: List<Setting<*>> = listOf(ShowTitle, SendChat, SendTo, NeededMobs);

    override fun Register() {
        SpiritBears.Register();
        super.Register();
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return super.Settings() + linkedMapOf("Timing" to listOf(
            SettingRows.Slider("Mobs Needed", NeededMobs, FEWEST_MOBS, MOST_MOBS)
        ));
    }

    override fun Hear(Text: String) {
        if (Text != SPAWN) return;
        Title(Component.literal("Bear Spawned").withColor(ARGB.transparent(SpiritESPModule.BearShade())), TitleUtil.Line("The ", "Spirit Bear", " has appeared!"));
        Send("Bear has spawned!", true);
    }

    fun MobsNeeded(): Int {
        return NeededMobs.Value.coerceIn(FEWEST_MOBS, MOST_MOBS);
    }

    fun OnSoon() {
        if (Enabled) Send(SOON, true);
    }
}
