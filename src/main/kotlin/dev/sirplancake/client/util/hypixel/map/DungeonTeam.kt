package dev.sirplancake.client.util.hypixel.map;

import dev.sirplancake.client.util.AnimationUtil;
import dev.sirplancake.client.util.hypixel.DungeonScore;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerSkin;
import kotlin.math.hypot;

object DungeonTeam {
    private const val SMOOTHING: Float = 8.0f;
    private const val NEARBY_REACH: Float = 0.75f;
    private const val FOLLOW_REACH: Float = 1.5f;
    private const val DEAD: String = "DEAD";
    private val CODES: Regex = Regex("§.");
    private val MEMBER: Regex = Regex("^\\[\\d+] (?:\\[[^]]+] )*(\\w{1,16}) .*\\((\\w+)(?: \\w+)?\\)$");

    class Member(val Name: String, val Self: Boolean = false) {
        var Skin: PlayerSkin? = null;
        var Alive: Boolean = true;
        var Target: PaperMap.Marker? = null;
        var Shown: PaperMap.Marker? = null;
    }

    private val Members: MutableMap<String, Member> = linkedMapOf();
    private var Team: List<Member> = listOf();
    private var Strangers: List<PaperMap.Marker> = listOf();
    private var LastFrame: Long = System.nanoTime();

    fun Clear() {
        Members.clear();
        Team = listOf();
        Strangers = listOf();
    }

    fun RoomOf(Name: String): String? {
        if (DungeonScore.InBoss) return null;
        val Place: PaperMap.Marker = Members[Name]?.Target ?: return null;
        return DungeonMap.NameAt(Place);
    }

    fun Update(Game: Minecraft, Markers: List<PaperMap.Marker>?) {
        val Self: String = Game.player?.gameProfile?.name ?: return;
        val Listed: List<PlayerInfo> = Game.connection?.listedOnlinePlayers?.sortedWith(compareBy<PlayerInfo> {
            Entry: PlayerInfo -> -Entry.tabListOrder;
        }.thenBy {
            Entry: PlayerInfo -> Entry.team?.name ?: "";
        }.thenBy {
            Entry: PlayerInfo -> Entry.profile.name.lowercase();
        }) ?: return;
        val Found: List<Member> = Listed.mapNotNull {
            Entry: PlayerInfo -> Entry.tabListDisplayName?.string?.replace(CODES, "")?.trim()?.let {
                Line: String -> Read(Game, Entry, Line, Self);
            };
        }.distinct();
        if (Found.isNotEmpty()) Team = Found;
        if (Markers == null) return;
        Match(Game, Markers);
    }

    private fun Match(Game: Minecraft, Markers: List<PaperMap.Marker>) {
        val Nearby: Map<String, AbstractClientPlayer> = NearbyPlayers(Game);
        val Waiting: MutableList<Member> = Team.filter(Member::Alive).toMutableList();
        if (InOrder(Waiting, Markers, Nearby)) {
            Waiting.forEachIndexed {
                Index: Int, Mate: Member -> Mate.Target = Markers[Index];
            };
            Strangers = listOf();
            return;
        }
        val Free: MutableList<PaperMap.Marker> = Markers.toMutableList();
        Waiting.removeAll {
            Mate: Member -> Nearby[Mate.Name]?.let {
                Body: AbstractClientPlayer -> Take(Free, Mate, DungeonMap.ToCell(Body.x), DungeonMap.ToCell(Body.z), NEARBY_REACH);
            } ?: false;
        };
        Waiting.removeAll {
            Mate: Member -> Mate.Target?.let {
                Before: PaperMap.Marker -> Take(Free, Mate, Before.X, Before.Z, FOLLOW_REACH);
            } ?: false;
        };
        if (Free.size == 1 && Waiting.size == 1) Waiting.first().Target = Free.removeFirst();
        Strangers = Free;
    }

    // Hypixel sends the markers of living teammates in tab list order. Teammates we can see tell when the two are out of step, such as right after a death.
    private fun InOrder(Living: List<Member>, Markers: List<PaperMap.Marker>, Nearby: Map<String, AbstractClientPlayer>): Boolean {
        return Living.size == Markers.size && Living.indices.all {
            Index: Int -> Nearby[Living[Index].Name]?.let {
                Body: AbstractClientPlayer -> hypot(Markers[Index].X - DungeonMap.ToCell(Body.x), Markers[Index].Z - DungeonMap.ToCell(Body.z)) <= NEARBY_REACH;
            } ?: true;
        };
    }

    private fun Take(Free: MutableList<PaperMap.Marker>, Mate: Member, X: Float, Z: Float, Reach: Float): Boolean {
        val Closest: PaperMap.Marker = Free.minByOrNull {
            Spot: PaperMap.Marker -> hypot(Spot.X - X, Spot.Z - Z);
        } ?: return false;
        if (hypot(Closest.X - X, Closest.Z - Z) > Reach) return false;
        Free.remove(Closest);
        Mate.Target = Closest;
        return true;
    }

    private fun NearbyPlayers(Game: Minecraft): Map<String, AbstractClientPlayer> {
        return Game.level?.players()?.associateBy {
            Body: AbstractClientPlayer -> Body.gameProfile.name;
        } ?: mapOf();
    }

    fun Frame(Game: Minecraft): List<Member> {
        val Seconds: Float = AnimationUtil.SecondsSince(LastFrame);
        LastFrame = System.nanoTime();
        val Partial: Float = Game.deltaTracker.getGameTimeDeltaPartialTick(false);
        val Nearby: Map<String, AbstractClientPlayer> = NearbyPlayers(Game);
        val Shown: List<Member> = Team.filter(Member::Alive).onEach {
            Mate: Member -> Mate.Shown = Nearby[Mate.Name]?.let {
                Body: AbstractClientPlayer -> MarkerOf(Body, Partial);
            } ?: Glide(Mate, Seconds);
        }.filter {
            Mate: Member -> Mate.Shown != null;
        } + Strangers.map(::Stranger);
        val Player: LocalPlayer = Game.player ?: return Shown;
        val Self: Member = Member(Player.gameProfile.name, true);
        Self.Skin = Player.skin;
        Self.Shown = MarkerOf(Player, Partial);
        return Shown + Self;
    }

    private fun Stranger(Spot: PaperMap.Marker): Member {
        val Unnamed: Member = Member("");
        Unnamed.Shown = Spot;
        return Unnamed;
    }

    private fun Read(Game: Minecraft, Entry: PlayerInfo, Line: String, Self: String): Member? {
        val Match: MatchResult = MEMBER.find(Line) ?: return null;
        val Name: String = Match.groupValues[1];
        if (Name == Self) return null;
        val Mate: Member = Members.getOrPut(Name) {
            Member(Name);
        };
        Mate.Alive = Match.groupValues[2] != DEAD;
        Mate.Skin = (Game.connection?.getPlayerInfo(Name) ?: Entry).skin;
        return Mate;
    }

    private fun MarkerOf(Body: AbstractClientPlayer, Partial: Float): PaperMap.Marker {
        return PaperMap.Marker(DungeonMap.ToCell(Mth.lerp(Partial.toDouble(), Body.xo, Body.x)), DungeonMap.ToCell(Mth.lerp(Partial.toDouble(), Body.zo, Body.z)), Body.getViewYRot(Partial));
    }

    private fun Glide(Mate: Member, Seconds: Float): PaperMap.Marker? {
        val Target: PaperMap.Marker = Mate.Target ?: return null;
        val From: PaperMap.Marker = Mate.Shown ?: return Target;
        val Yaw: Float = From.Yaw + Mth.wrapDegrees(Target.Yaw - From.Yaw);
        return PaperMap.Marker(
            AnimationUtil.Approach(From.X, Target.X, SMOOTHING, Seconds),
            AnimationUtil.Approach(From.Z, Target.Z, SMOOTHING, Seconds),
            AnimationUtil.Approach(From.Yaw, Yaw, SMOOTHING, Seconds)
        );
    }
}
