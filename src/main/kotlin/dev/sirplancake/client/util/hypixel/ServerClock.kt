package dev.sirplancake.client.util.hypixel;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

object ServerClock {
    private const val WINDOW: Int = 40;
    private const val SLACK: Int = 4;
    private const val SILENT: Int = 100;

    var Now: Long = 0L
        private set;
    var Passed: Int = 0
        private set;
    private var Arrived: Int = 0;
    private var WindowTicks: Int = 0;
    private var WindowPings: Int = 0;
    private var Quiet: Int = 0;
    private var Trusted: Boolean = false;

    fun Register() {
        ClientTickEvents.START_CLIENT_TICK.register {
            _: Minecraft -> Tick();
        };
    }

    @JvmStatic
    fun OnPing() {
        Arrived++;
    }

    private fun Tick() {
        val Count: Int = Arrived;
        Arrived = 0;
        Quiet = if (Count > 0) 0 else Quiet + 1;
        if (Quiet >= SILENT) Trusted = false;
        Measure(Count);
        Passed = if (Trusted) Count else 1;
        Now += Passed;
    }

    private fun Measure(Count: Int) {
        WindowPings += Count;
        if (++WindowTicks < WINDOW) return;
        if (WindowPings in WINDOW - SLACK..WINDOW + SLACK) Trusted = true;
        WindowTicks = 0;
        WindowPings = 0;
    }
}
