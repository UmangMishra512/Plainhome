package com.plainhome.launcher.data

import java.util.Locale

/**
 * Pure sorting and filtering helpers for installed app names.
 */
object AppListFilter {

    fun <T> sortAlphabetically(
        items: List<T>,
        labelSelector: (T) -> String,
        tieBreakerSelector: (T) -> String
    ): List<T> {
        val locale = Locale.getDefault()
        return items.sortedWith(
            compareBy<T>(
                { labelSelector(it).lowercase(locale) },
                { tieBreakerSelector(it) }
            )
        )
    }

    fun <T> filterByQuery(
        items: List<T>,
        query: String,
        labelSelector: (T) -> String
    ): List<T> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return items
        return items.filter { labelSelector(it).contains(trimmed, ignoreCase = true) }
    }
}
