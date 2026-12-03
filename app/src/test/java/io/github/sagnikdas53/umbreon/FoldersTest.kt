package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.Folder
import io.github.sagnikdas53.umbreon.data.UmbreonSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoldersTest {

    @Test
    fun `folders off the dock are dropped and hidden apps leave folders`() {
        val settings = UmbreonSettings(
            favorites = listOf(Folder.dockId("on")),
            hidden = setOf("b"),
            folders = mapOf("on" to Folder("On", listOf("a", "b")), "off" to Folder("Off", listOf("c"))),
        ).withConsistentFolders()
        assertEquals(mapOf("on" to Folder("On", listOf("a"))), settings.folders)
    }

    @Test
    fun `folders round trip through json`() {
        val folders = mapOf(
            "a1" to Folder("Social", listOf("com.a/com.a.Main/0", "com.b/com.b.Main/0")),
            "b2" to Folder("Empty", emptyList()),
        )
        assertEquals(folders, Folder.decode(Folder.encode(folders)))
    }

    @Test
    fun `bad folder json is ignored`() {
        assertEquals(emptyMap<String, Folder>(), Folder.decode("not json"))
        assertEquals(emptyMap<String, Folder>(), Folder.decode(null))
        assertEquals("Folder", Folder.decode("""{"x":{"name":"","apps":["a","a"]}}""")["x"]?.name)
        assertEquals(listOf("a"), Folder.decode("""{"x":{"name":"","apps":["a","a"]}}""")["x"]?.apps)
    }

    @Test
    fun `dock ids mark folders`() {
        assertEquals("x", Folder.idOf(Folder.dockId("x")))
        assertNull(Folder.idOf("com.a/com.a.Main/0"))
    }
}
