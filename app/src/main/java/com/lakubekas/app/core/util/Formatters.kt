package com.lakubekas.app.core.util

import java.util.Locale
import kotlin.math.abs

object Formatters {

    /** 1250000 -> "Rp1.250.000" (SRS 6.4, NFR-QA-06: Rupiah bulat tanpa desimal). */
    fun rupiah(amount: Long): String {
        val grouped = abs(amount).toString().reversed().chunked(3).joinToString(".").reversed()
        return (if (amount < 0) "-Rp" else "Rp") + grouped
    }

    /** Mengambil angka saja dari input harga: "Rp1.250.000" -> 1250000. Null bila kosong. */
    fun parsePrice(input: String): Long? = input.filter { it.isDigit() }.take(12).toLongOrNull()

    /** Untuk kolom harga: hanya digit, maksimal 12 digit. */
    fun digitsOnly(input: String): String = input.filter { it.isDigit() }.take(12)

    /** "Raka Pratama" -> "RP" untuk avatar inisial. */
    fun initials(name: String): String =
        name.trim()
            .split(Regex("\\s+"))
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
            .ifEmpty { "?" }

    private val ACRONYMS = setOf("DKI", "DI")

    /**
     * Nama wilayah dari API (huruf kapital) menjadi lebih rapi:
     * "KABUPATEN SLEMAN" -> "Kab. Sleman", "KOTA YOGYAKARTA" -> "Kota Yogyakarta", "DKI JAKARTA" -> "DKI Jakarta".
     */
    fun regionName(raw: String): String {
        val words = raw.trim().split(Regex("\\s+")).map { word ->
            if (word.uppercase(Locale.ROOT) in ACRONYMS) word.uppercase(Locale.ROOT)
            else word.lowercase(Locale.ROOT).replaceFirstChar { it.titlecase(Locale.ROOT) }
        }
        val joined = words.joinToString(" ")
        return if (joined.startsWith("Kabupaten ")) "Kab. " + joined.removePrefix("Kabupaten ") else joined
    }

    /** 4.5 -> "4,5"; 0 -> "0" */
    fun rating(value: Double): String =
        if (value == 0.0) "0" else String.format(Locale("id", "ID"), "%.1f", value)

    /** Ukuran file: 20480 -> "20 KB" */
    fun fileSize(bytes: Long): String = when {
        bytes >= 1_048_576 -> String.format(Locale("id", "ID"), "%.1f MB", bytes / 1_048_576.0)
        else -> "${(bytes / 1024).coerceAtLeast(1)} KB"
    }
}
