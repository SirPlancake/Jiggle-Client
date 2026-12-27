package dev.sirplancake.client.util;

import dev.sirplancake.client.util.hypixel.Dungeon;
import dev.sirplancake.client.util.hypixel.Hypixel;
import dev.sirplancake.client.util.hypixel.SkyBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerScoreEntry;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

object HypixelUtil {
    private const val DOMAIN: String = "hypixel.net";
    private val COLOR_CODE: Regex = Regex("§.?");
    private val HIDDEN: Regex = Regex("[\\p{So}\\p{Cf}\\p{Co}\\p{Cn}\\p{Cs}\\x{FE0F}]");
    val TAB_ORDER: Comparator<PlayerInfo> = compareBy<PlayerInfo> {
        Entry: PlayerInfo -> -Entry.tabListOrder;
    }.thenBy {
        Entry: PlayerInfo -> Entry.team?.name ?: "";
    }.thenBy {
        Entry: PlayerInfo -> Entry.profile.name.lowercase();
    };

    fun GetHypixel(): Hypixel {
        return Hypixel;
    }

    fun GetSkyBlock(): SkyBlock {
        return SkyBlock;
    }

    fun GetDungeon(): Dungeon {
        return Dungeon;
    }

    fun IsHypixel(): Boolean {
        return IsHypixelAddress() || IsHypixelBrand();
    }

    fun IsSkyBlock(): Boolean {
        if (!IsHypixel()) return false;
        val Title: String = SidebarObjective()?.displayName?.string ?: return false;
        return Clean(Title).contains("SKYBLOCK", true);
    }

    fun IsDungeon(): Boolean {
        return Dungeon.IsDungeon();
    }

    fun IsLimbo(): Boolean {
        return Minecraft.getInstance().level != null && IsHypixel() && SidebarObjective() == null;
    }

    fun GetSidebar(): List<String> {
        val Sidebar: Objective = SidebarObjective() ?: return listOf();
        val Board: Scoreboard = Sidebar.scoreboard;
        return Board.listPlayerScores(Sidebar).map {
            Entry: PlayerScoreEntry -> Clean(PlayerTeam.formatNameForTeam(Board.getPlayersTeam(Entry.owner()), Entry.ownerName()).string);
        };
    }

    fun GetTabList(): List<String> {
        val Players: Collection<PlayerInfo> = Minecraft.getInstance().connection?.listedOnlinePlayers ?: return listOf();
        return Players.mapNotNull {
            Info: PlayerInfo -> Info.tabListDisplayName?.string?.let(::Clean);
        };
    }

    fun GetSortedTabList(): List<String> {
        return GetStyledTabList().map {
            Line: Component -> Clean(Line.string);
        };
    }

    fun GetStyledTabList(): List<Component> {
        val Players: Collection<PlayerInfo> = Minecraft.getInstance().connection?.listedOnlinePlayers ?: return listOf();
        return Players.sortedWith(TAB_ORDER).mapNotNull(PlayerInfo::getTabListDisplayName);
    }

    fun GetRawTabList(): List<String> {
        val Players: Collection<PlayerInfo> = Minecraft.getInstance().connection?.listedOnlinePlayers ?: return listOf();
        return Players.mapNotNull {
            Info: PlayerInfo -> Info.tabListDisplayName?.string?.replace(COLOR_CODE, "")?.trim();
        };
    }

    fun Find(Lines: List<String>, Pattern: Regex): String? {
        return Lines.firstNotNullOfOrNull {
            Line: String -> Pattern.find(Line)?.groupValues?.get(1);
        };
    }

    fun FindNumber(Lines: List<String>, Pattern: Regex): Long? {
        return Find(Lines, Pattern)?.replace(",", "")?.toLongOrNull();
    }

    private fun SidebarObjective(): Objective? {
        return Minecraft.getInstance().level?.scoreboard?.getDisplayObjective(DisplaySlot.SIDEBAR);
    }

    fun Clean(Text: String): String {
        return HIDDEN.replace(COLOR_CODE.replace(Text, ""), "").trim();
    }

    private fun IsHypixelAddress(): Boolean {
        val Address: String = Minecraft.getInstance().currentServer?.ip ?: return false;
        val Host: String = Address.substringBefore(':').trim().lowercase();
        return Host == DOMAIN || Host.endsWith("." + DOMAIN);
    }

    private fun IsHypixelBrand(): Boolean {
        return Minecraft.getInstance().connection?.serverBrand()?.contains("hypixel", true) == true;
    }
}