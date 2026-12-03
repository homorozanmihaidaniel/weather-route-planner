package com.example.myapplication.domain.entities

data class AutobuzLive(
    val vehicleId: String,
    val linie: String,
    val latitudine: Double,
    val longitudine: Double,
    val culoareHex: String,
    val vitezaKmh: Double? = null,
    val directieGrade: Double? = null,
    val destinatie: String? = null,
    val timestampUtc: String? = null,
    val sursaPozitie: String? = null,
    val statieCurenta: String? = null,
    val intarziereSecunde: Int? = null
)
