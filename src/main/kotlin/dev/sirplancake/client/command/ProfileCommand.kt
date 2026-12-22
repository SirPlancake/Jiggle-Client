package dev.sirplancake.client.command;

import dev.sirplancake.client.module.misc.other.PersonalViewerModule;
import dev.sirplancake.client.screen.profile.ProfileScreen;
import net.minecraft.client.Minecraft;

object ProfileCommand {
    private val PATTERN: Regex = Regex("/pv(?:\\s+(\\w{1,16}))?", RegexOption.IGNORE_CASE);

    @JvmStatic
    fun Handle(Message: String): Boolean {
        if (!PersonalViewerModule.Enabled) return false;
        val Match: MatchResult = PATTERN.matchEntire(Message.trim()) ?: return false;
        Open(Match.groupValues[1]);
        return true;
    }

    fun Open(Name: String) {
        val Game: Minecraft = Minecraft.getInstance();
        Game.schedule {
            Game.gui.setScreen(ProfileScreen(Name.ifEmpty {
                Game.user.name;
            }));
        };
    }
}
