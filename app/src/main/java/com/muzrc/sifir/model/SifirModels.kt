package com.muzrc.sifir.model

enum class GeneratorMode {
    RANDOM,
    PASSPHRASE,
    PIN
}

enum class VaultCategory(val key: String) {
    BANK("bank"),
    EMAIL("email"),
    WORK("work"),
    WIFI("wifi"),
    OTHER("other")
}

enum class StrengthLevel {
    WEAK,
    FAIR,
    STRONG,
    VERY_STRONG
}

data class PasswordConfig(
    val mode: GeneratorMode = GeneratorMode.RANDOM,
    val length: Int = 16,
    val wordCount: Int = 4,
    val pinLength: Int = 6,
    val includeUpper: Boolean = true,
    val includeLower: Boolean = true,
    val includeDigits: Boolean = true,
    val includeSymbols: Boolean = true,
    val excludeAmbiguous: Boolean = true,
    val customSymbols: String = "!@#\$%^&*()-_=+?"
)

data class GeneratedPasswordResult(
    val password: String,
    val entropyBits: Double,
    val strength: StrengthLevel
)

data class VaultItem(
    val id: String,
    val title: String,
    val username: String = "",
    val password: String,
    val category: VaultCategory = VaultCategory.OTHER,
    val notes: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)
