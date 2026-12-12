package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.Cells
import io.github.sagnikdas53.umbreon.data.HomeApp
import io.github.sagnikdas53.umbreon.data.HomeLayout
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import io.github.sagnikdas53.umbreon.data.WidgetEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HomeLayoutTest {

    private val a = "com.a/com.a.Main/0"
    private val b = "com.b/com.b.Main/0"

    @Test
    fun homeAppRoundTrips() {
        val app = HomeApp(a, 2, 3, 1)
        assertEquals(app, HomeApp.deserialize(app.serialize()))
        assertNull(HomeApp.deserialize("x,1,2,$a"))
        assertNull(HomeApp.deserialize("1,2,$a"))
    }

    @Test
    fun widgetEntryReadsOldAndNewFormats() {
        assertEquals(WidgetEntry(5, 120), WidgetEntry.deserialize("5:120"))
        val placed = WidgetEntry(5, 120, page = 1, x = 0, y = 2, w = 4, h = 2)
        assertEquals(placed, WidgetEntry.deserialize(placed.serialize()))
        assertFalse(WidgetEntry.deserialize("5:120")!!.placed)
    }

    @Test
    fun findSpotPrefersNearestFreeCell() {
        val taken = listOf(Cells(0, 1, 1, 1, 1))
        assertEquals(Cells(0, 0, 0, 1, 1), HomeLayout.findSpot(taken, 0, 1, 1, 4, 5))
        val near = HomeLayout.findSpot(taken, 0, 1, 1, 4, 5, nearX = 1, nearY = 1)!!
        assertEquals(1, (near.x - 1) * (near.x - 1) + (near.y - 1) * (near.y - 1))
        assertNull(HomeLayout.findSpot(emptyList(), 0, 5, 1, 4, 5))
    }

    @Test
    fun normalizeMovesOverlapsAndOutOfBoundsItems() {
        val settings = UmbreonSettings(
            homeColumns = 4,
            homeRows = 5,
            widgets = listOf(WidgetEntry(1, page = 0, x = 0, y = 0, w = 4, h = 2)),
            homeApps = listOf(HomeApp(a, 0, 1, 1), HomeApp(b, 0, 9, 9)),
        )
        val fixed = HomeLayout.normalize(settings)
        assertEquals(settings.widgets, fixed.widgets)
        val cells = fixed.homeApps.map { Cells(it.page, it.x, it.y, 1, 1) }
        for (c in cells) {
            assertTrue(HomeLayout.fits(c, 4, 5))
            assertFalse(c.overlaps(fixed.widgets[0].cells))
        }
        assertEquals(2, cells.toSet().size)
    }

    @Test
    fun normalizeDropsHiddenAppsAndClosesEmptyPages() {
        val settings = UmbreonSettings(
            hidden = setOf(a),
            homeApps = listOf(HomeApp(a, 0, 0, 0), HomeApp(b, 3, 0, 0)),
        )
        val fixed = HomeLayout.normalize(settings)
        assertEquals(listOf(HomeApp(b, 0, 0, 0)), fixed.homeApps)
        assertEquals(1, HomeLayout.pageCount(fixed))
    }

    @Test
    fun fullPageSpillsToANewPage() {
        val apps = (0 until 4).map { HomeApp("p$it/c/0", 0, it, 0) }
        val settings = UmbreonSettings(homeColumns = 4, homeRows = 3, homeApps = apps + HomeApp(a, 0, 0, 0),
            widgets = listOf(WidgetEntry(1, page = 0, x = 0, y = 1, w = 4, h = 2)))
        val fixed = HomeLayout.normalize(settings)
        assertEquals(1, fixed.homeApps.count { it.page == 1 })
    }
}
