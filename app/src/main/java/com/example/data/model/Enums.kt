package com.example.data.model

import androidx.compose.runtime.Immutable

enum class Priority(val weight: Int, val label: String) {
    LOW(1, "Low"),
    MEDIUM(2, "Medium"),
    HIGH(3, "High"),
}

enum class HabitStatus(val label: String) {
    FULL("Full"),
    MIN("Min"),
    NO("No"),
    PAUSE("Pause"),
}

enum class HabitBranch {
    A,
    B,
}

enum class HabitObstacle(val label: String) {
    TIME("Time"),
    ENERGY("Energy"),
    DISTRACTION("Distraction"),
}

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark"),
}

object MoodScale {
    @Immutable
    data class MoodInfo(val value: Int, val emoji: String, val label: String)

    val all = listOf(
        MoodInfo(1, "🌧️", "Rough"),
        MoodInfo(2, "⛅", "Low"),
        MoodInfo(3, "🌤️", "Steady"),
        MoodInfo(4, "☀️", "Good"),
        MoodInfo(5, "✨", "Radiant"),
    )

    fun of(value: Int): MoodInfo = all.firstOrNull { it.value == value } ?: all[2]
}

/**
 * Curated, desaturated editorial palette for subjects — distinct at a glance without visual glare.
 */
object SubjectPalette {
    val hexColors = listOf(
        "#A65D4C", // Muted Clay
        "#487368", // Eucalyptus Sage
        "#556B96", // Slate Blue
        "#9E7B47", // Warm Ochre
        "#7E5A7B", // Dusty Plum
        "#4B7A8C", // Fjord Teal
        "#687A4E", // Olive Lichen
        "#9C5E6B", // Rose Taupe
        "#756254", // Espresso Bark
        "#636296", // Muted Iris
        "#3F7873", // Pine Mist
        "#8F644C", // Sandstone
    )
}
