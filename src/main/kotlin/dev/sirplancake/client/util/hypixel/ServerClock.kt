package dev.sirplancake.client.util.hypixel;

object ServerClock {
    private const val WINDOW: Int = 40;
    private const val SLACK: Int = 4;
    private const val SILENT: Int = 100;
    private var Arrived: Int = 0;
    private var WindowTicks: Int = 0;
    private var WindowPings: Int = 0;
    private var Quiet: Int = 0;
    private var Trusted: Boolean = false;

    @JvmStatic
    fun OnPing() {
        Arrived++;
    }

    fun Take(): Int {
        val Count: Int = Arrived;
        Arrived = 0;
        Quiet = if (Count > 0) 0 else Quiet + 1;
        if (Quiet >= SILENT) Trusted = false;
        Measure(Count);
        return if (Trusted) Count else 1;
    }

    private fun Measure(Count: Int) {
        WindowPings += Count;
        if (++WindowTicks < WINDOW) return;
        if (WindowPings in WINDOW - SLACK..WINDOW + SLACK) Trusted = true;
        WindowTicks = 0;
        WindowPings = 0;
    }
}
