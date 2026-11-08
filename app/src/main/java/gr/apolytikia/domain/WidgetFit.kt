package gr.apolytikia.domain

/** Text helpers for the home-screen widget. */
object WidgetFit {
    /** The "+N" badge for the hymns not shown, or null when there are none. */
    fun moreBadge(hymnCount: Int): String? = if (hymnCount > 1) "+${hymnCount - 1}" else null
}
