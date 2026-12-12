package io.github.sagnikdas53.umbreon.data

import androidx.compose.runtime.Immutable

/** An app placed on a home page, one cell in size. [key] is a serialized [AppKey]. */
@Immutable
data class HomeApp(val key: String, val page: Int, val x: Int, val y: Int) {
    fun serialize(): String = "$page,$x,$y,$key"

    companion object {
        fun deserialize(value: String): HomeApp? {
            val parts = value.split(',', limit = 4)
            if (parts.size != 4) return null
            val page = parts[0].toIntOrNull() ?: return null
            val x = parts[1].toIntOrNull() ?: return null
            val y = parts[2].toIntOrNull() ?: return null
            if (page < 0 || x < 0 || y < 0 || AppKey.deserialize(parts[3]) == null) return null
            return HomeApp(parts[3], page, x, y)
        }
    }
}

/** A rectangle of cells on one page. */
@Immutable
data class Cells(val page: Int, val x: Int, val y: Int, val w: Int, val h: Int) {
    fun overlaps(other: Cells): Boolean =
        page == other.page && x < other.x + other.w && other.x < x + w && y < other.y + other.h && other.y < y + h
}

/**
 * Pure placement rules for the home grid, kept apart from Compose and preferences so they can be
 * unit tested. Every app is one cell; widgets span several. Nothing may overlap or leave the grid.
 */
object HomeLayout {

    const val MIN_COLUMNS = 3
    const val MAX_COLUMNS = 7
    const val MIN_ROWS = 3
    const val MAX_ROWS = 9

    /** Everything on [page], optionally leaving out the app or widget being moved. */
    fun occupied(
        settings: UmbreonSettings,
        page: Int,
        exceptApp: String? = null,
        exceptWidget: Int? = null,
    ): List<Cells> = buildList {
        for (app in settings.homeApps) {
            if (app.page == page && app.key != exceptApp) add(Cells(app.page, app.x, app.y, 1, 1))
        }
        for (widget in settings.widgets) {
            if (widget.placed && widget.page == page && widget.id != exceptWidget) add(widget.cells)
        }
    }

    fun fits(cells: Cells, columns: Int, rows: Int): Boolean =
        cells.x >= 0 && cells.y >= 0 && cells.w >= 1 && cells.h >= 1 &&
            cells.x + cells.w <= columns && cells.y + cells.h <= rows

    fun isFree(cells: Cells, taken: List<Cells>, columns: Int, rows: Int): Boolean =
        fits(cells, columns, rows) && taken.none { it.overlaps(cells) }

    /**
     * The free spot for a [w]x[h] item on [page] closest to ([nearX], [nearY]), or null when the
     * page has no room. With no preferred spot, the first free one reading left to right.
     */
    fun findSpot(
        taken: List<Cells>,
        page: Int,
        w: Int,
        h: Int,
        columns: Int,
        rows: Int,
        nearX: Int = 0,
        nearY: Int = 0,
    ): Cells? {
        var best: Cells? = null
        var bestDistance = Int.MAX_VALUE
        for (y in 0..rows - h) {
            for (x in 0..columns - w) {
                val candidate = Cells(page, x, y, w, h)
                if (!isFree(candidate, taken, columns, rows)) continue
                val dx = x - nearX
                val dy = y - nearY
                val distance = dx * dx + dy * dy
                if (distance < bestDistance) {
                    best = candidate
                    bestDistance = distance
                }
            }
        }
        return best
    }

    /** How many pages there are: at least one, and one past the last page anything is on. */
    fun pageCount(settings: UmbreonSettings): Int {
        val last = maxOf(
            settings.homeApps.maxOfOrNull { it.page } ?: 0,
            settings.widgets.filter { it.placed }.maxOfOrNull { it.page } ?: 0,
        )
        return last + 1
    }

    /**
     * Keeps the grid valid after any change: hidden apps leave home, anything pushed outside a
     * smaller grid or overlapping something else moves to the nearest free cell (on a new page if
     * its own is full), and empty pages in the middle close up.
     */
    fun normalize(settings: UmbreonSettings): UmbreonSettings {
        val columns = settings.homeColumns
        val rows = settings.homeRows
        val placed = mutableListOf<Cells>()
        val apps = mutableListOf<HomeApp>()
        val widgets = mutableListOf<WidgetEntry>()
        var spill = pageCount(settings)

        fun place(want: Cells): Cells {
            val clamped = want.copy(w = want.w.coerceIn(1, columns), h = want.h.coerceIn(1, rows))
            if (isFree(clamped, placed, columns, rows)) return clamped
            findSpot(placed, clamped.page, clamped.w, clamped.h, columns, rows, clamped.x, clamped.y)?.let { return it }
            while (true) {
                findSpot(placed, spill, clamped.w, clamped.h, columns, rows)?.let { return it }
                spill++
            }
        }

        // Widgets first: they are the hardest to fit, so they keep their spots when anything clashes.
        for (widget in settings.widgets) {
            if (!widget.placed) {
                widgets += widget
                continue
            }
            val cells = place(widget.cells)
            placed += cells
            widgets += widget.copy(page = cells.page, x = cells.x, y = cells.y, w = cells.w, h = cells.h)
        }
        val seen = HashSet<String>()
        for (app in settings.homeApps) {
            if (app.key in settings.hidden || !seen.add(app.key)) continue
            val cells = place(Cells(app.page, app.x, app.y, 1, 1))
            placed += cells
            apps += app.copy(page = cells.page, x = cells.x, y = cells.y)
        }

        // Close up empty pages, keeping the order of the rest.
        val used = (apps.map { it.page } + widgets.filter { it.placed }.map { it.page }).toSortedSet()
        val renumber = used.withIndex().associate { (index, page) -> page to index }
        val finalApps = apps.map { it.copy(page = renumber.getValue(it.page)) }
        val finalWidgets = widgets.map { if (it.placed) it.copy(page = renumber.getValue(it.page)) else it }

        return if (finalApps == settings.homeApps && finalWidgets == settings.widgets) settings
        else settings.copy(homeApps = finalApps, widgets = finalWidgets)
    }
}
