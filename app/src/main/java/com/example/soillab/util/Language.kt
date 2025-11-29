package com.example.soillab.util

enum class Language(val code: String, val displayName: String) {
    ENGLISH("en", "English"),
    ARABIC("ar", "العربية");

    companion object {
        fun getByCode(code: String): Language = entries.find { it.code == code } ?: ENGLISH
    }
}
