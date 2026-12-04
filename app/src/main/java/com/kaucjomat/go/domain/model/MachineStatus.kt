package com.kaucjomat.go.domain.model

/**
 * Status operacyjny kaucjomatu spójny z typem enum `machine_status` w bazie Supabase.
 */
enum class MachineStatus(
    val dbValue: String,
    val label: String,
) {
    WORKING("working", "Działa"),
    ALMOST_FULL("almost", "Prawie pełny"),
    FULL("full", "Pełny (100%)"),
    FAULT("fault", "Awaria"),
    ;

    companion object {
        fun fromDbValue(value: String): MachineStatus =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: WORKING
    }
}
