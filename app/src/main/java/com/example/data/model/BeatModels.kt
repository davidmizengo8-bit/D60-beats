package com.example.data.model

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.abs
import kotlin.math.sin

const val ADMIN_EMAIL = "davidmizengo8@gmail.com"

object D60Options {
    val genres = listOf("All", "Trap", "Drill", "Afrobeats", "R&B", "Lo-Fi", "Boom Bap", "Amapiano", "Pop")
    val editableGenres = genres.filter { it != "All" }
    val moods = listOf("Dark", "Melodic", "Hard", "Chill", "Groovy", "Emotional", "Bouncy", "Cinematic")
    val keys = listOf(
        "C Min" to 36, "C# Min" to 37, "D Min" to 38, "D# Min" to 39,
        "E Min" to 40, "F Min" to 41, "F# Min" to 42, "G Min" to 43,
        "G# Min" to 44, "A Min" to 45, "A# Min" to 46, "B Min" to 47,
    )
}

enum class LicenseTier(
    val code: String,
    val displayName: String,
    val shortName: String,
    val fileFormats: String,
    val distributionCopies: String,
    val audioStreams: String,
    val musicVideos: String,
    val radioBroadcast: String,
    val commercialProfit: String,
    val exclusivity: String,
    val producerCredit: String,
    val isPaid: Boolean,
) {
    FREE(
        code = "FREE",
        displayName = "Free Non-Profit Download",
        shortName = "Free MP3",
        fileFormats = "Tagged WAV / MP3 Preview",
        distributionCopies = "Non-profit only",
        audioStreams = "Up to 5,000 non-monetized",
        musicVideos = "Not included",
        radioBroadcast = "Not included",
        commercialProfit = "No monetization allowed",
        exclusivity = "Non-exclusive",
        producerCredit = "Required: Prod. D60 Beats",
        isPaid = false,
    ),
    BASIC_MP3(
        code = "MP3",
        displayName = "Basic MP3 Lease",
        shortName = "MP3 Lease",
        fileFormats = "Untagged 320kbps MP3 + WAV",
        distributionCopies = "Up to 2,500 copies",
        audioStreams = "Up to 50,000 streams",
        musicVideos = "1 Music Video",
        radioBroadcast = "No paid radio",
        commercialProfit = "For-profit performances included",
        exclusivity = "Non-exclusive",
        producerCredit = "Required: Prod. D60 Beats",
        isPaid = true,
    ),
    WAV_LEASE(
        code = "WAV",
        displayName = "Studio WAV Lease",
        shortName = "WAV Lease",
        fileFormats = "24-bit Untagged WAV + MP3",
        distributionCopies = "Up to 10,000 copies",
        audioStreams = "Up to 500,000 streams",
        musicVideos = "2 Music Videos",
        radioBroadcast = "Up to 2 stations",
        commercialProfit = "Full streaming monetization",
        exclusivity = "Non-exclusive",
        producerCredit = "Required: Prod. D60 Beats",
        isPaid = true,
    ),
    TRACKOUT_STEMS(
        code = "STEMS",
        displayName = "Unlimited Trackout Stems",
        shortName = "Trackouts",
        fileFormats = "Separated Stems + 24-bit WAV + MP3",
        distributionCopies = "Unlimited copies",
        audioStreams = "Unlimited streams",
        musicVideos = "Unlimited Music Videos",
        radioBroadcast = "Unlimited broadcasting",
        commercialProfit = "Full commercial & sync eligible",
        exclusivity = "Non-exclusive",
        producerCredit = "Required: Prod. D60 Beats",
        isPaid = true,
    ),
    EXCLUSIVE(
        code = "EXCL",
        displayName = "Exclusive Rights Buyout",
        shortName = "Exclusive",
        fileFormats = "All Stems + Master WAV + Signed Transfer",
        distributionCopies = "Unlimited copies",
        audioStreams = "Unlimited streams",
        musicVideos = "Unlimited Music Videos",
        radioBroadcast = "Unlimited worldwide",
        commercialProfit = "100% ownership transfer",
        exclusivity = "Removed from D60 store upon sale",
        producerCredit = "Optional (50/50 publishing split)",
        isPaid = true,
    );

    companion object {
        fun fromCode(code: String?): LicenseTier =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: WAV_LEASE
    }
}

enum class BeatSynthPreset(val label: String) {
    TRAP_DARK("Trap 808"),
    DRILL_SLIDE("Drill Slide"),
    AFRO_GROOVE("Afro Groove"),
    RNB_VELVET("R&B Velvet"),
    LOFI_VINYL("Lo-Fi Vinyl"),
    BOOMBAP_RAW("Boom Bap");

    companion object {
        fun fromName(raw: String?): BeatSynthPreset =
            entries.firstOrNull { it.name == raw } ?: TRAP_DARK
    }
}

enum class BeatCoverArt(@DrawableRes val drawableRes: Int, val label: String) {
    TRAP_CITY(R.drawable.img_cover_trap, "Nocturnal City"),
    AFRO_GOLD(R.drawable.img_cover_afro, "Liquid Gold"),
    LOFI_VINYL(R.drawable.img_cover_lofi, "Analog Vinyl");

    companion object {
        fun fromName(raw: String?): BeatCoverArt =
            entries.firstOrNull { it.name == raw } ?: TRAP_CITY
    }
}

@Keep
@IgnoreExtraProperties
data class BeatDoc(
    @DocumentId val id: String = "",
    val title: String = "",
    val producer: String = "",
    val genre: String = "Trap",
    val mood: String = "Dark",
    val bpm: Int = 140,
    val musicalKey: String = "F Min",
    val rootMidi: Int = 41,
    val durationSeconds: Int = 180,
    val freeDrop: Boolean = false,
    val coverArtName: String = BeatCoverArt.TRAP_CITY.name,
    val tintHex: Long = 0x22E5A93B,
    val playsCount: String = "0",
    val releaseLabel: String = "",
    val featured: Boolean = false,
    val tags: List<String> = emptyList(),
    val description: String = "",
    val synthPresetName: String = BeatSynthPreset.TRAP_DARK.name,
    val waveformBars: List<Double> = emptyList(),
    val priceMp3: Double = 29.0,
    val priceWav: Double = 49.0,
    val priceStems: Double = 99.0,
    val priceExclusive: Double = 399.0,
    val audioUrl: String? = null,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class Beat(
    val id: String,
    val title: String,
    val producer: String,
    val genre: String,
    val mood: String,
    val bpm: Int,
    val musicalKey: String,
    val rootMidi: Int,
    val durationSeconds: Int,
    val freeDrop: Boolean,
    val coverArt: BeatCoverArt,
    val tintHex: Long,
    val playsCount: String,
    val releaseLabel: String,
    val featured: Boolean,
    val tags: List<String>,
    val description: String,
    val synthPreset: BeatSynthPreset,
    val waveformBars: List<Float>,
    val priceMp3: Double = 29.0,
    val priceWav: Double = 49.0,
    val priceStems: Double = 99.0,
    val priceExclusive: Double = 399.0,
    val audioUrl: String? = null,
    val createdBy: String = "",
    val createdAt: Timestamp? = null,
) {
    val isFree: Boolean get() = freeDrop
    val isFeatured: Boolean get() = featured

    fun priceForTier(tier: LicenseTier): Double = when (tier) {
        LicenseTier.FREE -> 0.0
        LicenseTier.BASIC_MP3 -> priceMp3
        LicenseTier.WAV_LEASE -> priceWav
        LicenseTier.TRACKOUT_STEMS -> priceStems
        LicenseTier.EXCLUSIVE -> priceExclusive
    }

    val startingPrice: Double
        get() = if (freeDrop) 0.0 else priceMp3
}

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "main",
    val heroBadge: String = "",
    val heroTitle: String = "",
    val heroSubtitle: String = "",
    val brandTagline: String = "",
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CartItemDoc(
    @DocumentId val id: String = "",
    val beatId: String = "",
    val beatTitle: String = "",
    val producer: String = "",
    val tierCode: String = LicenseTier.WAV_LEASE.code,
    val price: Double = 0.0,
    val bpm: Int = 140,
    val musicalKey: String = "F Min",
    val coverArtName: String = BeatCoverArt.TRAP_CITY.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class CartItem(
    val beatId: String,
    val beatTitle: String,
    val producer: String,
    val tier: LicenseTier,
    val price: Double,
    val bpm: Int,
    val musicalKey: String,
    val coverArt: BeatCoverArt,
    val addedAtMillis: Long,
)

@Keep
@IgnoreExtraProperties
data class LicenseRecordDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val licenseCode: String = "",
    val beatId: String = "",
    val beatTitle: String = "",
    val producer: String = "",
    val bpm: Int = 140,
    val musicalKey: String = "F Min",
    val tierCode: String = LicenseTier.FREE.code,
    val buyerArtistName: String = "",
    val buyerEmail: String = "",
    val paymentMethod: String = "",
    val pricePaid: Double = 0.0,
    val termsSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class LicenseRecord(
    val id: String,
    val licenseCode: String,
    val beatId: String,
    val beatTitle: String,
    val producer: String,
    val bpm: Int,
    val musicalKey: String,
    val tier: LicenseTier,
    val buyerArtistName: String,
    val buyerEmail: String,
    val paymentMethod: String,
    val pricePaid: Double,
    val purchasedAtMillis: Long,
    val localWavPath: String,
    val localCertPath: String,
    val termsSummary: String,
)

@Keep
@IgnoreExtraProperties
data class OrderRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val licenseCode: String = "",
    val beatId: String = "",
    val beatTitle: String = "",
    val tierCode: String = LicenseTier.WAV_LEASE.code,
    val buyerArtistName: String = "",
    val buyerEmail: String = "",
    val pricePaid: Double = 0.0,
    val paymentMethod: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

fun generateDeterministicWaveform(seedKey: String, bars: Int = 40): List<Double> {
    val seed = seedKey.hashCode().toDouble()
    return List(bars) { index ->
        val phase = index * 0.42 + (seed % 19.0) * 0.71
        val env = 0.45 + 0.55 * abs(sin(phase * 0.65))
        val detail = 0.22 * abs(sin(index * 1.73 + (seed % 11.0) * 0.89))
        val sectionDrop = if (index in 15..18 || index > bars - 4) 0.55 else 1.0
        val value = (env * 0.8 + detail).coerceIn(0.18, 1.0) * sectionDrop
        ((value * 100).toInt()) / 100.0
    }
}

fun formatPrice(amount: Double): String {
    if (amount <= 0.0) return "FREE"
    return if (amount % 1.0 == 0.0) {
        "$${amount.toInt()}"
    } else {
        "$${"%.2f".format(amount)}"
    }
}

fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return "%d:%02d".format(mins, secs)
}
