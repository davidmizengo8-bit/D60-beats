package com.example.data.firebase

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.audio.BeatSynthEngine
import com.example.data.audio.PlaybackState
import com.example.data.model.Beat
import com.example.data.model.BeatCoverArt
import com.example.data.model.BeatDoc
import com.example.data.model.BeatSynthPreset
import com.example.data.model.CartItem
import com.example.data.model.CartItemDoc
import com.example.data.model.LicenseRecord
import com.example.data.model.LicenseRecordDoc
import com.example.data.model.LicenseTier
import com.example.data.model.OrderRecord
import com.example.data.model.StoreConfig
import com.example.data.model.formatPrice
import com.example.data.model.generateDeterministicWaveform
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.random.Random

class D60FirestoreRepository(
    private val context: Context,
    private val db: FirebaseFirestore,
    private val synthEngine: BeatSynthEngine,
) {
    constructor(context: Context, synthEngine: BeatSynthEngine) : this(
        context = context.applicationContext,
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
        synthEngine = synthEngine,
    )

    private val auth = Firebase.auth

    val playbackState: StateFlow<PlaybackState> = synthEngine.playbackState

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun unwrapAndLogError(error: Throwable, op: OperationType, path: String, expectedUid: String): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        return firestoreError ?: error
    }

    // === REAL-TIME STREAMS ===

    fun observeBeats(): Flow<List<Beat>> = flow {
        val uid = requireUserId()
        val path = "beats"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val dto = doc.toObject(BeatDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        Beat(
                            id = doc.id,
                            title = dto.title,
                            producer = dto.producer,
                            genre = dto.genre,
                            mood = dto.mood,
                            bpm = dto.bpm,
                            musicalKey = dto.musicalKey,
                            rootMidi = dto.rootMidi,
                            durationSeconds = dto.durationSeconds,
                            freeDrop = dto.freeDrop,
                            coverArt = BeatCoverArt.fromName(dto.coverArtName),
                            tintHex = dto.tintHex,
                            playsCount = dto.playsCount,
                            releaseLabel = dto.releaseLabel,
                            featured = dto.featured,
                            tags = dto.tags,
                            description = dto.description,
                            synthPreset = BeatSynthPreset.fromName(dto.synthPresetName),
                            waveformBars = if (dto.waveformBars.isNotEmpty()) {
                                dto.waveformBars.map { it.toFloat().coerceIn(0.15f, 1.0f) }
                            } else {
                                generateDeterministicWaveform(dto.title).map { it.toFloat() }
                            },
                            priceMp3 = dto.priceMp3,
                            priceWav = dto.priceWav,
                            priceStems = dto.priceStems,
                            priceExclusive = dto.priceExclusive,
                            audioUrl = dto.audioUrl,
                            createdBy = dto.createdBy,
                            createdAt = dto.createdAt,
                        )
                    }
                }
                .catch { error -> throw unwrapAndLogError(error, OperationType.LIST, path, uid) },
        )
    }

    fun observeStoreConfig(): Flow<StoreConfig?> = flow {
        val uid = requireUserId()
        val path = "storeConfig/main"
        emitAll(
            db.collection("storeConfig").document("main")
                .snapshots()
                .map { doc ->
                    if (!doc.exists()) null
                    else doc.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> throw unwrapAndLogError(error, OperationType.GET, path, uid) },
        )
    }

    fun observeFavoriteIds(): Flow<Set<String>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/favorites"
        emitAll(
            db.collection("users").document(uid).collection("favorites")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error -> throw unwrapAndLogError(error, OperationType.LIST, path, uid) },
        )
    }

    fun observeCartItems(): Flow<List<CartItem>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val dto = doc.toObject(CartItemDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        CartItem(
                            beatId = dto.beatId.ifBlank { doc.id },
                            beatTitle = dto.beatTitle,
                            producer = dto.producer,
                            tier = LicenseTier.fromCode(dto.tierCode),
                            price = dto.price,
                            bpm = dto.bpm,
                            musicalKey = dto.musicalKey,
                            coverArt = BeatCoverArt.fromName(dto.coverArtName),
                            addedAtMillis = dto.updatedAt?.toDate()?.time ?: System.currentTimeMillis(),
                        )
                    }
                }
                .catch { error -> throw unwrapAndLogError(error, OperationType.LIST, path, uid) },
        )
    }

    fun observeLicenseRecords(): Flow<List<LicenseRecord>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/licenses"
        emitAll(
            db.collection("users").document(uid).collection("licenses")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        val dto = doc.toObject(LicenseRecordDoc::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?: return@mapNotNull null
                        val tier = LicenseTier.fromCode(dto.tierCode)
                        val safeTitle = dto.beatTitle.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")
                        val wavFile = File(context.filesDir, "beats/d60_${safeTitle}_${tier.code.lowercase(Locale.US)}.wav")
                        val certFile = File(context.filesDir, "licenses/${dto.licenseCode}.txt")
                        LicenseRecord(
                            id = doc.id,
                            licenseCode = dto.licenseCode,
                            beatId = dto.beatId,
                            beatTitle = dto.beatTitle,
                            producer = dto.producer,
                            bpm = dto.bpm,
                            musicalKey = dto.musicalKey,
                            tier = tier,
                            buyerArtistName = dto.buyerArtistName,
                            buyerEmail = dto.buyerEmail,
                            paymentMethod = dto.paymentMethod,
                            pricePaid = dto.pricePaid,
                            purchasedAtMillis = dto.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                            localWavPath = wavFile.absolutePath,
                            localCertPath = certFile.absolutePath,
                            termsSummary = dto.termsSummary,
                        )
                    }
                }
                .catch { error -> throw unwrapAndLogError(error, OperationType.LIST, path, uid) },
        )
    }

    fun observeAllOrders(): Flow<List<OrderRecord>> = flow {
        val uid = requireUserId()
        val path = "orders"
        emitAll(
            db.collection(path)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(OrderRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> throw unwrapAndLogError(error, OperationType.LIST, path, uid) },
        )
    }

    // === AUDIO PLAYBACK ===

    fun togglePlay(beat: Beat) = synthEngine.togglePlayPause(beat)
    fun pauseAudio() = synthEngine.pause()
    fun seekTo(progress: Float) = synthEngine.seekTo(progress)
    fun releaseAudio() = synthEngine.release()

    // === ADMIN MUTATIONS (Verified davidmizengo8@gmail.com only) ===

    suspend fun saveBeat(
        existingId: String?,
        title: String,
        producer: String,
        genre: String,
        mood: String,
        bpm: Int,
        musicalKey: String,
        rootMidi: Int,
        durationSeconds: Int,
        freeDrop: Boolean,
        coverArt: BeatCoverArt,
        synthPreset: BeatSynthPreset,
        releaseLabel: String,
        featured: Boolean,
        tags: List<String>,
        description: String,
        priceMp3: Double,
        priceWav: Double,
        priceStems: Double,
        priceExclusive: Double,
        audioUrl: String?,
    ): Result<Unit> {
        var docPath = "beats/${existingId ?: "new"}"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanProducer = producer.trim().ifBlank { "D60 Beats" }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 80) { "Title must be 1–80 characters." }
            require(bpm in 40..260) { "BPM must be between 40 and 260." }
            require(durationSeconds in 10..1800) { "Duration must be between 10 and 1800 seconds." }

            val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.take(8)
            val tint = if (freeDrop) 0x222DD49A else 0x26E5A93B
            val waveform = generateDeterministicWaveform(cleanTitle + bpm.toString())
            val cleanUrl = audioUrl?.trim()?.takeIf { it.isNotEmpty() }?.take(500)

            val docRef = if (existingId.isNullOrBlank()) {
                db.collection("beats").document()
            } else {
                db.collection("beats").document(existingId)
            }
            docPath = docRef.path

            val fields = mutableMapOf<String, Any?>(
                "title" to cleanTitle,
                "producer" to cleanProducer.take(60),
                "genre" to genre.take(40),
                "mood" to mood.take(40),
                "bpm" to bpm,
                "musicalKey" to musicalKey.take(20),
                "rootMidi" to rootMidi.coerceIn(24, 84),
                "durationSeconds" to durationSeconds,
                "freeDrop" to freeDrop,
                "coverArtName" to coverArt.name,
                "tintHex" to tint,
                "playsCount" to "0",
                "releaseLabel" to releaseLabel.trim().ifBlank { if (freeDrop) "FREE DROP" else "NEW DROP" }.take(40),
                "featured" to featured,
                "tags" to cleanTags,
                "description" to description.trim().take(600),
                "synthPresetName" to synthPreset.name,
                "waveformBars" to waveform,
                "priceMp3" to if (freeDrop) 0.0 else priceMp3.coerceIn(0.0, 100000.0),
                "priceWav" to if (freeDrop) 0.0 else priceWav.coerceIn(0.0, 100000.0),
                "priceStems" to if (freeDrop) 0.0 else priceStems.coerceIn(0.0, 100000.0),
                "priceExclusive" to if (freeDrop) 0.0 else priceExclusive.coerceIn(0.0, 1000000.0),
                "audioUrl" to cleanUrl,
                "updatedAt" to FieldValue.serverTimestamp(),
            )

            if (existingId.isNullOrBlank()) {
                fields["createdBy"] = uid
                fields["createdAt"] = FieldValue.serverTimestamp()
                docRef.set(fields.filterValues { it != null }).await()
            } else {
                // Partial update preserves immutable createdBy & createdAt
                docRef.update(fields.filterValues { it != null }).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteBeat(beatId: String): Result<Unit> {
        val docPath = "beats/$beatId"
        return try {
            requireUserId()
            require(beatId.isNotBlank()) { "Beat ID must not be blank." }
            db.collection("beats").document(beatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfig(
        heroBadge: String,
        heroTitle: String,
        heroSubtitle: String,
        brandTagline: String,
    ): Result<Unit> {
        val docPath = "storeConfig/main"
        return try {
            val uid = requireUserId()
            val cleanTitle = heroTitle.trim()
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 80) { "Hero title must be 1–80 characters." }

            val payload = mapOf(
                "heroBadge" to heroBadge.trim().take(40),
                "heroTitle" to cleanTitle,
                "heroSubtitle" to heroSubtitle.trim().take(200),
                "brandTagline" to brandTagline.trim().take(60),
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            db.collection("storeConfig").document("main").set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // === USER MUTATIONS ===

    suspend fun toggleFavorite(beatId: String, currentlyFavorite: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid/favorites/$beatId"
        return try {
            val ref = db.collection("users").document(uid).collection("favorites").document(beatId)
            if (currentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "beatId" to beatId,
                        "createdAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addToCart(beat: Beat, tier: LicenseTier): Result<Unit> {
        if (!tier.isPaid) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid/cart/${beat.id}"
        return try {
            val ref = db.collection("users").document(uid).collection("cart").document(beat.id)
            val existing = ref.get().await()
            if (existing.exists()) {
                ref.update(
                    mapOf(
                        "beatTitle" to beat.title.take(80),
                        "producer" to beat.producer.take(60),
                        "tierCode" to tier.code,
                        "price" to beat.priceForTier(tier),
                        "bpm" to beat.bpm,
                        "musicalKey" to beat.musicalKey.take(20),
                        "coverArtName" to beat.coverArt.name,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "beatId" to beat.id,
                        "beatTitle" to beat.title.take(80),
                        "producer" to beat.producer.take(60),
                        "tierCode" to tier.code,
                        "price" to beat.priceForTier(tier),
                        "bpm" to beat.bpm,
                        "musicalKey" to beat.musicalKey.take(20),
                        "coverArtName" to beat.coverArt.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFromCart(beatId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val docPath = "users/$uid/cart/$beatId"
        return try {
            db.collection("users").document(uid).collection("cart").document(beatId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun downloadFreeBeat(beat: Beat, artistName: String): Result<LicenseRecord> =
        issueLicenseAndFiles(
            beat = beat,
            tier = LicenseTier.FREE,
            buyerArtistName = artistName.ifBlank { auth.currentUser?.displayName ?: "Artist" },
            buyerEmail = auth.currentUser?.email ?: "artist@d60beats.studio",
            paymentMethod = "Free Download",
        )

    suspend fun checkoutCart(
        items: List<CartItem>,
        allBeats: List<Beat>,
        buyerArtistName: String,
        buyerEmail: String,
        paymentMethod: String,
    ): Result<List<LicenseRecord>> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        return try {
            val issued = mutableListOf<LicenseRecord>()
            for (item in items) {
                val beat = allBeats.find { it.id == item.beatId } ?: continue
                val rec = issueLicenseAndFiles(
                    beat = beat,
                    tier = item.tier,
                    buyerArtistName = buyerArtistName.ifBlank { auth.currentUser?.displayName ?: "Artist" },
                    buyerEmail = buyerEmail.ifBlank { auth.currentUser?.email ?: "artist@d60beats.studio" },
                    paymentMethod = paymentMethod,
                ).getOrThrow()
                issued.add(rec)
                db.collection("users").document(uid).collection("cart").document(item.beatId).delete().await()
            }
            Result.success(issued)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid/cart")
            Result.failure(e)
        }
    }

    private suspend fun issueLicenseAndFiles(
        beat: Beat,
        tier: LicenseTier,
        buyerArtistName: String,
        buyerEmail: String,
        paymentMethod: String,
    ): Result<LicenseRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val code = generateLicenseCode(tier)
        val docPath = "users/$uid/licenses/$code"
        return try {
            val now = System.currentTimeMillis()
            val safeTitle = beat.title.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_")
            val wavFile = File(context.filesDir, "beats/d60_${safeTitle}_${tier.code.lowercase(Locale.US)}.wav")
            val certFile = File(context.filesDir, "licenses/$code.txt")

            synthEngine.exportBeatToWav(beat, wavFile)

            val price = beat.priceForTier(tier)
            val terms = buildCertificateText(
                code = code,
                beat = beat,
                tier = tier,
                buyerName = buyerArtistName,
                buyerEmail = buyerEmail,
                paymentMethod = paymentMethod,
                price = price,
                issuedAtMillis = now,
            )

            withContext(Dispatchers.IO) {
                certFile.parentFile?.mkdirs()
                certFile.writeText(terms)
            }

            val licPayload = mapOf(
                "userId" to uid,
                "licenseCode" to code,
                "beatId" to beat.id,
                "beatTitle" to beat.title.take(80),
                "producer" to beat.producer.take(60),
                "bpm" to beat.bpm,
                "musicalKey" to beat.musicalKey.take(20),
                "tierCode" to tier.code,
                "buyerArtistName" to buyerArtistName.take(80),
                "buyerEmail" to buyerEmail.take(120),
                "paymentMethod" to paymentMethod.take(60),
                "pricePaid" to price,
                "termsSummary" to terms.take(4000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("users").document(uid).collection("licenses").document(code).set(licPayload).await()

            val orderPayload = mapOf(
                "userId" to uid,
                "licenseCode" to code,
                "beatId" to beat.id,
                "beatTitle" to beat.title.take(80),
                "tierCode" to tier.code,
                "buyerArtistName" to buyerArtistName.take(80),
                "buyerEmail" to buyerEmail.take(120),
                "pricePaid" to price,
                "paymentMethod" to paymentMethod.take(60),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            db.collection("orders").document(code).set(orderPayload).await()

            Result.success(
                LicenseRecord(
                    id = code,
                    licenseCode = code,
                    beatId = beat.id,
                    beatTitle = beat.title,
                    producer = beat.producer,
                    bpm = beat.bpm,
                    musicalKey = beat.musicalKey,
                    tier = tier,
                    buyerArtistName = buyerArtistName,
                    buyerEmail = buyerEmail,
                    paymentMethod = paymentMethod,
                    pricePaid = price,
                    purchasedAtMillis = now,
                    localWavPath = wavFile.absolutePath,
                    localCertPath = certFile.absolutePath,
                    termsSummary = terms,
                ),
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun ensureLocalFilesForRecord(record: LicenseRecord, beat: Beat?): LicenseRecord {
        val wavFile = File(record.localWavPath)
        val certFile = File(record.localCertPath)
        if (!wavFile.exists() && beat != null) {
            synthEngine.exportBeatToWav(beat, wavFile)
        }
        if (!certFile.exists()) {
            withContext(Dispatchers.IO) {
                certFile.parentFile?.mkdirs()
                certFile.writeText(record.termsSummary)
            }
        }
        return record
    }

    fun shareFile(filePath: String, mimeType: String, chooserTitle: String): Boolean {
        val file = File(filePath)
        if (!file.exists()) return false
        return try {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun generateLicenseCode(tier: LicenseTier): String {
        val year = SimpleDateFormat("yyyy", Locale.US).format(Date())
        val suffix = Random.nextInt(1000, 9999)
        val ts = (System.currentTimeMillis() % 10000).toString().padStart(4, '0')
        return "D60-${tier.code}-$year-$suffix$ts"
    }

    private fun buildCertificateText(
        code: String,
        beat: Beat,
        tier: LicenseTier,
        buyerName: String,
        buyerEmail: String,
        paymentMethod: String,
        price: Double,
        issuedAtMillis: Long,
    ): String {
        val formattedDate = SimpleDateFormat("MMM dd, yyyy • HH:mm", Locale.US).format(Date(issuedAtMillis))
        return buildString {
            appendLine("========================================")
            appendLine("      D60 BEATS LICENSE AGREEMENT")
            appendLine("========================================")
            appendLine("Certificate ID : $code")
            appendLine("Issued Date    : $formattedDate")
            appendLine("Licensee       : $buyerName")
            appendLine("Email          : $buyerEmail")
            appendLine("Payment Method : $paymentMethod")
            appendLine("Amount         : ${formatPrice(price)} (Demo Record)")
            appendLine("----------------------------------------")
            appendLine("MASTER COMPOSITION")
            appendLine("Track Title    : ${beat.title}")
            appendLine("Producer       : ${beat.producer}")
            appendLine("Genre / Mood   : ${beat.genre} / ${beat.mood}")
            appendLine("Tempo / Key    : ${beat.bpm} BPM • ${beat.musicalKey}")
            appendLine("----------------------------------------")
            appendLine("GRANTED RIGHTS — ${tier.displayName.uppercase(Locale.US)}")
            appendLine("• Delivered Files : ${tier.fileFormats}")
            appendLine("• Copies Sold     : ${tier.distributionCopies}")
            appendLine("• Audio Streams   : ${tier.audioStreams}")
            appendLine("• Music Videos    : ${tier.musicVideos}")
            appendLine("• Radio Rights    : ${tier.radioBroadcast}")
            appendLine("• Commercial Use  : ${tier.commercialProfit}")
            appendLine("• Exclusivity     : ${tier.exclusivity}")
            appendLine("• Credit Clause   : ${tier.producerCredit}")
            appendLine("----------------------------------------")
            appendLine("Issued by D60 Beats Admin Catalog.")
            appendLine("========================================")
        }
    }
}
