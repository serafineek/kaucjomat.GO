package com.kaucjomat.go.domain.model

/**
 * Typ zgłoszenia wysyłanego przez użytkownika dla kaucjomatu.
 */
enum class ReportType(
    val dbValue: String,
    val title: String,
    val description: String,
) {
    FULL(
        dbValue = "full",
        title = "Kosz pełny (100%)",
        description = "Automat nie przyjmuje już opakowań — wyślij alert do sklepu",
    ),
    FAULT(
        dbValue = "fault",
        title = "Awaria techniczna",
        description = "Usterka mechaniczna, zacięty podajnik lub brak paragonów",
    ),
}
