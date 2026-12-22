package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.EntityHighlightUtil;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;

object ThreeWeirdosModule : Module {
    private const val SEARCH_RADIUS: Double = 24.0;
    private const val CHEST_REACH: Int = 1;
    private const val CHEST_DROP: Int = 3;
    private const val NPC_REACH: Double = 1.0;
    private const val NPC_DROP: Double = 3.0;
    private val SPEECH: Regex = Regex("^\\[NPC] (\\w+): (.+)$");
    private val COLOR_CODE: Regex = Regex("§.");
    private val ENDING: Regex = Regex("[.!]+$");
    private val ANSWERS: List<Regex> = listOf(
        Regex("^The reward is not in my chest$"),
        Regex("^At least one of them is lying, and the reward is not in .+'s chest$"),
        Regex("^My chest doesn't have the reward\\. We are all telling the truth$"),
        Regex("^My chest has the reward and I'm telling the truth$"),
        Regex("^The reward isn't in any of our chests$"),
        Regex("^Both of them are telling the truth\\. Also, .+ has the reward in their chest$")
    );
    private val LIES: List<Regex> = listOf(
        Regex("^One of us is telling the truth$"),
        Regex("^They are both telling the truth\\. The reward isn't in .+'s chest$"),
        Regex("^We are all telling the truth$"),
        Regex("^.+ is telling the truth and the reward is in his chest$"),
        Regex("^My chest doesn't have the reward\\. At least one of the others is telling the truth$"),
        Regex("^One of the others is lying$"),
        Regex("^They are both telling the truth, the reward is in .+'s chest$"),
        Regex("^They are both lying, the reward is in my chest$"),
        Regex("^The reward is in my chest$"),
        Regex("^The reward is not in my chest\\. They are both lying$"),
        Regex("^.+ is telling the truth$"),
        Regex("^My chest has the reward$")
    );

    override val ID: String = "three_weirdos";
    override val Name: String = "Three Weirdos";
    override val Description: String = "Highlights the NPC and chest that hold the Three Weirdos reward.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override var Enabled: Boolean = false;
    private val CorrectColor: IntSetting = IntSetting("highlight_color", 0x3300FF50);
    private val WrongColor: IntSetting = IntSetting("incorrect_color", 0x33FF4040);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(CorrectColor, WrongColor, Tracer, ThroughWalls);
    private val Marks: MutableMap<String, Mark> = linkedMapOf();

    private data class Mark(val Chest: BlockPos, val Body: LivingEntity?, val Correct: Boolean) {
        var Opened: Boolean = false;
    }

    override fun Register() {
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string);
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Highlight" to listOf(
            Fixed("Correct Color", ColorWidget(CorrectColor.Value) {
                Value: Int -> CorrectColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Wrong Color", ColorWidget(WrongColor.Value) {
                Value: Int -> WrongColor.Value = Value;
            }, ColorWidget.WIDTH, ColorWidget.HEIGHT),
            Fixed("Tracer", SwitchWidget(Tracer.Value) {
                Value: Boolean -> Tracer.Value = Value;
            }, SwitchWidget.WIDTH, SwitchWidget.HEIGHT),
            SettingRows.Toggle("Through Walls", ThroughWalls).Danger()
        ));
    }

    private fun Hear(Text: String) {
        if (!Enabled || !HypixelUtil.IsDungeon()) return;
        val Match: MatchResult = SPEECH.find(Plain(Text)) ?: return;
        val Line: String = ENDING.replace(Match.groupValues[2].trim(), "");
        val Correct: Boolean = Matches(ANSWERS, Line);
        if (!Correct && !Matches(LIES, Line)) return;
        JiggleClient.LOGGER.info("Three Weirdos: {} is {}", Match.groupValues[1], if (Correct) "right" else "wrong");
        Locate(Match.groupValues[1], Correct);
    }

    private fun Matches(Patterns: List<Regex>, Line: String): Boolean {
        return Patterns.any {
            Pattern: Regex -> Pattern.matches(Line);
        };
    }

    private fun Locate(Name: String, Correct: Boolean) {
        val Game: Minecraft = Minecraft.getInstance();
        val Level: ClientLevel = Game.level ?: return;
        val Player: LocalPlayer = Game.player ?: return;
        val Stand: ArmorStand? = Level.getEntitiesOfClass(ArmorStand::class.java, Player.boundingBox.inflate(SEARCH_RADIUS)) {
            Candidate: ArmorStand -> Plain(Candidate.customName?.string ?: "").contains(Name);
        }.firstOrNull();
        if (Stand == null) {
            JiggleClient.LOGGER.info("Three Weirdos: no armor stand named {} nearby", Name);
            return;
        }
        val Found: BlockPos? = FindChest(Level, Stand.blockPosition());
        if (Found == null) {
            JiggleClient.LOGGER.info("Three Weirdos: no chest next to {} at {}", Name, Stand.blockPosition());
            return;
        }
        Marks[Name] = Mark(Found, FindBody(Level, Stand, Player), Correct);
    }

    private fun FindBody(Level: ClientLevel, Stand: ArmorStand, Player: LocalPlayer): LivingEntity? {
        val Area: AABB = Stand.boundingBox.inflate(NPC_REACH, 0.0, NPC_REACH).expandTowards(0.0, -NPC_DROP, 0.0);
        return Level.getEntitiesOfClass(LivingEntity::class.java, Area) {
            Candidate: LivingEntity -> Candidate !is ArmorStand && Candidate != Player;
        }.minByOrNull {
            Candidate: LivingEntity -> Candidate.distanceToSqr(Stand.x, Candidate.y, Stand.z);
        };
    }

    private fun FindChest(Level: ClientLevel, Base: BlockPos): BlockPos? {
        return BlockPos.betweenClosedStream(Base.offset(-CHEST_REACH, -CHEST_DROP, -CHEST_REACH), Base.offset(CHEST_REACH, 0, CHEST_REACH)).map(BlockPos::immutable).filter {
            Spot: BlockPos -> Level.getBlockState(Spot).`is`(Blocks.CHEST);
        }.toList().minByOrNull {
            Spot: BlockPos -> Spot.distSqr(Base);
        };
    }

    private fun Tick(Game: Minecraft) {
        if (Marks.isEmpty()) return;
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        if (!Enabled || Level == null || Player == null) {
            Clear();
            return;
        }
        Marks.entries.removeIf {
            Entry: MutableMap.MutableEntry<String, Mark> ->
            val Gone: Boolean = !Level.getBlockState(Entry.value.Chest).`is`(Blocks.CHEST) || Player.blockPosition().distSqr(Entry.value.Chest) > SEARCH_RADIUS * SEARCH_RADIUS;
            if (Gone) Entry.value.Body?.let(EntityHighlightUtil::Remove);
            Gone;
        };
        Marks.values.forEach {
            Target: Mark ->
            Target.Body?.let {
                Body: LivingEntity -> EntityHighlightUtil.Set(Body, ColorOf(Target), ThroughWalls.Value);
            };
            if (((Level.getBlockEntity(Target.Chest) as? ChestBlockEntity)?.getOpenNess(1.0f) ?: 0.0f) > 0.0f) Target.Opened = true;
        };
    }

    private fun ColorOf(Target: Mark): Int {
        return if (Target.Correct) CorrectColor.Value else WrongColor.Value;
    }

    private fun Plain(Text: String): String {
        return COLOR_CODE.replace(Text, "").trim();
    }

    private fun Clear() {
        Marks.values.forEach {
            Target: Mark -> Target.Body?.let(EntityHighlightUtil::Remove);
        };
        Marks.clear();
    }

    private fun Render(Context: WorldContext) {
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        if (!Enabled) return;
        Marks.values.forEach {
            Target: Mark ->
            WorldRenderUtil.Chest(Context, Level, Target.Chest, ColorOf(Target), ThroughWalls.Value);
            if (Tracer.Value && Target.Correct && !Target.Opened) WorldRenderUtil.BlockTracer(Context, Level, Target.Chest, CorrectColor.Value, ThroughWalls.Value);
        };
    }
}
