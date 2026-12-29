package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.PlaybackState
import com.example.data.firebase.D60FirestoreRepository
import com.example.data.model.Beat
import com.example.data.model.BeatCoverArt
import com.example.data.model.BeatSynthPreset
import com.example.data.model.CartItem
import com.example.data.model.LicenseRecord
import com.example.data.model.LicenseTier
import com.example.data.model.OrderRecord
import com.example.data.model.StoreConfig
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class AppTab(val label: String) {
    DISCOVER("Discover"),
    CATALOG("Catalog"),
    LICENSES("Licenses"),
    VAULT("Vault"),
    ADMIN("Admin"),
}

enum class PriceFilter(val label: String) {
    ALL("All"),
    FREE("Free"),
    PAID("Paid"),
}

enum class SortOption(val label: String) {
    TRENDING("Newest"),
    BPM_LOW("BPM ↑"),
    BPM_HIGH("BPM ↓"),
    PRICE_LOW("Price ↑"),
}

enum class VaultSection(val label: String) {
    DOWNLOADS("Downloads & Licenses"),
    SAVED("Saved Beats"),
}

data class D60UiState(
    val userEmail: String = "",
    val userDisplayName: String = "",
    val isAdmin: Boolean = false,
    val activeTab: AppTab = AppTab.DISCOVER,
    val beats: List<Beat> = emptyList(),
    val storeConfig: StoreConfig? = null,
    val favoriteIds: Set<String> = emptySet(),
    val cartItems: List<CartItem> = emptyList(),
    val licenseRecords: List<LicenseRecord> = emptyList(),
    val allOrders: List<OrderRecord> = emptyList(),
    val playbackState: PlaybackState = PlaybackState(),
    val isLoading: Boolean = true,
    val errorBanner: String? = null,
    val searchQuery: String = "",
    val selectedGenre: String = "All",
    val priceFilter: PriceFilter = PriceFilter.ALL,
    val sortOption: SortOption = SortOption.TRENDING,
    val vaultSection: VaultSection = VaultSection.DOWNLOADS,
    val selectedBeatForSheet: Beat? = null,
    val selectedTierForSheet: LicenseTier = LicenseTier.WAV_LEASE,
    val showCartSheet: Boolean = false,
    val showCheckoutSheet: Boolean = false,
    val activeCertificate: LicenseRecord? = null,
    val showBeatEditorSheet: Boolean = false,
    val editingBeat: Beat? = null,
    val showStoreConfigSheet: Boolean = false,
    val beatPendingDelete: Beat? = null,
    val isProcessingAction: Boolean = false,
    val statusMessage: String? = null,
    val buyerArtistName: String = "",
    val buyerEmail: String = "",
    val selectedPaymentMethod: String = "Visa •••• 4242 (Demo)",
    val acceptedTerms: Boolean = true,
) {
    val cartTotal: Double get() = cartItems.sumOf { it.price }
    val freeBeats: List<Beat> get() = beats.filter { it.isFree }
    val paidBeats: List<Beat> get() = beats.filter { !it.isFree }
    val featuredBeat: Beat? get() = beats.firstOrNull { it.featured } ?: beats.firstOrNull()
    val downloadedBeatIds: Set<String> get() = licenseRecords.map { it.beatId }.toSet()
    val licensedPaidBeatIds: Set<String> get() = licenseRecords.filter { it.tier.isPaid }.map { it.beatId }.toSet()
    val playingBeat: Beat? get() = playbackState.beatId?.let { id -> beats.find { it.id == id } }
    val totalRevenue: Double get() = allOrders.sumOf { it.pricePaid }

    val filteredCatalog: List<Beat>
        get() {
            val q = searchQuery.trim().lowercase()
            val base = beats.filter { beat ->
                val matchesGenre = selectedGenre == "All" || beat.genre.equals(selectedGenre, ignoreCase = true)
                val matchesPrice = when (priceFilter) {
                    PriceFilter.ALL -> true
                    PriceFilter.FREE -> beat.isFree
                    PriceFilter.PAID -> !beat.isFree
                }
                val matchesQuery = q.isEmpty() ||
                    beat.title.lowercase().contains(q) ||
                    beat.genre.lowercase().contains(q) ||
                    beat.mood.lowercase().contains(q) ||
                    beat.musicalKey.lowercase().contains(q) ||
                    beat.producer.lowercase().contains(q) ||
                    beat.bpm.toString().contains(q) ||
                    beat.tags.any { it.lowercase().contains(q) }
                matchesGenre && matchesPrice && matchesQuery
            }
            return when (sortOption) {
                SortOption.TRENDING -> base
                SortOption.BPM_LOW -> base.sortedBy { it.bpm }
                SortOption.BPM_HIGH -> base.sortedByDescending { it.bpm }
                SortOption.PRICE_LOW -> base.sortedBy { it.startingPrice }
            }
        }
}

private data class LocalControls(
    val activeTab: AppTab = AppTab.DISCOVER,
    val searchQuery: String = "",
    val selectedGenre: String = "All",
    val priceFilter: PriceFilter = PriceFilter.ALL,
    val sortOption: SortOption = SortOption.TRENDING,
    val vaultSection: VaultSection = VaultSection.DOWNLOADS,
    val selectedBeatForSheet: Beat? = null,
    val selectedTierForSheet: LicenseTier = LicenseTier.WAV_LEASE,
    val showCartSheet: Boolean = false,
    val showCheckoutSheet: Boolean = false,
    val activeCertificate: LicenseRecord? = null,
    val showBeatEditorSheet: Boolean = false,
    val editingBeat: Beat? = null,
    val showStoreConfigSheet: Boolean = false,
    val beatPendingDelete: Beat? = null,
    val isProcessingAction: Boolean = false,
    val statusMessage: String? = null,
    val errorBanner: String? = null,
    val buyerArtistName: String = "",
    val buyerEmail: String = "",
    val selectedPaymentMethod: String = "Visa •••• 4242 (Demo)",
    val acceptedTerms: Boolean = true,
)

class D60ViewModel(
    private val repository: D60FirestoreRepository,
    private val userEmail: String,
    private val userDisplayName: String,
    private val isAdmin: Boolean,
) : ViewModel() {

    private val controls = MutableStateFlow(
        LocalControls(
            buyerArtistName = userDisplayName,
            buyerEmail = userEmail,
        ),
    )

    private fun <T> safeFlow(flow: kotlinx.coroutines.flow.Flow<T>, fallback: T): kotlinx.coroutines.flow.Flow<T> =
        flow.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            controls.update { it.copy(errorBanner = root.message ?: "Unable to sync with D60 cloud database.") }
            emit(fallback)
        }

    private val ordersFlow = if (isAdmin) {
        safeFlow(repository.observeAllOrders(), emptyList())
    } else {
        flowOf(emptyList())
    }

    private val baseDataFlow = combine(
        safeFlow(repository.observeBeats(), emptyList()),
        safeFlow(repository.observeStoreConfig(), null),
        safeFlow(repository.observeFavoriteIds(), emptySet()),
        safeFlow(repository.observeCartItems(), emptyList()),
        safeFlow(repository.observeLicenseRecords(), emptyList()),
    ) { beats, storeConfig, favs, cart, records ->
        CloudSnapshot(beats, storeConfig, favs, cart, records)
    }

    private data class CloudSnapshot(
        val beats: List<Beat>,
        val storeConfig: StoreConfig?,
        val favoriteIds: Set<String>,
        val cartItems: List<CartItem>,
        val licenseRecords: List<LicenseRecord>,
    )

    val uiState: StateFlow<D60UiState> = combine(
        controls,
        baseDataFlow,
        ordersFlow,
        repository.playbackState,
    ) { ctrl, cloud, orders, playback ->
        D60UiState(
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            isAdmin = isAdmin,
            activeTab = ctrl.activeTab,
            beats = cloud.beats,
            storeConfig = cloud.storeConfig,
            favoriteIds = cloud.favoriteIds,
            cartItems = cloud.cartItems,
            licenseRecords = cloud.licenseRecords,
            allOrders = orders,
            playbackState = playback,
            isLoading = false,
            errorBanner = ctrl.errorBanner,
            searchQuery = ctrl.searchQuery,
            selectedGenre = ctrl.selectedGenre,
            priceFilter = ctrl.priceFilter,
            sortOption = ctrl.sortOption,
            vaultSection = ctrl.vaultSection,
            selectedBeatForSheet = ctrl.selectedBeatForSheet,
            selectedTierForSheet = ctrl.selectedTierForSheet,
            showCartSheet = ctrl.showCartSheet,
            showCheckoutSheet = ctrl.showCheckoutSheet,
            activeCertificate = ctrl.activeCertificate,
            showBeatEditorSheet = ctrl.showBeatEditorSheet,
            editingBeat = ctrl.editingBeat,
            showStoreConfigSheet = ctrl.showStoreConfigSheet,
            beatPendingDelete = ctrl.beatPendingDelete,
            isProcessingAction = ctrl.isProcessingAction,
            statusMessage = ctrl.statusMessage,
            buyerArtistName = ctrl.buyerArtistName,
            buyerEmail = ctrl.buyerEmail,
            selectedPaymentMethod = ctrl.selectedPaymentMethod,
            acceptedTerms = ctrl.acceptedTerms,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = D60UiState(
            userEmail = userEmail,
            userDisplayName = userDisplayName,
            isAdmin = isAdmin,
            isLoading = true,
            buyerArtistName = userDisplayName,
            buyerEmail = userEmail,
        ),
    )

    // === NAVIGATION & FILTERS ===

    fun selectTab(tab: AppTab) = controls.update { it.copy(activeTab = tab) }

    fun navigateToCatalog(priceFilter: PriceFilter = PriceFilter.ALL, genre: String = "All") {
        controls.update {
            it.copy(
                activeTab = AppTab.CATALOG,
                priceFilter = priceFilter,
                selectedGenre = genre,
            )
        }
    }

    fun updateSearchQuery(query: String) = controls.update { it.copy(searchQuery = query) }
    fun selectGenre(genre: String) = controls.update { it.copy(selectedGenre = genre) }
    fun selectPriceFilter(filter: PriceFilter) = controls.update { it.copy(priceFilter = filter) }
    fun selectSortOption(sort: SortOption) = controls.update { it.copy(sortOption = sort) }
    fun selectVaultSection(section: VaultSection) = controls.update { it.copy(vaultSection = section) }
    fun dismissErrorBanner() = controls.update { it.copy(errorBanner = null) }
    fun clearStatusMessage() = controls.update { it.copy(statusMessage = null) }

    // === PLAYBACK ===

    fun togglePlay(beat: Beat) = repository.togglePlay(beat)
    fun seekAudio(progress: Float) = repository.seekTo(progress)

    fun skipNextBeat() {
        val currentId = uiState.value.playbackState.beatId ?: return
        val list = uiState.value.beats
        if (list.isEmpty()) return
        val idx = list.indexOfFirst { it.id == currentId }
        if (idx >= 0) {
            repository.togglePlay(list[(idx + 1) % list.size])
        }
    }

    // === ADMIN STUDIO ACTIONS ===

    fun openNewBeatEditor() {
        if (!isAdmin) return
        controls.update { it.copy(editingBeat = null, showBeatEditorSheet = true) }
    }

    fun openEditBeatEditor(beat: Beat) {
        if (!isAdmin) return
        controls.update { it.copy(editingBeat = beat, showBeatEditorSheet = true) }
    }

    fun closeBeatEditor() = controls.update { it.copy(showBeatEditorSheet = false, editingBeat = null) }

    fun openStoreConfigEditor() {
        if (!isAdmin) return
        controls.update { it.copy(showStoreConfigSheet = true) }
    }

    fun closeStoreConfigEditor() = controls.update { it.copy(showStoreConfigSheet = false) }

    fun requestDeleteBeat(beat: Beat) {
        if (!isAdmin) return
        controls.update { it.copy(beatPendingDelete = beat) }
    }

    fun cancelDeleteBeat() = controls.update { it.copy(beatPendingDelete = null) }

    fun saveBeat(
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
        tagsRaw: String,
        description: String,
        priceMp3: Double,
        priceWav: Double,
        priceStems: Double,
        priceExclusive: Double,
        audioUrl: String,
    ) {
        if (!isAdmin || controls.value.isProcessingAction) return
        viewModelScope.launch {
            controls.update { it.copy(isProcessingAction = true) }
            val tags = tagsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(8)
            val result = repository.saveBeat(
                existingId = existingId,
                title = title,
                producer = producer,
                genre = genre,
                mood = mood,
                bpm = bpm,
                musicalKey = musicalKey,
                rootMidi = rootMidi,
                durationSeconds = durationSeconds,
                freeDrop = freeDrop,
                coverArt = coverArt,
                synthPreset = synthPreset,
                releaseLabel = releaseLabel,
                featured = featured,
                tags = tags,
                description = description,
                priceMp3 = priceMp3,
                priceWav = priceWav,
                priceStems = priceStems,
                priceExclusive = priceExclusive,
                audioUrl = audioUrl,
            )
            result.onSuccess {
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        showBeatEditorSheet = false,
                        editingBeat = null,
                        statusMessage = if (existingId == null) "Published \"$title\" live!" else "Updated \"$title\"!",
                    )
                }
            }.onFailure { err ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        statusMessage = err.message ?: "Failed to save beat.",
                    )
                }
            }
        }
    }

    fun confirmDeleteBeat() {
        val beat = controls.value.beatPendingDelete ?: return
        if (!isAdmin) return
        viewModelScope.launch {
            controls.update { it.copy(isProcessingAction = true, beatPendingDelete = null) }
            val result = repository.deleteBeat(beat.id)
            result.onSuccess {
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        selectedBeatForSheet = if (it.selectedBeatForSheet?.id == beat.id) null else it.selectedBeatForSheet,
                        statusMessage = "Deleted \"${beat.title}\" from catalog.",
                    )
                }
            }.onFailure { err ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        statusMessage = err.message ?: "Could not delete beat.",
                    )
                }
            }
        }
    }

    fun saveStoreConfig(
        heroBadge: String,
        heroTitle: String,
        heroSubtitle: String,
        brandTagline: String,
    ) {
        if (!isAdmin || controls.value.isProcessingAction) return
        viewModelScope.launch {
            controls.update { it.copy(isProcessingAction = true) }
            val result = repository.saveStoreConfig(heroBadge, heroTitle, heroSubtitle, brandTagline)
            result.onSuccess {
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        showStoreConfigSheet = false,
                        statusMessage = "Storefront banner updated!",
                    )
                }
            }.onFailure { err ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        statusMessage = err.message ?: "Could not update storefront.",
                    )
                }
            }
        }
    }

    // === ARTIST ACTIONS ===

    fun toggleFavorite(beatId: String) {
        val isFav = beatId in uiState.value.favoriteIds
        viewModelScope.launch {
            val res = repository.toggleFavorite(beatId, isFav)
            res.onSuccess {
                postMessage(if (isFav) "Removed from Saved Beats" else "Saved to your Vault")
            }.onFailure { err ->
                postMessage(err.message ?: "Unable to update saved beats.")
            }
        }
    }

    fun openBeatDetail(beat: Beat) {
        controls.update {
            it.copy(
                selectedBeatForSheet = beat,
                selectedTierForSheet = if (beat.isFree) LicenseTier.FREE else LicenseTier.WAV_LEASE,
            )
        }
    }

    fun closeBeatDetail() = controls.update { it.copy(selectedBeatForSheet = null) }
    fun selectLicenseTier(tier: LicenseTier) = controls.update { it.copy(selectedTierForSheet = tier) }
    fun openCartSheet() = controls.update { it.copy(showCartSheet = true) }
    fun closeCartSheet() = controls.update { it.copy(showCartSheet = false) }
    fun openCheckoutSheet() = controls.update { it.copy(showCartSheet = false, showCheckoutSheet = true) }
    fun closeCheckoutSheet() = controls.update { it.copy(showCheckoutSheet = false) }
    fun updateBuyerArtistName(name: String) = controls.update { it.copy(buyerArtistName = name) }
    fun updateBuyerEmail(email: String) = controls.update { it.copy(buyerEmail = email) }
    fun selectPaymentMethod(method: String) = controls.update { it.copy(selectedPaymentMethod = method) }
    fun toggleAcceptedTerms(accepted: Boolean) = controls.update { it.copy(acceptedTerms = accepted) }
    fun openCertificate(record: LicenseRecord) = controls.update { it.copy(activeCertificate = record) }
    fun closeCertificate() = controls.update { it.copy(activeCertificate = null) }

    fun addSelectedTierToCart(beat: Beat, tier: LicenseTier) {
        if (!tier.isPaid) {
            downloadFreeBeat(beat)
            return
        }
        viewModelScope.launch {
            repository.addToCart(beat, tier).onSuccess {
                controls.update {
                    it.copy(
                        selectedBeatForSheet = null,
                        statusMessage = "Added ${beat.title} (${tier.shortName}) to cart",
                    )
                }
            }.onFailure { err ->
                postMessage(err.message ?: "Failed to add to cart.")
            }
        }
    }

    fun buyNowWithCheckout(beat: Beat, tier: LicenseTier) {
        if (!tier.isPaid) {
            downloadFreeBeat(beat)
            return
        }
        viewModelScope.launch {
            repository.addToCart(beat, tier).onSuccess {
                controls.update {
                    it.copy(selectedBeatForSheet = null, showCheckoutSheet = true)
                }
            }.onFailure { err ->
                postMessage(err.message ?: "Failed to start checkout.")
            }
        }
    }

    fun removeFromCart(beatId: String) {
        viewModelScope.launch { repository.removeFromCart(beatId) }
    }

    fun downloadFreeBeat(beat: Beat) {
        if (controls.value.isProcessingAction) return
        viewModelScope.launch {
            controls.update { it.copy(isProcessingAction = true) }
            val result = repository.downloadFreeBeat(beat, controls.value.buyerArtistName)
            result.onSuccess { record ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        selectedBeatForSheet = null,
                        activeCertificate = record,
                        statusMessage = "Free WAV saved to Vault: ${beat.title}",
                    )
                }
            }.onFailure { err ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        statusMessage = err.message ?: "Could not save free beat.",
                    )
                }
            }
        }
    }

    fun completeCheckout() {
        val current = uiState.value
        if (current.cartItems.isEmpty() || current.isProcessingAction) return
        if (!current.acceptedTerms) {
            postMessage("Please agree to the license terms before checkout.")
            return
        }
        viewModelScope.launch {
            controls.update { it.copy(isProcessingAction = true) }
            val result = repository.checkoutCart(
                items = current.cartItems,
                allBeats = current.beats,
                buyerArtistName = current.buyerArtistName,
                buyerEmail = current.buyerEmail,
                paymentMethod = current.selectedPaymentMethod,
            )
            result.onSuccess { records ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        showCheckoutSheet = false,
                        activeTab = AppTab.VAULT,
                        vaultSection = VaultSection.DOWNLOADS,
                        activeCertificate = records.firstOrNull(),
                        statusMessage = "Issued ${records.size} license(s) to your Vault!",
                    )
                }
            }.onFailure { err ->
                controls.update {
                    it.copy(
                        isProcessingAction = false,
                        statusMessage = err.message ?: "Checkout failed.",
                    )
                }
            }
        }
    }

    fun shareWav(record: LicenseRecord) {
        viewModelScope.launch {
            val beat = uiState.value.beats.find { it.id == record.beatId }
            val ready = repository.ensureLocalFilesForRecord(record, beat)
            val ok = repository.shareFile(ready.localWavPath, "audio/wav", "Share ${record.beatTitle} WAV")
            if (!ok) postMessage("WAV file unavailable — republish beat to re-export.")
        }
    }

    fun shareCertificate(record: LicenseRecord) {
        viewModelScope.launch {
            val beat = uiState.value.beats.find { it.id == record.beatId }
            val ready = repository.ensureLocalFilesForRecord(record, beat)
            val ok = repository.shareFile(ready.localCertPath, "text/plain", "Share License ${record.licenseCode}")
            if (!ok) postMessage("Certificate file unavailable on device.")
        }
    }

    private fun postMessage(message: String) {
        controls.update { it.copy(statusMessage = message) }
    }

    override fun onCleared() {
        super.onCleared()
        repository.releaseAudio()
    }
}
