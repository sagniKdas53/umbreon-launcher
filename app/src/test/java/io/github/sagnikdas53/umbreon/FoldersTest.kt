package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.Folder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FoldersTest {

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
