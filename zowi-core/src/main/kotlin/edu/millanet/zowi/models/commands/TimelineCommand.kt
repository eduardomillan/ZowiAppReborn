package edu.millanet.zowi.models.commands

data class TimelineCommand(
    val command: Command,
    var repetitions: Int
) {
    var isThisCommandBeingPlayed: Boolean = false
    var isTimelineBeingPlayed: Boolean = false

    // Nombres usados por el código Java de la app (setters sin el prefijo "is").
    fun setIsBeingPlayed(value: Boolean) { isThisCommandBeingPlayed = value }
    fun setIsTimelineBeingPlayed(value: Boolean) { isTimelineBeingPlayed = value }

    fun copy(): TimelineCommand = TimelineCommand(command.copy(), repetitions)
}
