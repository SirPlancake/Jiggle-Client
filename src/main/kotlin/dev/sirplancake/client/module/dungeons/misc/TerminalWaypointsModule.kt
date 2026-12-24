package dev.sirplancake.client.module.dungeons.misc;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.StringSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.DungeonParty;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

object TerminalWaypointsModule : Module {
    private const val ALL: String = "All";
    private const val BY_CLASS: String = "By Class";
    private const val ONLY_MINE: String = "Only Mine";
    private const val TERMINAL: String = "Terminal";
    private const val LEVER: String = "Lever";
    private const val DEVICE: String = "Device";
    private const val START: String = "[BOSS] Goldor: Who dares trespass into my domain?";
    private const val FINISH: String = "The Core entrance is opening!";
    private const val LAST_SECTION: Int = 4;
    private const val LABEL_LIFT: Double = 1.4;
    private const val TAG_REACH: Double = 1.5;
    private const val TAG_HEIGHT: Double = 2.5;
    private const val CHAT_MILLIS: Long = 2000L;
    private val CODES: Regex = Regex("§.");
    private val COMPLETED: Regex = Regex("^(\\w{1,16}) (?:activated|completed) a (lever|terminal|device)!? \\((\\d)/(\\d)\\)$");
    private val VIEWS: List<String> = listOf(ALL, BY_CLASS, ONLY_MINE);
    private val JOBS: List<Job> = listOf(
        Job(1, BlockPos(111, 113, 73), TERMINAL, 1), Job(1, BlockPos(111, 119, 79), TERMINAL, 2), Job(1, BlockPos(89, 112, 92), TERMINAL, 3),
        Job(1, BlockPos(89, 122, 101), TERMINAL, 4), Job(1, BlockPos(106, 124, 113), LEVER, 1), Job(1, BlockPos(94, 124, 113), LEVER, 2),
        Job(1, BlockPos(110, 119, 93), DEVICE, 0),
        Job(2, BlockPos(68, 109, 121), TERMINAL, 1), Job(2, BlockPos(59, 120, 122), TERMINAL, 2), Job(2, BlockPos(47, 109, 121), TERMINAL, 3),
        Job(2, BlockPos(40, 124, 122), TERMINAL, 4), Job(2, BlockPos(39, 108, 143), TERMINAL, 5), Job(2, BlockPos(23, 132, 138), LEVER, 1),
        Job(2, BlockPos(27, 124, 127), LEVER, 2), Job(2, BlockPos(60, 131, 142), DEVICE, 0),
        Job(3, BlockPos(-3, 109, 112), TERMINAL, 1), Job(3, BlockPos(-3, 119, 93), TERMINAL, 2), Job(3, BlockPos(19, 123, 93), TERMINAL, 3),
        Job(3, BlockPos(-3, 109, 77), TERMINAL, 4), Job(3, BlockPos(14, 122, 55), LEVER, 1), Job(3, BlockPos(2, 122, 55), LEVER, 2),
        Job(3, BlockPos(-2, 119, 77), DEVICE, 0),
        Job(4, BlockPos(41, 109, 29), TERMINAL, 1), Job(4, BlockPos(44, 121, 29), TERMINAL, 2), Job(4, BlockPos(67, 109, 29), TERMINAL, 3),
        Job(4, BlockPos(72, 115, 48), TERMINAL, 4), Job(4, BlockPos(84, 121, 34), LEVER, 1), Job(4, BlockPos(86, 128, 46), LEVER, 2),
        Job(4, BlockPos(63, 126, 35), DEVICE, 0)
    );
    private val SPLIT: Map<String, Set<String>> = mapOf(
        "Mage" to setOf("1T4", "2T2", "3T2", "4T2"),
        "Berserk" to setOf("1T3", "2T3", "2T4", "3T3", "4T3", "4L1", "4L2", "4D0"),
        "Tank" to setOf("1T1", "1T2", "2T1", "2T3", "3T1", "4T1"),
        "Healer" to setOf("1D0", "2D0", "2L1", "2L2", "3D0", "3L1", "3L2", "4T3", "4L1", "4L2", "4D0"),
        "Archer" to setOf("1L1", "1L2", "2T5", "2L1", "2L2", "3T4", "3L1", "3L2", "4T4", "4L1", "4L2")
    );

    override val ID: String = "terminal_waypoints";
    override val Name: String = "Terminal Waypoints";
    override val Description: String = "Marks the terminals, levers and device left in Goldor's current section.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Rendering";
    override val Floors: String = "F7/M7";
    override var Enabled: Boolean = false;
    private val View: StringSetting = StringSetting("view", BY_CLASS);
    private val Labels: BooleanSetting = BooleanSetting("labels", true);
    private val HideDone: BooleanSetting = BooleanSetting("hide_done", false);
    private val LeftColor: IntSetting = IntSetting("left_color", 0x55EF4444);
    private val MineColor: IntSetting = IntSetting("mine_color", 0x55EC4899);
    private val DoneColor: IntSetting = IntSetting("done_color", 0x5522C55E);
    override val Stored: List<Setting<*>> = listOf(View, Labels, HideDone, LeftColor, MineColor, DoneColor);

    private class Job(val Section: Int, val Spot: BlockPos, val Kind: String, Number: Int) {
        val Key: String = Section.toString() + Kind.first() + Number;
        val Label: String = if (Kind == TERMINAL) Kind + " #" + Number else Kind;
    }

    private val Done: MutableSet<Job> = mutableSetOf();
    private val Heard: MutableMap<Job, Long> = mutableMapOf();
    private val LeverStart: MutableMap<Job, Boolean> = mutableMapOf();
    private var LastCompleted: String = "";
    private var Section: Int = 0;
    private var RunLevel: ClientLevel? = null;

    override fun Register() {
        ClientReceiveMessageEvents.GAME.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message.string.replace(CODES, "").trim());
        };
        ClientTickEvents.END_CLIENT_TICK.register {
            Game: Minecraft -> Tick(Game);
        };
        LevelRenderEvents.COLLECT_SUBMITS.register {
            Context: WorldContext -> Render(Context);
        };
    }

    override fun Settings(): Map<String, List<SettingRow>> {
        return linkedMapOf("Waypoints" to listOf(
            SettingRows.Choice("Show", View, VIEWS),
            SettingRows.Toggle("Labels", Labels),
            SettingRows.Toggle("Hide Done", HideDone)
        ), "Colors" to listOf(
            SettingRows.Color("To Do Color", LeftColor),
            SettingRows.Color("My Color", MineColor),
            SettingRows.Color("Done Color", DoneColor)
        ));
    }

    private fun Hear(Text: String) {
        if (Text == START) {
            Clear();
            RunLevel = Minecraft.getInstance().level;
            Section = 1;
        }
        if (Section == 0) return;
        if (Text == FINISH) {
            Clear();
            return;
        }
        val Match: MatchResult = COMPLETED.find(Text) ?: return;
        if (Text == LastCompleted) return;
        LastCompleted = Text;
        val (Name: String, Kind: String, Count: String, Total: String) = Match.destructured;
        Finish(Name, Kind);
        if (Count == Total) Section = if (Section == LAST_SECTION) 0 else Section + 1;
    }

    private fun Finish(Name: String, Kind: String) {
        val Finisher: Player = Minecraft.getInstance().level?.players()?.firstOrNull {
            Someone: Player -> Someone.name.string == Name;
        } ?: return;
        val Nearest: Job = JOBS.filter {
            Item: Job -> Item.Section == Section && Item !in Done && Item.Kind.equals(Kind, true);
        }.minByOrNull {
            Item: Job -> Vec3.atCenterOf(Item.Spot).distanceToSqr(Finisher.position());
        } ?: return;
        Done.add(Nearest);
        Heard[Nearest] = System.currentTimeMillis();
    }

    private fun Tick(Game: Minecraft) {
        if (Section == 0) return;
        val Level: ClientLevel? = Game.level;
        if (Level == null || Level !== RunLevel || !Dungeon.IsDungeon()) {
            Clear();
            return;
        }
        if (!Enabled) return;
        for (Item: Job in JOBS) if (Item.Section == Section) Check(Level, Item);
    }

    private fun Check(Level: ClientLevel, Item: Job) {
        val Tagged: Boolean? = ReadTag(Level, Item);
        if (Tagged == true || (Tagged == null && Item.Kind == LEVER && IsFlipped(Level, Item))) Done.add(Item);
        if (Tagged == false && System.currentTimeMillis() - (Heard[Item] ?: 0L) > CHAT_MILLIS) Done.remove(Item);
    }

    private fun ReadTag(Level: ClientLevel, Item: Job): Boolean? {
        val Tags: List<String> = Level.getEntitiesOfClass(ArmorStand::class.java, AABB(Item.Spot).inflate(TAG_REACH, TAG_HEIGHT, TAG_REACH)).mapNotNull {
            Stand: ArmorStand -> Stand.customName?.string?.replace(CODES, "");
        };
        val Waiting: List<String> = Tags.filter {
            Tag: String -> Tag.contains("Inactive") || Tag.startsWith("Not ");
        };
        if ((Tags - Waiting.toSet()).any {
            Tag: String -> Tag.contains("Activ");
        }) return true;
        return if (Waiting.isEmpty()) null else false;
    }

    private fun IsFlipped(Level: ClientLevel, Item: Job): Boolean {
        val Lever: BlockState = BlockPos.betweenClosed(Item.Spot.offset(-1, -1, -1), Item.Spot.offset(1, 1, 1)).map(Level::getBlockState).firstOrNull {
            State: BlockState -> State.block is LeverBlock;
        } ?: return false;
        val Powered: Boolean = Lever.getValue(LeverBlock.POWERED);
        return Powered != LeverStart.getOrPut(Item) {
            Powered;
        };
    }

    private fun Clear() {
        RunLevel = null;
        Section = 0;
        LastCompleted = "";
        Done.clear();
        Heard.clear();
        LeverStart.clear();
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || Section == 0) return;
        val Mine: Set<String>? = Minecraft.getInstance().player?.let(DungeonParty::ClassOf)?.let(SPLIT::get);
        for (Item: Job in JOBS) {
            if (Item.Section != Section || (HideDone.Value && Item in Done)) continue;
            if (View.Value == ONLY_MINE && Mine != null && Item.Key !in Mine) continue;
            val Color: Int = ColorOf(Item, View.Value != ALL && Mine?.contains(Item.Key) == true);
            WorldRenderUtil.WallBox(Context, AABB(Item.Spot), Color);
            if (Labels.Value) WorldRenderUtil.Text(Context, Vec3.atCenterOf(Item.Spot).add(0.0, LABEL_LIFT, 0.0), Item.Label, Color);
        }
    }

    private fun ColorOf(Item: Job, IsMine: Boolean): Int {
        if (Item in Done) return DoneColor.Value;
        return if (IsMine) MineColor.Value else LeftColor.Value;
    }
}
