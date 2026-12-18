/*
 * Copyright (C) 2025-2026 Flow | A-EDev
 *
 * This file is part of Flow (https://github.com/A-EDev/Flow).
 */

package io.github.aedev.flow.data.recommendation

object NeuroTopicCatalog {
    const val ICON_GAMING = "gaming"
    const val ICON_MUSIC = "music"
    const val ICON_TECHNOLOGY = "technology"
    const val ICON_ENTERTAINMENT = "entertainment"
    const val ICON_EDUCATION = "education"
    const val ICON_HEALTH = "health"
    const val ICON_LIFESTYLE = "lifestyle"
    const val ICON_CREATIVE = "creative"
    const val ICON_SCIENCE = "science"
    const val ICON_NEWS = "news"

    val TOPIC_CATEGORIES: List<TopicCategory> = listOf(
        TopicCategory("Movies", ICON_ENTERTAINMENT, listOf(
            "Action", "Drama", "Comedy", "Thriller", "Horror", "Romance",
            "Crime", "Adventure", "Family", "Documentary", "War", "Western"
        )),
        TopicCategory("Series", ICON_ENTERTAINMENT, listOf(
            "Drama", "Comedy", "Crime", "Mystery", "Historical", "Medical",
            "Police", "Political", "Romantic", "Sitcom"
        )),
        TopicCategory("Egyptian", ICON_ENTERTAINMENT, listOf(
            "Egyptian", "Arabic", "Egyptian comedy", "Egyptian drama",
            "Arabic comedy", "Arabic drama"
        )),
        TopicCategory("Foreign", ICON_ENTERTAINMENT, listOf(
            "Hollywood", "British", "French", "Turkish", "Indian", "Korean",
            "Spanish", "Italian", "German"
        )),
        TopicCategory("Classics", ICON_ENTERTAINMENT, listOf(
            "Classics", "Golden age", "Black and white", "Old films"
        ))

    )
}
