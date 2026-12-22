package app.deference.embycl.domain.model

data class EmbyPerson(
    val name: String? = null,
    val role: String? = null,
    val kind: PersonKind = PersonKind.OTHER,
    val id: String? = null,
    val artwork: Artwork? = null,
)
