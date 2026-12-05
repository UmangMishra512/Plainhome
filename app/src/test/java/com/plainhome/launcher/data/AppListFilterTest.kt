package com.plainhome.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AppListFilterTest {

    private data class FakeApp(val name: String, val id: String)

    @Test
    fun sortsAlphabeticallyIgnoringCaseWithDeterministicTieBreaker() {
        val apps = listOf(
            FakeApp("youtube", "b"),
            FakeApp("Camera", "c"),
            FakeApp("camera", "a"),
            FakeApp("Browser", "d")
        )

        val sorted = AppListFilter.sortAlphabetically(
            items = apps,
            labelSelector = { it.name },
            tieBreakerSelector = { it.id }
        )

        assertEquals(listOf("Browser", "camera", "Camera", "youtube"), sorted.map { it.name })
        assertEquals(listOf("d", "a", "c", "b"), sorted.map { it.id })
    }

    @Test
    fun filtersCaseInsensitivelyAndReturnsAllForBlankQuery() {
        val apps = listOf(
            FakeApp("Camera", "1"),
            FakeApp("Instagram", "2"),
            FakeApp("Settings", "3")
        )

        assertEquals(apps, AppListFilter.filterByQuery(apps, "   ") { it.name })
        assertEquals(listOf("Instagram"), AppListFilter.filterByQuery(apps, "INSTA") { it.name }.map { it.name })
        assertEquals(emptyList<FakeApp>(), AppListFilter.filterByQuery(apps, "maps") { it.name })
    }
}
