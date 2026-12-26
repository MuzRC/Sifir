package com.muzrc.sifir.crypto

import com.muzrc.sifir.model.GeneratedPasswordResult
import com.muzrc.sifir.model.GeneratorMode
import com.muzrc.sifir.model.PasswordConfig
import com.muzrc.sifir.model.StrengthLevel
import java.security.SecureRandom
import kotlin.math.log2

object PasswordGenerator {

    private val secureRandom = SecureRandom()

    private const val UPPER = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    private const val LOWER = "abcdefghijklmnopqrstuvwxyz"
    private const val DIGITS = "0123456789"
    private const val AMBIGUOUS = "lI1O0"

    private val wordList = listOf(
        "Kopi", "Bukit", "Hujan", "Angin", "Awan", "Batu", "Laut", "Sinar",
        "Pantai", "Bulan", "Bintang", "Rimba", "Sungai", "Tebing", "Lembah", "Gema",
        "Kabus", "Ombak", "Bayu", "Ranting", "Daun", "Bunga", "Madu", "Garam",
        "Kaca", "Besi", "Perak", "Nilam", "Emas", "Teras", "Zirah", "Kunci",
        "Pintu", "Menara", "Jambatan", "Lampu", "Cahaya", "Api", "Bara", "Kilat",
        "Guruh", "Pelangi", "Pagi", "Senja", "Malam", "Subuh", "Fajar", "Embun",
        "Helang", "Harimau", "Rusa", "Kijang", "Paus", "Penyu", "Nuri", "Enggang",
        "Tanjung", "Pulau", "Teluk", "Muara", "Jeram", "Gua", "Puncak", "Cerun",
        "Kompas", "Peta", "Layar", "Sauh", "Dayung", "Perahu", "Kapal", "Rakit",
        "Sifir", "Kod", "Peti", "Kubah", "Benteng", "Kubur", "Kota", "Laman",
        "Sawah", "Kebun", "Ladang", "Dusun", "Taman", "Kolam", "Telaga", "Perigi",
        "Gading", "Zamrud", "Delima", "Permata", "Kristal", "Mutiara", "Karang", "Pasir"
    )

    fun generate(config: PasswordConfig): GeneratedPasswordResult {
        return when (config.mode) {
            GeneratorMode.RANDOM -> generateRandom(config)
            GeneratorMode.PASSPHRASE -> generatePassphrase(config)
            GeneratorMode.PIN -> generatePin(config)
        }
    }

    private fun generateRandom(config: PasswordConfig): GeneratedPasswordResult {
        val filter: (String) -> String = { source ->
            if (config.excludeAmbiguous) source.filterNot { it in AMBIGUOUS } else source
        }

        val pools = mutableListOf<String>()
        if (config.includeUpper) pools.add(filter(UPPER))
        if (config.includeLower) pools.add(filter(LOWER))
        if (config.includeDigits) pools.add(filter(DIGITS))
        if (config.includeSymbols && config.customSymbols.isNotEmpty()) {
            pools.add(config.customSymbols)
        }

        // Pastikan sentiasa ada sekurang-kurangnya satu kolam aksara
        if (pools.isEmpty()) {
            pools.add(filter(LOWER))
        }

        val combinedPool = pools.joinToString("").toCharArray().distinct().joinToString("")
        val targetLength = config.length.coerceIn(8, 64)
        val chars = CharArray(targetLength)

        var idx = 0
        // Jamin sekurang-kurangnya 1 aksara daripada setiap kategori aktif
        for (pool in pools) {
            if (idx < targetLength && pool.isNotEmpty()) {
                chars[idx++] = pool[secureRandom.nextInt(pool.length)]
            }
        }
        while (idx < targetLength) {
            chars[idx++] = combinedPool[secureRandom.nextInt(combinedPool.length)]
        }

        // Fisher-Yates shuffle dengan CSPRNG
        for (i in chars.lastIndex downTo 1) {
            val j = secureRandom.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }

        val password = String(chars)
        val entropy = targetLength * log2(combinedPool.length.coerceAtLeast(2).toDouble())
        return GeneratedPasswordResult(
            password = password,
            entropyBits = entropy,
            strength = classifyStrength(entropy)
        )
    }

    private fun generatePassphrase(config: PasswordConfig): GeneratedPasswordResult {
        val count = config.wordCount.coerceIn(3, 8)
        val picked = List(count) { wordList[secureRandom.nextInt(wordList.size)] }
        val suffixNum = 10 + secureRandom.nextInt(90)
        val phrase = picked.joinToString("-") + "-$suffixNum"
        val entropy = count * log2(wordList.size.toDouble()) + log2(90.0)
        return GeneratedPasswordResult(
            password = phrase,
            entropyBits = entropy,
            strength = classifyStrength(entropy)
        )
    }

    private fun generatePin(config: PasswordConfig): GeneratedPasswordResult {
        val length = config.pinLength.coerceIn(4, 12)
        val pin = buildString(length) {
            repeat(length) {
                append(DIGITS[secureRandom.nextInt(DIGITS.length)])
            }
        }
        val entropy = length * log2(10.0)
        return GeneratedPasswordResult(
            password = pin,
            entropyBits = entropy,
            strength = classifyStrength(entropy)
        )
    }

    private fun classifyStrength(bits: Double): StrengthLevel = when {
        bits < 40.0 -> StrengthLevel.WEAK
        bits < 65.0 -> StrengthLevel.FAIR
        bits < 90.0 -> StrengthLevel.STRONG
        else -> StrengthLevel.VERY_STRONG
    }
}
