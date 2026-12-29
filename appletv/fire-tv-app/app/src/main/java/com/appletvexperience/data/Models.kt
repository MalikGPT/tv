package com.appletvexperience.data

/** Appearance settings, stored on this TV only. */
data class LocalSettings(
    val theme: String = "auto",            // auto | dark | light
    val wallpaper: String = "aerial-coast",
    val accent: String = "#0a84ff",
    val animationIntensity: Float = 0.7f,
)

/** A user-made folder. Each folder is shown as a tab under the home header. [color] indexes the folder palette. */
data class Folder(val id: String, val name: String, val color: Int = 0)

/** Icon styles an app can cycle through: "auto", its own "original" icon, an Apple-style glyph, or a coloured letter tile. */
val ICON_STYLES: List<String> = listOf("auto", "original") +
    listOf("Settings", "Finder", "Photos", "AppStore", "Safari", "Spotlight", "Calendar", "Calculator", "Clock", "Music", "Weather", "TV", "AirPlay", "Downloads").map { "glyph:$it" } +
    (0..7).map { "letter:$it" }
