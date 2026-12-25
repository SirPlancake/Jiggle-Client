package dev.sirplancake.client.module.dungeons.solver;

import dev.sirplancake.client.config.BooleanSetting;
import dev.sirplancake.client.config.IntSetting;
import dev.sirplancake.client.config.Setting;
import dev.sirplancake.client.module.Module;
import dev.sirplancake.client.screen.SettingRow;
import dev.sirplancake.client.screen.SettingRow.Companion.Fixed;
import dev.sirplancake.client.screen.SettingRows;
import dev.sirplancake.client.screen.widget.ColorWidget;
import dev.sirplancake.client.screen.widget.SwitchWidget;
import dev.sirplancake.client.util.HypixelUtil;
import dev.sirplancake.client.util.WorldRenderUtil;
import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.version.WorldContext;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.FaceAttachedHorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

object QuizModule : Module {
    private const val INFLATE: Double = 0.002;
    private const val NONE: Int = -1;
    private const val YEAR_START: Long = 1560276000L;
    private const val YEAR_SECONDS: Long = 446400L;
    private const val YEAR_QUESTION: String = "What SkyBlock year is it?";
    private const val CENTRE_STAND: Int = 1;
    private const val INDENT: String = "    ";
    private const val ROOM_SIZE: Double = 31.0;
    private val LETTERS: String = "ⓐⓑⓒ";
    private val CODES: Regex = Regex("§.");
    private val SPACES: Regex = Regex("\\s+");
    private const val HEART: String = "❤";
    private val HEADER: Regex = Regex("^Question #\\d+$");
    private const val HEADER_START: String = "Question #";
    private const val SEARCH: Int = 3;
    private const val DEPTH: Int = 6;
    private const val RISE: Int = 2;
    private const val MIN_BUTTONS: Int = 2;
    private val NEXT_QUESTION: List<String> = listOf("answered Question #", "2 questions left", "One more question!");
    private const val SPEAKER: String = "[STATUE] Oruo the Omniscient: ";
    private val FINISHED: List<String> = listOf("answered the final question", "chose the wrong answer!");
    private val ANSWERS: Map<String, List<String>> = mapOf(
        "What is the status of The Watcher?" to listOf("Stalker"),
        "What is the status of Bonzo?" to listOf("New Necromancer"),
        "What is the status of Scarf?" to listOf("Apprentice Necromancer"),
        "What is the status of The Professor?" to listOf("Professor"),
        "What is the status of Thorn?" to listOf("Shaman Necromancer"),
        "What is the status of Livid?" to listOf("Master Necromancer"),
        "What is the status of Sadan?" to listOf("Necromancer Lord"),
        "What is the status of Maxor, Storm, Goldor, and Necron?" to listOf("The Wither Lords"),
        "What is the name of the lady of the Nether?" to listOf("Elle"),
        "Which brother is on the Spider" to listOf("Rick"),
        "What is the name of Rick's brother?" to listOf("Pat"),
        "Which villager in the Village gives you a Rogue Sword?" to listOf("Jamie"),
        "What is the name of the person that upgrades pets?" to listOf("Kat"),
        "What is the name of the vendor in the Hub who sells stained" to listOf("Wool Weaver"),
        "How many unique minions are there?" to listOf("69 Minions"),
        "Which of these monsters only spawns at night?" to listOf("Zombie Villager", "Ghast"),
        "Which of these enemies does not spawn in the Spider" to listOf(
            "Zombie Spider", "Cave Spider", "Wither Skeleton", "Dashing Spooder", "Broodfather", "Night Spider"
        ),
        "Which of these is not a dragon in The End?" to listOf(
            "Zoomer Dragon", "Weak Dragon", "Stonk Dragon", "Holy Dragon", "Boomer Dragon",
            "Booger Dragon", "Older Dragon", "Elder Dragon", "Stable Dragon", "Professor Dragon"
        ),
        "How many total Fairy Souls are there?" to listOf("295 Fairy Souls"),
        "How many Fairy Souls are there in Spider" to listOf("19 Fairy Souls"),
        "How many Fairy Souls are there in The End?" to listOf("12 Fairy Souls"),
        "How many Fairy Souls are there in The Farming Islands?" to listOf("20 Fairy Souls"),
        "How many Fairy Souls are there in Crimson Isle?" to listOf("29 Fairy Souls"),
        "How many Fairy Souls are there in The Park?" to listOf("12 Fairy Souls"),
        "How many Fairy Souls are there in Jerry's Workshop?" to listOf("5 Fairy Souls"),
        "How many Fairy Souls are there in Hub?" to listOf("81 Fairy Souls"),
        "How many Fairy Souls are there in The Hub?" to listOf("81 Fairy Souls"),
        "How many Fairy Souls are there in Deep Caverns?" to listOf("22 Fairy Souls"),
        "How many Fairy Souls are there in Gold Mine?" to listOf("12 Fairy Souls"),
        "How many Fairy Souls are there in Golemforge?" to listOf("15 Fairy Souls"),
        "How many Fairy Souls are there in Dungeon Hub?" to listOf("7 Fairy Souls"),
        "How many Fairy Souls are there in Backwater Bayou?" to listOf("5 Fairy Souls")
    );

    override val ID: String = "quiz";
    override val Name: String = "Quiz";
    override val Description: String = "Highlights the right answer to Oruo's questions.";
    override val Category: Int = Module.DUNGEONS;
    override val Tab: String = "Solvers";
    override val Added: String = "1.0.0";
    override var Enabled: Boolean = false;
    private val HighlightColor: IntSetting = IntSetting("highlight_color", 0x5500FF50);
    private val WrongColor: IntSetting = IntSetting("wrong_color", 0x55FF4040);
    private val Tracer: BooleanSetting = BooleanSetting("tracer", true);
    private val ThroughWalls: BooleanSetting = BooleanSetting("through_walls", false);
    override val Stored: List<Setting<*>> = listOf(HighlightColor, WrongColor, Tracer, ThroughWalls);

    private var Answers: List<String>? = null;
    private var Correct: Int = NONE;
    private var Question: String? = null;
    private var Asking: Boolean = false;
    private val Ghosts: MutableSet<Int> = mutableSetOf();
    private val Labels: Array<Vec3?> = arrayOfNulls(LETTERS.length);
    private var Buttons: List<BlockPos?>? = null;
    private val Options: Array<String?> = arrayOfNulls(LETTERS.length);

    override fun Register() {
        ClientReceiveMessageEvents.MODIFY_GAME.register {
            Message: Component, Overlay: Boolean -> if (Overlay) Message else Hear(Message);
        };
        ClientReceiveMessageEvents.GAME_CANCELED.register {
            Message: Component, Overlay: Boolean -> if (!Overlay) Hear(Message);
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
            Fixed("Highlight Color", ColorWidget(HighlightColor.Value) {
                Value: Int -> HighlightColor.Value = Value;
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

    private fun Hear(Message: Component): Component {
        if (!Enabled) return Message;
        val Line: String = Message.string.replace(CODES, "").trim();
        val Finished: Boolean = Line.startsWith(SPEAKER) && FINISHED.any {
            Marker: String -> Line.contains(Marker);
        };
        if (Finished) {
            Clear();
            return Message;
        }
        val Moved: Boolean = NEXT_QUESTION.any {
            Marker: String -> Line.contains(Marker);
        };
        if (Moved) {
            Correct = NONE;
            Options.fill(null);
            return Message;
        }
        if (HEADER.matches(Line)) {
            Asking = true;
            return Message;
        }
        if (Asking && Line.isNotEmpty()) {
            Asking = false;
            Question = Line;
        }
        val Letter: Int = if (Line.isEmpty()) NONE else LETTERS.indexOf(Line[0]);
        if (Letter != NONE) {
            val Option: String = Line.substring(1).trim();
            Options[Letter] = Option;
            val Known: List<String> = Answers ?: return Message;
            val Matches: Boolean = Known.any {
                Answer: String -> Option == Answer;
            };
            if (Matches) {
                Correct = Letter;
            }
            return Component.literal(INDENT).append(Component.literal(LETTERS[Letter].toString()).withStyle(ChatFormatting.GOLD))
                .append(" ").append(Component.literal(Option).withStyle(if (Matches) ChatFormatting.GREEN else ChatFormatting.RED));
        }
        if (Line == YEAR_QUESTION) {
            Answers = listOf("Year " + ((System.currentTimeMillis() / 1000L - YEAR_START) / YEAR_SECONDS + 1L));
            return Message;
        }
        ANSWERS.entries.firstOrNull {
            Entry: Map.Entry<String, List<String>> -> Line.contains(Entry.key);
        }?.let {
            Entry: Map.Entry<String, List<String>> -> Answers = Entry.value;
        };
        return Message;
    }

    private fun Tick(Game: Minecraft) {
        val Level: ClientLevel? = Game.level;
        val Player: LocalPlayer? = Game.player;
        if (!Enabled || Level == null || Player == null || !HypixelUtil.IsDungeon()) {
            Clear();
            return;
        }
        if (Question == null) return;
        val MinX: Int = Dungeon.RoomCorner(Player.x);
        val MinZ: Int = Dungeon.RoomCorner(Player.z);
        Paint(Level, MinX, MinZ);
        if (Correct != NONE && Buttons == null) Buttons = Locate(Level);
    }

    private fun Paint(Level: ClientLevel, MinX: Int, MinZ: Int) {
        val Area: AABB = AABB(MinX.toDouble(), 0.0, MinZ.toDouble(), MinX + ROOM_SIZE, 256.0, MinZ + ROOM_SIZE);
        val Found: MutableMap<Int, ArmorStand> = mutableMapOf();
        for (Hologram: ArmorStand in Level.getEntitiesOfClass(ArmorStand::class.java, Area)) {
            val Label: String = Hologram.customName?.string?.replace(CODES, "") ?: continue;
            if (Label.startsWith(HEADER_START) || Label == Question) {
                if (Hologram.isCustomNameVisible) Hologram.isCustomNameVisible = false;
                Unpick(Hologram);
                continue;
            }
            val Option: Int = OptionOf(Label);
            if (Option != NONE && !Label.contains(HEART)) Found[Option] = Hologram;
        }
        if (Found.size < LETTERS.length) return;
        for ((Option: Int, Hologram: ArmorStand) in Found) {
            Unpick(Hologram);
            Labels[Option] = Hologram.position();
            if (Correct == NONE) continue;
            val Label: String = Hologram.customName?.string?.replace(CODES, "") ?: continue;
            val Painted: Component = Component.literal(Label).withStyle(if (Option == Correct) ChatFormatting.GREEN else ChatFormatting.RED);
            if (Hologram.customName != Painted) Hologram.customName = Painted;
        }
    }

    private fun OptionOf(Label: String): Int {
        val Text: String = Label.replace(SPACES, " ");
        return Options.indices.filter {
            Index: Int -> Text.contains(Options[Index] ?: return@filter false);
        }.maxByOrNull {
            Index: Int -> Options[Index]?.length ?: 0;
        } ?: NONE;
    }

    private fun Unpick(Hologram: ArmorStand) {
        Ghosts.add(Hologram.id);
    }

    fun Ghost(Hologram: ArmorStand): Boolean {
        return Enabled && Ghosts.contains(Hologram.id);
    }

    private fun Locate(Level: ClientLevel): List<BlockPos?>? {
        val Stands: List<BlockPos> = Labels.map {
            Label: Vec3? -> FindStand(Level, Label ?: return null) ?: return null;
        };
        val Centre: Vec3 = Vec3.atCenterOf(Stands[CENTRE_STAND]);
        val Between: Vec3 = Vec3.atCenterOf(Stands.first()).add(Vec3.atCenterOf(Stands.last())).scale(0.5);
        return Stands.mapIndexed {
            Index: Int, Stand: BlockPos -> FindButton(Level, Stand, if (Index == CENTRE_STAND) Between else Centre);
        };
    }

    private fun FindStand(Level: ClientLevel, Label: Vec3): BlockPos? {
        val Base: BlockPos = BlockPos.containing(Label);
        val Counts: MutableMap<BlockPos, Int> = mutableMapOf();
        for (Spot: BlockPos in BlockPos.betweenClosed(Base.x - SEARCH, Base.y - DEPTH, Base.z - SEARCH, Base.x + SEARCH, Base.y + RISE, Base.z + SEARCH)) {
            val State: BlockState = Level.getBlockState(Spot);
            if (State.block !is ButtonBlock || State.getValue(FaceAttachedHorizontalDirectionalBlock.FACE) != AttachFace.WALL) continue;
            val Support: BlockPos = Spot.relative(State.getValue(FaceAttachedHorizontalDirectionalBlock.FACING).opposite).immutable();
            Counts[Support] = (Counts[Support] ?: 0) + 1;
        }
        return Counts.entries.filter {
            Entry: Map.Entry<BlockPos, Int> -> Entry.value >= MIN_BUTTONS;
        }.minByOrNull {
            Entry: Map.Entry<BlockPos, Int> -> Flat(Vec3.atCenterOf(Entry.key), Label);
        }?.key;
    }

    private fun Flat(First: Vec3, Second: Vec3): Double {
        val X: Double = First.x - Second.x;
        val Z: Double = First.z - Second.z;
        return X * X + Z * Z;
    }

    private fun FindButton(Level: ClientLevel, Stand: BlockPos, Facing: Vec3): BlockPos? {
        return Direction.Plane.HORIZONTAL.map {
            Side: Direction -> Stand.relative(Side);
        }.filter {
            Spot: BlockPos -> Level.getBlockState(Spot).block is ButtonBlock;
        }.minByOrNull {
            Spot: BlockPos -> Vec3.atCenterOf(Spot).distanceToSqr(Facing);
        };
    }

    private fun Clear() {
        Answers = null;
        Correct = NONE;
        Question = null;
        Asking = false;
        Buttons = null;
        Ghosts.clear();
        Labels.fill(null);
        Options.fill(null);
    }

    private fun Render(Context: WorldContext) {
        if (!Enabled || Correct == NONE) return;
        val Level: ClientLevel = Minecraft.getInstance().level ?: return;
        val Found: List<BlockPos?> = Buttons ?: return;
        for ((Index: Int, Spot: BlockPos?) in Found.withIndex()) {
            if (Spot == null) continue;
            val Shape: VoxelShape = Level.getBlockState(Spot).getShape(Level, Spot);
            if (Shape.isEmpty) continue;
            WorldRenderUtil.Box(Context, Shape.bounds().move(Spot).inflate(INFLATE), if (Index == Correct) HighlightColor.Value else WrongColor.Value, ThroughWalls.Value);
        }
        val Right: BlockPos = Found.getOrNull(Correct) ?: return;
        if (Tracer.Value) WorldRenderUtil.BlockTracer(Context, Level, Right, HighlightColor.Value, ThroughWalls.Value);
    }
}
