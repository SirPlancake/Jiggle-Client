package dev.sirplancake.client.util.hypixel;

import dev.sirplancake.client.util.HypixelUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

object DungeonParty {
    private const val REFRESH_MILLIS: Long = 500L;
    private const val REAL_PLAYER_VERSION: Int = 4;
    private val MEMBER: Regex = Regex("^\\[\\d+] (?:\\[[^]]+] )*(\\w{1,16}) .*\\((\\w+)(?: \\w+)?\\)$");

    private var Members: Map<String, String> = mapOf();
    private var ReadAt: Long = 0L;

    fun ClassOf(Target: Entity): String? {
        return ClassOf(Target.name.string);
    }

    fun ClassOf(Name: String): String? {
        return Classes()[Name];
    }

    fun HasTeammates(): Boolean {
        return Classes().size > 1;
    }

    fun IsPerson(Target: Entity): Boolean {
        if (Target !is Player) return false;
        return Target.uuid.version() == REAL_PLAYER_VERSION || ClassOf(Target) != null;
    }

    private fun Classes(): Map<String, String> {
        val Now: Long = System.currentTimeMillis();
        if (Now - ReadAt < REFRESH_MILLIS) return Members;
        ReadAt = Now;
        Members = HypixelUtil.GetRawTabList().mapNotNull(MEMBER::find).associate {
            Match: MatchResult -> Match.groupValues[1] to Match.groupValues[2];
        };
        return Members;
    }
}
