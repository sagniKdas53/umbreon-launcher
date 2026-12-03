package io.github.sagnikdas53.umbreon

import android.app.Notification
import io.github.sagnikdas53.umbreon.system.Badges
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BadgesTest {

    private fun item(app: String, flags: Int = 0, number: Int = 0, time: Long = 0, key: String = "$app$time") =
        Badges.Item(app, flags, number, time, key, "t$time", "")

    @Test
    fun `counts skip ongoing and summaries and honour numbers`() {
        val grouped = Badges.groupItems(
            listOf(
                item("mail/0", number = 3, time = 1),
                item("mail/0", time = 2),
                item("mail/0", flags = Notification.FLAG_GROUP_SUMMARY, time = 3),
                item("music/0", flags = Notification.FLAG_ONGOING_EVENT),
            )
        )
        assertEquals(4, grouped["mail/0"]?.count)
        assertEquals(listOf("t2", "t1"), grouped["mail/0"]?.previews?.map { it.title })
        assertNull(grouped["music/0"])
    }
}
