package dev.sirplancake.client.module.mining.render;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.module.dungeons.esp.ESPMarks;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.ChatEvents;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.SkyBlock;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import kotlin.math.roundToInt;

object CorpseESPModule : Module {
    private const val ISLAND: String = "Mineshaft";
    private const val NAME_HEIGHT: Double = 0.6;
    private const val ID_KEY: String = "id";
    private val LOOTED: Regex = Regex("^(\\w+) CORPSE LOOT!");
    private val CODES: Regex = Regex("§.");

    private class Kind(val Name: String, val Helmet: String, val Color: IntSetting);

    private class Corpse(val Body: ArmorStand, val Type: Kind);

    override val ID: String = "corpse_esp";
    override val Name: String = "Corpse ESP";
    override val Description: String = "Highlights the frozen corpses you haven't looted yet in Glacite Mineshafts.";
    override val Category: Int = Module.MINING;
    override val Tab: String = "Rendering";
    override val Added: String = "1.2.0";
    override var Enabled: Boolean = false;
    private val Marks: ESPMarks = ESPMarks();
    private val Names: BooleanSetting = BooleanSetting("names", true);
    private val Tracers: BooleanSetting = BooleanSetting("tracers", true);
    private val Kinds: List<Kind> = listOf(
        Kind("Lapis", "LAPIS_ARMOR_HELMET", IntSetting("lapis_color", 0x553B82F6)),
        Kind("Umber", "ARMOR_OF_YOG_HELMET", IntSetting("umber_color", 0x55F97316)),
        Kind("Tungsten", "MINERAL_HELMET", IntSetting("tungsten_color", 0x55A1A1AA)),
        Kind("Vanguard", "VANGUARD_HELMET", IntSetting("vanguard_color", 0x55F0ABFC))
    );
    override val Stored: List<Setting<*>> = Marks.Stored + listOf(Names, Tracers) + Kinds.map(Kind::Color);

    private val Looted: MutableSet<Int> = mutableSetOf();
    private var Corpses: List<Corpse> = listOf();
    private var LastLevel: ClientLevel? = null;

    override fun Register() {
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        ChatEvents.Register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to Marks.Rows() + listOf(
            SettingRows.Toggle("Names", Names),
            SettingRows.Toggle("Tracers", Tracers)
        ), "Colors" to Kinds.map {
            Type: Kind -> SettingRows.Color(Type.Name, Type.Color);
        });
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        if (Level !== LastLevel) {
            LastLevel = Level;
            Looted.clear();
        }
        val Self: LocalPlayer? = Game.player;
        Corpses = if (Enabled && Level != null && Self != null && SkyBlock.GetIsland() == ISLAND) Find(Level, Self) else listOf();
        Marks.Show(Corpses.map {
            Found: Corpse -> ESPMarks.Mark(Found.Body, Found.Type.Color.Value, Tracers.Value);
        });
    }

    private fun Find(Level: ClientLevel, Self: LocalPlayer): List<Corpse> {
        return Level.entitiesForRendering().filterIsInstance<ArmorStand>().mapNotNull {
            Stand: ArmorStand -> if (Stand.id in Looted || !Marks.InReach(Self, Stand)) null else KindOf(Stand)?.let {
                Type: Kind -> Corpse(Stand, Type);
            };
        }.filter {
            Found: Corpse -> Marks.Visible(Found.Body);
        };
    }

    private fun KindOf(Stand: ArmorStand): Kind? {
        val Helmet: String = Stand.getItemBySlot(EquipmentSlot.HEAD).get(DataComponents.CUSTOM_DATA)?.copyTag()?.getStringOr(ID_KEY, "") ?: return null;
        return Kinds.firstOrNull {
            Type: Kind -> Type.Helmet == Helmet;
        };
    }

    private fun Hear(Text: String) {
        val Name: String = LOOTED.find(Text)?.groupValues?.get(1) ?: return;
        val Self: LocalPlayer = Minecraft.getInstance().player ?: return;
        LastLevel?.entitiesForRendering()?.filterIsInstance<ArmorStand>()?.filter {
            Stand: ArmorStand -> Stand.id !in Looted && KindOf(Stand)?.Name.equals(Name, true);
        }?.minByOrNull(Self::distanceToSqr)?.let {
            Stand: ArmorStand -> Looted.add(Stand.id);
        };
    }

    private fun Render(Context: WorldContext) {
        Marks.Draw(Context);
        if (!Names.Value) return;
        val Self: LocalPlayer = Minecraft.getInstance().player ?: return;
        for (Found: Corpse in Corpses) WorldRenderUtil.Text(Context, Found.Body.boundingBox.center.add(0.0, Found.Body.bbHeight / 2 + NAME_HEIGHT, 0.0), Found.Type.Name + " " + Self.distanceTo(Found.Body).roundToInt() + "m", Found.Type.Color.Value);
    }
}
