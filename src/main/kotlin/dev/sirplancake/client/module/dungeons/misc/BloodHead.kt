package dev.sirplancake.client.module.dungeons.misc;

import net.minecraft.world.phys.Vec3;

class BloodHead(private var Place: Vec3) {
    companion object {
        private const val FIRST_REACH: Double = 16.1;
        private const val LATER_REACH: Double = 11.9;
        private const val FIRST_TICKS: Long = 78L;
        private const val LATER_TICKS: Long = 38L;
        private const val SURE_TICKS: Long = 3L;
        private const val REST_TICKS: Long = 6L;
        private const val SLOWEST: Double = 0.1;
        private const val FASTEST: Double = 0.6;
        private const val BEND: Double = 0.1;
    }

    private var Start: Vec3 = Place;
    private var StartedAt: Long = 0L;
    private var MovedAt: Long = 0L;
    private var IsLater: Boolean = false;
    private var Launched: Boolean = false;

    fun Move(Point: Vec3, Now: Long, Later: Boolean, ByWatcher: (Vec3) -> Boolean) {
        if (Point == Place) return;
        if (Rests(Now)) {
            Start = Place;
            StartedAt = Now;
            IsLater = Later;
            Launched = ByWatcher(Start);
        }
        Launched = Launched && !Bends(Point);
        Place = Point;
        MovedAt = Now;
    }

    fun Flies(Now: Long): Boolean {
        val Speed: Double = Place.distanceTo(Start) / (MovedAt - StartedAt + 1);
        return Launched && !Rests(Now) && Now - StartedAt >= SURE_TICKS && Speed in SLOWEST..FASTEST;
    }

    fun Spot(): Vec3 {
        return Start.add(Place.subtract(Start).normalize().scale(if (IsLater) LATER_REACH else FIRST_REACH));
    }

    fun Left(Now: Long): Long {
        return (if (IsLater) LATER_TICKS else FIRST_TICKS) - (Now - StartedAt);
    }

    private fun Rests(Now: Long): Boolean {
        return MovedAt == 0L || Now - MovedAt > REST_TICKS;
    }

    private fun Bends(Point: Vec3): Boolean {
        val Way: Vec3 = Point.subtract(Start);
        return Place.subtract(Start).cross(Way.normalize()).length() > BEND || Way.length() < Place.distanceTo(Start);
    }
}