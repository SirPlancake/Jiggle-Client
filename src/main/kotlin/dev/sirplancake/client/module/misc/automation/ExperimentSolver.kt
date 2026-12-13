package dev.sirplancake.client.module.misc.automation;

interface ExperimentSolver {
    enum class Result {
        WAITING,
        CLICKED,
        FINISHED
    }

    val Prefix: String;
    val Game: String;

    fun Reset();

    fun Tick(CanClick: Boolean): Result;
}
