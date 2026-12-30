// Nova Display: written by Artel Troyard (ArtelTroyard). Builds on Dream Displays by arnodoelinger; LGPL-3.0.
package com.dreamdisplays.platform.client.ui.kit

import com.dreamdisplays.platform.client.ui.GuiGraphicsCompat

/**
 * Tiny clip-art marks drawn pixel by pixel, readable at the menu's small text size: the COMING
 * SOON badge's tools and the sidebar's lock / in-development marks.
 */
enum class PixelIcon(private val rows: List<String>) {
    /** Hammer (head top left) and wrench (jaw top right), crossed: in development / COMING SOON. */
    TOOLS(
        listOf(
            "###.#.#",
            "###.###",
            "..#.#..",
            "...#...",
            "..#.#..",
            ".#...#.",
            "#.....#",
        ),
    ),

    /** A padlock: a setting the viewer can't change here, or the server-wide lockout. */
    LOCK(
        listOf(
            "..###..",
            ".#...#.",
            ".#...#.",
            "#######",
            "###.###",
            "###.###",
            "#######",
        ),
    ),

    /** A speaker with two sound waves: Nova Audio is installed. */
    SPEAKER(
        listOf(
            "..#..#.",
            ".##...#",
            "###.#.#",
            "###.#.#",
            "###.#.#",
            ".##...#",
            "..#..#.",
        ),
    ),
    ;

    /** Side length in pixels (every icon is square). */
    val size: Int get() = rows.size

    /** Draws the icon with its top-left corner at ([x], [y]) in [color]. */
    fun draw(g: GuiGraphicsCompat, x: Int, y: Int, color: Int) {
        for ((row, line) in rows.withIndex()) {
            for ((col, c) in line.withIndex()) {
                if (c == '#') g.fill(x + col, y + row, x + col + 1, y + row + 1, color)
            }
        }
    }
}
