package dev.sirplancake.client.module.misc.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.hud.PanelLine;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.profile.Rarity;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.profile.ProfileIcons;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.ThemeUtil;
import dev.sirplancake.client.util.TitleUtil;
import dev.sirplancake.client.util.hypixel.ActivePet;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

object PetPanelModule : Module {
    private const val CHECK_TICKS: Int = 10;
    private const val TAB_DELAY: Int = 100;
    private const val DESPAWNED: String = "You despawned your ";
    private val SAMPLE: ActivePet = ActivePet("Ender Dragon", "87", Rarity.LEGENDARY.Color, 0.64f, "573.9k / 896.7k", "Textbook", Rarity.LEGENDARY.Color);

    override val ID: String = "pet_panel";
    override val Name: String = "Pet Panel";
    override val Description: String = "Shows the pet you're using on screen. Needs the Pet widget in the tab list for the XP and held item, which you turn on with /widgets.";
    override val Category: Int = Module.MISCELLANEOUS;
    override val Tab: String = "Rendering";
    override val Added: String = "1.2.1";
    override var Enabled: Boolean = false;
    private val ShowBar: BooleanSetting = BooleanSetting("bar", true);
    private val ShowExperience: BooleanSetting = BooleanSetting("experience", true);
    private val ShowHeld: BooleanSetting = BooleanSetting("held_item", true);
    private val HideInDungeons: BooleanSetting = BooleanSetting("hide_in_dungeons", false);
    private val ShowTitle: BooleanSetting = BooleanSetting("title", false);
    override val Stored: List<Setting<*>> = listOf(ShowBar, ShowExperience, ShowHeld, HideInDungeons, ShowTitle);

    private var Active: ActivePet? = null;
    private var Ticks: Int = 0;
    private var TrustTabAt: Int = 0;

    override fun Register() {
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message);
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            _: Minecraft -> Tick();
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Pet" to listOf(
            SettingRows.Toggle("Progress Bar", ShowBar),
            SettingRows.Toggle("XP To Next Level", ShowExperience),
            SettingRows.Toggle("Held Item", ShowHeld),
            SettingRows.Toggle("Hide In Dungeons", HideInDungeons),
            SettingRows.Toggle("Title When Swapped", ShowTitle)
        ));
    }

    fun IsShown(): Boolean {
        return Enabled && Active != null && HypixelUtil.IsSkyBlock() && !(HideInDungeons.Value && HypixelUtil.IsDungeon());
    }

    fun Lines(): List<PanelLine> {
        return Describe(Active ?: SAMPLE);
    }

    fun Sample(): List<PanelLine> {
        return Describe(SAMPLE);
    }

    private fun Tick() {
        Ticks++;
        if (!Enabled || Ticks % CHECK_TICKS != 0 || !HypixelUtil.IsSkyBlock()) return;
        ReadTab(HypixelUtil.GetStyledTabList());
    }

    fun ReadTab(Tab: List<Component>) {
        if (!ActivePet.IsListed(Tab)) return;
        val Listed: ActivePet? = ActivePet.FromTab(Tab);
        if (Listed?.Name == Active?.Name || Ticks >= TrustTabAt) Use(Listed);
    }

    fun Hear(Message: Component) {
        val Swapped: ActivePet? = ActivePet.FromChat(Message);
        if (Swapped == null && !HypixelUtil.Clean(Message.string).startsWith(DESPAWNED)) return;
        TrustTabAt = Ticks + TAB_DELAY;
        if (Swapped == null || Swapped.Name != Active?.Name) Use(Swapped);
    }

    private fun Use(Next: ActivePet?) {
        val Last: ActivePet? = Active;
        Active = Next;
        if (Next == null || Last == null || Next.Name == Last.Name || !Enabled || !ShowTitle.Value) return;
        TitleUtil.Show(Component.literal("Pet Swapped").withStyle(ChatFormatting.GOLD), TitleUtil.Line("Now using ", Next.Name));
    }

    private fun Describe(Pet: ActivePet): List<PanelLine> {
        val Look: PanelLine = PanelLine(Pet.Name, "Lvl " + Pet.Level, Pet.Color, Bar = if (ShowBar.Value) Pet.Progress else null, BarColor = Pet.Color, Icon = if (Minecraft.getInstance().level == null) null else ProfileIcons.Pet(Pet.Type));
        return listOf(Look) + Details(Pet);
    }

    private fun Details(Pet: ActivePet): List<PanelLine> {
        val Lines: MutableList<PanelLine> = mutableListOf();
        if (ShowExperience.Value && Pet.Progress != null) Lines.add(if (Pet.Maxed && Pet.Experience != null) PanelLine("Extra XP", Pet.Experience, ThemeUtil.MUTED_FOREGROUND, Ruled = true) else PanelLine("Next Level", Pet.Experience ?: "Maxed", ThemeUtil.MUTED_FOREGROUND, if (Pet.Maxed) ThemeUtil.LATEST else ThemeUtil.FOREGROUND, Ruled = true));
        if (ShowHeld.Value && Pet.Held != null) Lines.add(PanelLine("Held Item", Pet.Held, ThemeUtil.MUTED_FOREGROUND, Pet.HeldColor, Ruled = Lines.isEmpty()));
        return Lines;
    }
}
