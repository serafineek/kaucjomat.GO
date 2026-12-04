package com.kaucjomat.go.domain.model

/**
 * Filtry listy i pinezek kaucjomatów nad mapą.
 */
enum class MapFilter(val label: String) {
    ALL("Wszystkie"),
    WORKING("Tylko sprawne"),
    NOT_FULL("Niepełne (<80%)"),
    NEAREST("Najbliżej"),
}
