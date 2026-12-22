package dev.sirplancake.client.update;

import dev.sirplancake.client.JiggleClient;
import dev.sirplancake.client.util.ThemeUtil;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.minecraft.network.chat.Component;
import java.time.Duration;

object VersionChecker {
    private val INTERVAL: Duration = Duration.ofMinutes(10);
    private val CURRENT: Version = FabricLoader.getInstance().getModContainer(JiggleClient.MOD_ID).get().metadata.version;

    @Volatile
    private var Latest: String? = null;

    fun Start() {
        Thread.ofVirtual().name("Jiggle Version Checker").start {
            while (true) {
                Check();
                Thread.sleep(INTERVAL);
            }
        };
    }

    fun Installed(): String {
        return CURRENT.friendlyString;
    }

    fun Newer(): String? {
        return Latest?.takeIf {
            Found: String -> Found != CURRENT.friendlyString;
        };
    }

    fun Status(): Component {
        val Installed: String = "v" + CURRENT.friendlyString;
        val Found: String = Latest ?: return Component.literal(Installed);
        if (Found == CURRENT.friendlyString) return Component.literal(Installed + " (").append(Component.literal("Up to Date").withColor(ThemeUtil.LATEST)).append(")");
        return Component.empty()
            .append(Component.literal(Installed).withColor(ThemeUtil.OUTDATED))
            .append(" → ")
            .append(Component.literal("v" + Found).withColor(ThemeUtil.LATEST));
    }

    private fun Check() {
        try {
            FindNewer();
        } catch (Error: Exception) {
            JiggleClient.LOGGER.warn("Could not check for updates: {}", Error.toString());
        }
    }

    private fun FindNewer() {
        val Number: String = ReleaseSource.Latest()?.Version ?: CURRENT.friendlyString;
        Latest = if (Version.parse(Number) > CURRENT) Number else CURRENT.friendlyString;
    }
}