package io.github.sagnikdas53.umbreon

import io.github.sagnikdas53.umbreon.data.IconPacks
import io.github.sagnikdas53.umbreon.data.decodeMap
import io.github.sagnikdas53.umbreon.data.encodeMap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IconPacksTest {

    @Test
    fun `appfilter components parse, including short class names`() {
        assertEquals("com.a/com.a.Main", IconPacks.parseComponent("ComponentInfo{com.a/com.a.Main}"))
        assertEquals("com.a/com.a.Main", IconPacks.parseComponent("ComponentInfo{com.a/.Main}"))
        assertNull(IconPacks.parseComponent("ComponentInfo{}"))
        assertNull(IconPacks.parseComponent(":CALENDAR"))
    }

    @Test
    fun `overrides split into pack and drawable`() {
        assertEquals("pack.x" to "ic_maps", IconPacks.splitOverride("pack.x/ic_maps"))
        assertNull(IconPacks.splitOverride("nothing"))
    }

    @Test
    fun `string maps round trip and drop junk lines`() {
        val map = mapOf("com.a/com.a.Main/0" to "My App", "com.b/com.b.Main/0" to "pack/ic")
        assertEquals(map, decodeMap(encodeMap(map)))
        assertEquals(mapOf("k" to "v"), decodeMap("k\tv\nbroken\n\tempty"))
        assertEquals(emptyMap<String, String>(), decodeMap(null))
    }
}
