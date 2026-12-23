package com.goreecloud.litebrowser.core

/**
 * Finds the square or rounded tile an icon is drawn on, so it can fill its place on screen.
 * Circles, clouds, letters and other loose shapes have no tile and are shown whole on a plain background.
 */
object TileShape {
    data class Box(val left: Int, val top: Int, val right: Int, val bottom: Int) { val width get() = right - left + 1; val height get() = bottom - top + 1 }

    /**
     * Looks inward from each side at a quarter, half and three quarters of the way along. A tile starts at the same depth
     * on all three; a circle doesn't. A clear margin of up to a fifth is fine, and specks outside the tile are ignored.
     */
    fun find(width: Int, height: Int, alpha: (x: Int, y: Int) -> Int): Box? {
        if (width < 16 || height < 16) return null
        fun depth(length: Int, across: Int, at: (along: Int, across: Int) -> Int): Int? {
            val found = listOf(1, 2, 3).map { q -> (0..length / 5).firstOrNull { at(it, across * q / 4) > SOLID } ?: return null }
            return found.max().takeIf { it - found.min() <= maxOf(1, length * 3 / 200) }
        }
        val left = depth(width, height) { a, b -> alpha(a, b) } ?: return null
        val right = depth(width, height) { a, b -> alpha(width - 1 - a, b) } ?: return null
        val top = depth(height, width) { a, b -> alpha(b, a) } ?: return null
        val bottom = depth(height, width) { a, b -> alpha(b, height - 1 - a) } ?: return null
        return Box(left, top, width - 1 - right, height - 1 - bottom)
    }

    private const val SOLID = 250
}
