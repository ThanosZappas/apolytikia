package gr.apolytikia.domain

/** One hymn of a day. Position 0 is the main hymn. */
data class Hymn(
    val position: Int,
    val name: String,
    val toneLine: String,
    val text: String,
)
