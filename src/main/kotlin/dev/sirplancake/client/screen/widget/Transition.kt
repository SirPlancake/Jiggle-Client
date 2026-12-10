package dev.sirplancake.client.screen.widget;

import dev.sirplancake.client.util.AnimationUtil;

class Transition(Active: Boolean = false) {
    companion object {
        private const val RATE: Float = 18.0f;
    }

    private var Progress: Float = if (Active) 1.0f else 0.0f;
    private var LastFrame: Long = System.nanoTime();

    fun Toward(Active: Boolean): Float {
        Progress = AnimationUtil.Approach(Progress, if (Active) 1.0f else 0.0f, RATE, AnimationUtil.SecondsSince(LastFrame));
        LastFrame = System.nanoTime();
        return Progress;
    }
}
