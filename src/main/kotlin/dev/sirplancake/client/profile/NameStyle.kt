package dev.sirplancake.client.profile;

import com.google.gson.JsonObject;
import dev.sirplancake.client.util.JsonUtil;

object NameStyle {
    const val NO_RANK: String = "§7";
    private const val BRACKET: String = "§8";
    private const val LEVELS_PER_COLOR: Int = 40;
    private const val NONE: String = "NONE";
    private const val NORMAL: String = "NORMAL";
    private const val SUPERSTAR: String = "SUPERSTAR";
    private val LEVEL_COLORS: List<String> = listOf("§7", "§f", "§e", "§a", "§2", "§b", "§3", "§9", "§d", "§5", "§6", "§c", "§4");
    private val STAFF: Map<String, String> = mapOf("ADMIN" to "§c", "YOUTUBER" to "§c", "GAME_MASTER" to "§2", "MODERATOR" to "§2", "HELPER" to "§9");
    private val RANKS: Map<String, String> = mapOf("VIP" to "§a", "VIP_PLUS" to "§a", "MVP" to "§b", "MVP_PLUS" to "§b");

    fun RankColor(Player: JsonObject): String {
        val Prefix: String? = JsonUtil.Text(Player, "prefix");
        if (Prefix != null && Prefix.startsWith('§')) return Prefix.take(2);
        val Staff: String? = STAFF[JsonUtil.Text(Player, "rank") ?: NORMAL];
        if (Staff != null) return Staff;
        if (JsonUtil.Text(Player, "monthlyPackageRank") == SUPERSTAR) return if (JsonUtil.Text(Player, "monthlyRankColor") == "AQUA") "§b" else "§6";
        val Bought: String? = listOf("newPackageRank", "packageRank").firstNotNullOfOrNull {
            Key: String -> JsonUtil.Text(Player, Key)?.takeIf {
                Rank: String -> Rank != NONE;
            };
        };
        return RANKS[Bought] ?: NO_RANK;
    }

    fun Title(Level: Int, RankColor: String, Name: String): String {
        val LevelColor: String = LEVEL_COLORS[(Level / LEVELS_PER_COLOR).coerceIn(LEVEL_COLORS.indices)];
        return BRACKET + "[" + LevelColor + Level + BRACKET + "] " + RankColor + Name;
    }
}
