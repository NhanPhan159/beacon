package com.example.dnm_beacon.sync

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.sync.database.AppConfig
import com.example.dnm_beacon.sync.database.ArtifactLocalization
import com.example.dnm_beacon.sync.database.PeripheralLocalization
import com.example.dnm_beacon.sync.database.SectionLocalization
import com.example.dnm_beacon.sync.database.SyncDatabase
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

class SyncRepository(
    private val context: Context,
    private val api: SyncApi,
    private val isSyncFile: Boolean = true
) {
    companion object {
        private const val TAG = "SyncRepository"
        private const val DATABASE_NAME = "dnm-beacon"
        private const val MAX_CONCURRENT_DOWNLOADS = 20
        private const val BATCH_SIZE = 50
    }

    // Room database - auto migration for version 2
    private val database =
        Room.databaseBuilder(context, SyncDatabase::class.java, DATABASE_NAME)
            .fallbackToDestructiveMigration() // For development - will recreate DB if
            // migration fails
            .build()

    // Sync state
    private val _syncState = MutableStateFlow(SyncState.IDLE)
    val syncState: StateFlow<SyncState> = _syncState.asStateFlow()

    // Progress tracking
    private val _syncProgress = MutableStateFlow(0f)
    val syncProgress: StateFlow<Float> = _syncProgress.asStateFlow()

    private val _syncMessage = MutableStateFlow("")
    val syncMessage: StateFlow<String> = _syncMessage.asStateFlow()

    // JSON processor for localization data
    private val gson = Gson()

    // Cache for downloaded files to avoid re-downloading
    private val downloadedFilesCache = ConcurrentHashMap<String, String>()

    /** Data class for file download requests */
    private data class FileDownloadRequest(
        val url: String,
        val entityId: String,
        val langCode: String,
        val type: String,
        val prefix: String,
        val originalUrl: String? = null
    )

    /** Data class for file download results */
    private data class FileDownloadResult(
        val originalUrl: String,
        val localPath: String?,
        val success: Boolean,
        val error: String? = null
    )

    /** Batch download files with concurrency */
    private suspend fun downloadFilesBatch(
        downloadRequests: List<FileDownloadRequest>,
        entityType: String
    ): Map<String, String> {
        if (!isSyncFile || downloadRequests.isEmpty()) {
            return emptyMap()
        }

        val results = ConcurrentHashMap<String, String>()
        val totalFiles = downloadRequests.size
        var completedFiles = 0

        _syncMessage.value = "Downloading $entityType files... (0/$totalFiles)"

        // Create a channel to process downloads with limited concurrency
        val downloadChannel = Channel<FileDownloadRequest>(MAX_CONCURRENT_DOWNLOADS)
        val resultChannel = Channel<FileDownloadResult>(totalFiles)

        // Launch worker coroutines
        val workers =
            List(MAX_CONCURRENT_DOWNLOADS) {
                CoroutineScope(Dispatchers.IO + SupervisorJob()).launch {
                    for (request in downloadChannel) {
                        val result = downloadSingleFile(request)
                        resultChannel.send(result)
                    }
                }
            }

        // Launch sender coroutine
        val sender =
            CoroutineScope(Dispatchers.IO).launch {
                downloadRequests.forEach { request -> downloadChannel.send(request) }
                downloadChannel.close()
            }

        // Launch receiver coroutine
        val receiver =
            CoroutineScope(Dispatchers.IO).launch {
                repeat(totalFiles) {
                    val result = resultChannel.receive()
                    if (result.success && result.localPath != null) {
                        results[result.originalUrl] = result.localPath
                    }
                    completedFiles++

                    // Update progress
                    val progressIncrement = (2f / totalFiles) // 2% for file downloads
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value =
                        "Downloading $entityType files... ($completedFiles/$totalFiles)"
                }
                resultChannel.close()
            }

        // Wait for all coroutines to complete
        sender.join()
        workers.forEach { it.join() }
        receiver.join()

        Log.d(
            TAG,
            "Batch download completed for $entityType: ${results.size}/$totalFiles files downloaded"
        )
        return results.toMap()
    }

    /** Download a single file */
    private suspend fun downloadSingleFile(request: FileDownloadRequest): FileDownloadResult {
        return try {
            val url = request.url
            if (url.isBlank() || !url.startsWith("http")) {
                return FileDownloadResult(url, url, true)
            }

            // Check cache first
            downloadedFilesCache[url]?.let { cachedPath ->
                if (File(cachedPath).exists()) {
                    return FileDownloadResult(url, cachedPath, true)
                }
            }

            val ext =
                when (request.type) {
                    "audio" -> ".mp3"
                    "video" -> ".mp4"
                    "image" -> ".jpg"
                    "thumbnail" -> ".jpg"
                    else -> ""
                }

            val fileName =
                "${request.prefix}_${request.entityId}_${request.langCode}_${request.type}${ext}"
            val dir = context.getExternalFilesDir(request.type) ?: context.filesDir
            val file = File(dir, fileName)

            if (!file.exists()) {
                val connection = URL(url).openConnection()
                connection.connectTimeout = 30000 // 30 seconds timeout
                connection.readTimeout = 60000 // 60 seconds timeout
                connection.connect()

                val input = connection.getInputStream()
                val output = FileOutputStream(file)

                input.use { inp -> output.use { out -> inp.copyTo(out) } }
            }

            // Cache the result
            downloadedFilesCache[url] = file.absolutePath

            FileDownloadResult(url, file.absolutePath, true)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to download file: ${request.url}, error: ${e.message}")
            FileDownloadResult(request.url, request.url, false, e.message)
        }
    }

    /** Extract all file URLs from entities for batch downloading */
    private fun extractFileUrlsFromPeripherals(
        peripherals: List<PeripheralData>
    ): List<FileDownloadRequest> {
        val requests = mutableListOf<FileDownloadRequest>()

        peripherals.forEach { peripheral ->
            // Main image
            peripheral.imgSrcList?.let { imgSrc ->
                if (imgSrc.isNotBlank() && imgSrc.startsWith("http")) {
                    requests.add(
                        FileDownloadRequest(
                            url = imgSrc,
                            entityId = peripheral.id,
                            langCode = "default",
                            type = "image",
                            prefix = "peripheral"
                        )
                    )
                }
            }

            // Thumbnail
            peripheral.thumbnailSrc?.let { thumbnailSrc ->
                if (thumbnailSrc.isNotBlank() && thumbnailSrc.startsWith("http")) {
                    requests.add(
                        FileDownloadRequest(
                            url = thumbnailSrc,
                            entityId = peripheral.id,
                            langCode = "default",
                            type = "thumbnail",
                            prefix = "peripheral"
                        )
                    )
                }
            }
        }

        return requests
    }

    private fun extractFileUrlsFromArtifacts(
        artifacts: List<ArtifactData>
    ): List<FileDownloadRequest> {
        val requests = mutableListOf<FileDownloadRequest>()

        artifacts.forEach { artifact ->
            // Main image
            artifact.imgSrcList?.let { imgSrc ->
                if (imgSrc.isNotBlank() && imgSrc.startsWith("http")) {
                    requests.add(
                        FileDownloadRequest(
                            url = imgSrc,
                            entityId = artifact.id,
                            langCode = "default",
                            type = "image",
                            prefix = "artifact"
                        )
                    )
                }
            }

            // Thumbnail
            artifact.thumbnailSrc?.let { thumbnailSrc ->
                if (thumbnailSrc.isNotBlank() && thumbnailSrc.startsWith("http")) {
                    requests.add(
                        FileDownloadRequest(
                            url = thumbnailSrc,
                            entityId = artifact.id,
                            langCode = "default",
                            type = "thumbnail",
                            prefix = "artifact"
                        )
                    )
                }
            }
        }

        return requests
    }

    private fun extractFileUrlsFromSections(
        sections: List<SectionData>
    ): List<FileDownloadRequest> {
        val requests = mutableListOf<FileDownloadRequest>()

        sections.forEach { section ->
            section.img?.let { img ->
                if (img.isNotBlank() && img.startsWith("http")) {
                    requests.add(
                        FileDownloadRequest(
                            url = img,
                            entityId = section.id,
                            langCode = "default",
                            type = "image",
                            prefix = "section"
                        )
                    )
                }
            }
        }

        return requests
    }

    /** Extract audio/video URLs from localization data */
    private fun extractMediaUrlsFromLocalizations(
        entities: List<Any>,
        entityType: String
    ): List<FileDownloadRequest> {
        val requests = mutableListOf<FileDownloadRequest>()

        entities.forEach { entity ->
            val (entityId, localizedDataField) =
                when (entity) {
                    is PeripheralData -> entity.id to entity.localizedData
                    is ArtifactData -> entity.id to entity.localizedData
                    is SectionData -> entity.id to entity.localizedData
                    is RouteData -> entity.id to entity.localizedData
                    else -> "unknown" to null
                }

            if (localizedDataField.isNullOrBlank() || localizedDataField == "null") {
                return@forEach
            }

            try {
                val localizedData = gson.fromJson(localizedDataField, JsonObject::class.java)

                localizedData?.keySet()?.forEach { langCode ->
                    val langData = localizedData.get(langCode)

                    if (langData?.isJsonObject == true) {
                        val jsonObj = langData.asJsonObject

                        // Extract audio URLs
                        val descriptionAudioUrl =
                            safeExtractJsonField(jsonObj, "description", "audio", entityId)
                        descriptionAudioUrl?.let { url ->
                            if (url.isNotBlank() && url.startsWith("http")) {
                                requests.add(
                                    FileDownloadRequest(
                                        url = url,
                                        entityId = entityId,
                                        langCode = langCode,
                                        type = "audio",
                                        prefix = entityType
                                    )
                                )
                            }
                        }

                        // Extract video URLs
                        val descriptionVideoUrl =
                            safeExtractJsonField(jsonObj, "description", "video", entityId)
                        descriptionVideoUrl?.let { url ->
                            if (url.isNotBlank() && url.startsWith("http")) {
                                requests.add(
                                    FileDownloadRequest(
                                        url = url,
                                        entityId = entityId,
                                        langCode = langCode,
                                        type = "video",
                                        prefix = entityType
                                    )
                                )
                            }
                        }

                        // Extract welcoming audio URLs
                        val welcomingAudioUrl =
                            safeExtractJsonField(jsonObj, "welcoming", "audio", entityId)
                        welcomingAudioUrl?.let { url ->
                            if (url.isNotBlank() && url.startsWith("http")) {
                                requests.add(
                                    FileDownloadRequest(
                                        url = url,
                                        entityId = entityId,
                                        langCode = langCode,
                                        type = "audio",
                                        prefix = "${entityType}_welcoming"
                                    )
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to extract media URLs for $entityType $entityId: ${e.message}")
            }
        }

        return requests
    }

    /** Batch download all files for entities */
    private suspend fun downloadAllFilesBatch(
        peripherals: List<PeripheralData>,
        artifacts: List<ArtifactData>,
        sections: List<SectionData>,
        routes: List<RouteData>
    ): Map<String, String> {
        val allResults = mutableMapOf<String, String>()

        // Extract all file URLs
        val peripheralImageRequests = extractFileUrlsFromPeripherals(peripherals)
        val artifactImageRequests = extractFileUrlsFromArtifacts(artifacts)
        val sectionImageRequests = extractFileUrlsFromSections(sections)

        val peripheralMediaRequests = extractMediaUrlsFromLocalizations(peripherals, "peripheral")
        val artifactMediaRequests = extractMediaUrlsFromLocalizations(artifacts, "artifact")
        val sectionMediaRequests = extractMediaUrlsFromLocalizations(sections, "section")
        val routeMediaRequests = extractMediaUrlsFromLocalizations(routes, "route")

        // Download in batches
        val allImageRequests =
            peripheralImageRequests + artifactImageRequests + sectionImageRequests
        val allMediaRequests =
            peripheralMediaRequests +
                    artifactMediaRequests +
                    sectionMediaRequests +
                    routeMediaRequests

        // Download images first
        if (allImageRequests.isNotEmpty()) {
            val imageResults = downloadFilesBatch(allImageRequests, "images")
            allResults.putAll(imageResults)
        }

        // Then download media files
        if (allMediaRequests.isNotEmpty()) {
            val mediaResults = downloadFilesBatch(allMediaRequests, "media")
            allResults.putAll(mediaResults)
        }

        return allResults
    }

    /** Update entity with local file paths */
    private fun updateEntityWithLocalPaths(entity: Any, localPaths: Map<String, String>): Any {
        return when (entity) {
            is PeripheralData -> {
                var updatedImgSrcList = entity.imgSrcList
                var updatedThumbnailSrc = entity.thumbnailSrc

                entity.imgSrcList?.let { url ->
                    localPaths[url]?.let { localPath -> updatedImgSrcList = localPath }
                }

                entity.thumbnailSrc?.let { url ->
                    localPaths[url]?.let { localPath -> updatedThumbnailSrc = localPath }
                }

                entity.copy(imgSrcList = updatedImgSrcList, thumbnailSrc = updatedThumbnailSrc)
            }

            is ArtifactData -> {
                var updatedImgSrcList = entity.imgSrcList
                var updatedThumbnailSrc = entity.thumbnailSrc

                entity.imgSrcList?.let { url ->
                    localPaths[url]?.let { localPath -> updatedImgSrcList = localPath }
                }

                entity.thumbnailSrc?.let { url ->
                    localPaths[url]?.let { localPath -> updatedThumbnailSrc = localPath }
                }

                entity.copy(imgSrcList = updatedImgSrcList, thumbnailSrc = updatedThumbnailSrc)
            }

            is SectionData -> {
                var updatedImg = entity.img

                entity.img?.let { url ->
                    localPaths[url]?.let { localPath -> updatedImg = localPath }
                }

                entity.copy(img = updatedImg)
            }

            else -> entity
        }
    }

    /** Update localization with local media paths */
    private fun updateLocalizationWithLocalPaths(
        localization: Any,
        localPaths: Map<String, String>
    ): Any {
        return when (localization) {
            is PeripheralLocalization -> {
                var updatedDescriptionAudioUrl = localization.descriptionAudioUrl
                var updatedWelcomingAudioUrl = localization.welcomingAudioUrl

                localization.descriptionAudioUrl?.let { url ->
                    localPaths[url]?.let { localPath -> updatedDescriptionAudioUrl = localPath }
                }

                localization.welcomingAudioUrl?.let { url ->
                    localPaths[url]?.let { localPath -> updatedWelcomingAudioUrl = localPath }
                }

                localization.copy(
                    descriptionAudioUrl = updatedDescriptionAudioUrl,
                    welcomingAudioUrl = updatedWelcomingAudioUrl
                )
            }

            is ArtifactLocalization -> {
                var updatedDescriptionAudioUrl = localization.descriptionAudioUrl
                var updatedDescriptionVideoUrl = localization.descriptionVideoUrl

                localization.descriptionAudioUrl?.let { url ->
                    localPaths[url]?.let { localPath -> updatedDescriptionAudioUrl = localPath }
                }

                localization.descriptionVideoUrl?.let { url ->
                    localPaths[url]?.let { localPath -> updatedDescriptionVideoUrl = localPath }
                }

                localization.copy(
                    descriptionAudioUrl = updatedDescriptionAudioUrl,
                    descriptionVideoUrl = updatedDescriptionVideoUrl
                )
            }

            is SectionLocalization -> {
                var updatedWelcomingAudioUrl = localization.welcomingAudioUrl

                localization.welcomingAudioUrl?.let { url ->
                    localPaths[url]?.let { localPath -> updatedWelcomingAudioUrl = localPath }
                }

                localization.copy(welcomingAudioUrl = updatedWelcomingAudioUrl)
            }

            else -> localization
        }
    }

    /** Apply peripheral changes */
    private suspend fun applyPeripheralChanges(changes: TableChanges<PeripheralData>?) {
        changes?.let { tableChanges ->
            val totalOperations =
                tableChanges.created.size +
                        tableChanges.updated.size +
                        tableChanges.deleted.size
            var completedOperations = 0

            // Collect all entities for batch processing
            val allEntities = mutableListOf<PeripheralData>()

            if (tableChanges.created.isNotEmpty()) {
                allEntities.addAll(tableChanges.created.filterNotNull())
            }

            if (tableChanges.updated.isNotEmpty()) {
                allEntities.addAll(tableChanges.updated.filterNotNull())
            }

            // Batch download all files for all entities
            if (allEntities.isNotEmpty()) {
                _syncMessage.value = "Downloading files for peripherals..."
                val localPaths =
                    downloadAllFilesBatch(
                        peripherals = allEntities,
                        artifacts = emptyList(),
                        sections = emptyList(),
                        routes = emptyList()
                    )

                // Update entities with local paths
                val processedEntities =
                    allEntities.map { entity ->
                        updateEntityWithLocalPaths(entity, localPaths) as PeripheralData
                    }

                // Process localizations with local paths
                _syncMessage.value = "Processing peripheral localizations..."
                val localizations =
                    processPeripheralLocalizationsAndReturnWithLocalPaths(
                        processedEntities,
                        localPaths
                    )

                // Apply changes to database
                if (tableChanges.created.isNotEmpty()) {
                    _syncMessage.value = "Creating peripherals..."
                    val createdEntities = processedEntities.take(tableChanges.created.size)
                    database.peripheralDao()
                        .insertPeripherals(createdEntities.map { it.toEntity() })
                    if (localizations.isNotEmpty()) {
                        database.peripheralLocalizationDao().insertLocalizations(localizations)
                    }
                    completedOperations += createdEntities.size
                    Log.d(
                        TAG,
                        "Created ${createdEntities.size} peripherals + ${localizations.size} localizations"
                    )
                }

                if (tableChanges.updated.isNotEmpty()) {
                    _syncMessage.value = "Updating peripherals..."
                    val updatedEntities = processedEntities.drop(tableChanges.created.size)
                    database.peripheralDao()
                        .insertPeripherals(updatedEntities.map { it.toEntity() })
                    if (localizations.isNotEmpty()) {
                        database.peripheralLocalizationDao().insertLocalizations(localizations)
                    }
                    completedOperations += updatedEntities.size
                    Log.d(
                        TAG,
                        "Updated ${updatedEntities.size} peripherals + ${localizations.size} localizations"
                    )
                }
            }

            if (tableChanges.deleted.isNotEmpty()) {
                _syncMessage.value = "Deleting peripherals..."
                database.peripheralDao().deletePeripherals(tableChanges.deleted)
                completedOperations += tableChanges.deleted.size
                Log.d(TAG, "Deleted ${tableChanges.deleted.size} peripherals + localizations")
            }

            // Update progress based on completed operations
            if (totalOperations > 0) {
                val progressIncrement = (8f / totalOperations) // 8% per entity type
                _syncProgress.value =
                    _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /** Apply artifact changes */
    private suspend fun applyArtifactChanges(changes: TableChanges<ArtifactData>?) {
        changes?.let { tableChanges ->
            val totalOperations =
                tableChanges.created.size +
                        tableChanges.updated.size +
                        tableChanges.deleted.size
            var completedOperations = 0

            // Collect all entities for batch processing
            val allEntities = mutableListOf<ArtifactData>()

            if (tableChanges.created.isNotEmpty()) {
                allEntities.addAll(tableChanges.created.filterNotNull())
            }

            if (tableChanges.updated.isNotEmpty()) {
                allEntities.addAll(tableChanges.updated.filterNotNull())
            }

            // Batch download all files for all entities
            if (allEntities.isNotEmpty()) {
                _syncMessage.value = "Downloading files for artifacts..."
                val localPaths =
                    downloadAllFilesBatch(
                        peripherals = emptyList(),
                        artifacts = allEntities,
                        sections = emptyList(),
                        routes = emptyList()
                    )

                // Update entities with local paths
                val processedEntities =
                    allEntities.map { entity ->
                        updateEntityWithLocalPaths(entity, localPaths) as ArtifactData
                    }

                // Process localizations with local paths
                _syncMessage.value = "Processing artifact localizations..."
                val localizations =
                    processArtifactLocalizationsAndReturnWithLocalPaths(
                        processedEntities,
                        localPaths
                    )

                // Apply changes to database
                if (tableChanges.created.isNotEmpty()) {
                    _syncMessage.value = "Creating artifacts..."
                    val createdEntities = processedEntities.take(tableChanges.created.size)
                    database.artifactDao().insertArtifacts(createdEntities.map { it.toEntity() })
                    if (localizations.isNotEmpty()) {
                        database.artifactLocalizationDao().insertLocalizations(localizations)
                    }
                    completedOperations += createdEntities.size
                    Log.d(
                        TAG,
                        "Created ${createdEntities.size} artifacts + ${localizations.size} localizations"
                    )
                }

                if (tableChanges.updated.isNotEmpty()) {
                    _syncMessage.value = "Updating artifacts..."
                    val updatedEntities = processedEntities.drop(tableChanges.created.size)
                    database.artifactDao().insertArtifacts(updatedEntities.map { it.toEntity() })
                    if (localizations.isNotEmpty()) {
                        database.artifactLocalizationDao().insertLocalizations(localizations)
                    }
                    completedOperations += updatedEntities.size
                    Log.d(
                        TAG,
                        "Updated ${updatedEntities.size} artifacts + ${localizations.size} localizations"
                    )
                }
            }

            if (tableChanges.deleted.isNotEmpty()) {
                _syncMessage.value = "Deleting artifacts..."
                database.artifactDao().deleteArtifacts(tableChanges.deleted)
                completedOperations += tableChanges.deleted.size
                Log.d(TAG, "Deleted ${tableChanges.deleted.size} artifacts + localizations")
            }

            // Update progress based on completed operations
            if (totalOperations > 0) {
                val progressIncrement = (8f / totalOperations) // 8% per entity type
                _syncProgress.value =
                    _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /** Apply section changes */
    private suspend fun applySectionChanges(changes: TableChanges<SectionData>?) {
        changes?.let { tableChanges ->
            val totalOperations =
                tableChanges.created.size +
                        tableChanges.updated.size +
                        tableChanges.deleted.size
            var completedOperations = 0

            // Collect all entities for batch processing
            val allEntities = mutableListOf<SectionData>()

            if (tableChanges.created.isNotEmpty()) {
                allEntities.addAll(tableChanges.created.filterNotNull())
            }

            if (tableChanges.updated.isNotEmpty()) {
                allEntities.addAll(tableChanges.updated.filterNotNull())
            }

            // Batch download all files for all entities
            if (allEntities.isNotEmpty()) {
                _syncMessage.value = "Downloading files for sections..."
                val localPaths =
                    downloadAllFilesBatch(
                        peripherals = emptyList(),
                        artifacts = emptyList(),
                        sections = allEntities,
                        routes = emptyList()
                    )

                // Update entities with local paths
                val processedEntities =
                    allEntities.map { entity ->
                        updateEntityWithLocalPaths(entity, localPaths) as SectionData
                    }

                // Process localizations with local paths
                _syncMessage.value = "Processing section localizations..."
                val localizations =
                    processSectionLocalizationsAndReturnWithLocalPaths(
                        processedEntities,
                        localPaths
                    )

                // Apply changes to database
                if (tableChanges.created.isNotEmpty()) {
                    _syncMessage.value = "Creating sections..."
                    val createdEntities = processedEntities.take(tableChanges.created.size)
                    database.sectionDao().insertSections(createdEntities.map { it.toEntity() })
                    if (localizations.isNotEmpty()) {
                        database.sectionLocalizationDao().insertLocalizations(localizations)
                    }
                    completedOperations += createdEntities.size
                    Log.d(
                        TAG,
                        "Created ${createdEntities.size} sections + ${localizations.size} localizations"
                    )
                }

                if (tableChanges.updated.isNotEmpty()) {
                    _syncMessage.value = "Updating sections..."
                    val updatedEntities = processedEntities.drop(tableChanges.created.size)
                    database.sectionDao().insertSections(updatedEntities.map { it.toEntity() })
                    if (localizations.isNotEmpty()) {
                        database.sectionLocalizationDao().insertLocalizations(localizations)
                    }
                    completedOperations += updatedEntities.size
                    Log.d(
                        TAG,
                        "Updated ${updatedEntities.size} sections + ${localizations.size} localizations"
                    )
                }
            }

            if (tableChanges.deleted.isNotEmpty()) {
                _syncMessage.value = "Deleting sections..."
                database.sectionDao().deleteSections(tableChanges.deleted)
                completedOperations += tableChanges.deleted.size
                Log.d(TAG, "Deleted ${tableChanges.deleted.size} sections + localizations")
            }

            // Update progress based on completed operations
            if (totalOperations > 0) {
                val progressIncrement = (8f / totalOperations) // 8% per entity type
                _syncProgress.value =
                    _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /** Apply route changes */
    private suspend fun applyRouteChanges(changes: TableChanges<RouteData>?) {
        changes?.let { tableChanges ->
            val totalOperations =
                tableChanges.created.size +
                        tableChanges.updated.size +
                        tableChanges.deleted.size
            var completedOperations = 0

            // Collect all entities for batch processing
            val allEntities = mutableListOf<RouteData>()

            if (tableChanges.created.isNotEmpty()) {
                allEntities.addAll(tableChanges.created.filterNotNull())
            }

            if (tableChanges.updated.isNotEmpty()) {
                allEntities.addAll(tableChanges.updated.filterNotNull())
            }

            // Batch download all files for all entities
            if (allEntities.isNotEmpty()) {
                _syncMessage.value = "Downloading files for routes..."
                val localPaths =
                    downloadAllFilesBatch(
                        peripherals = emptyList(),
                        artifacts = emptyList(),
                        sections = emptyList(),
                        routes = allEntities
                    )

                // Update entities with local paths
                val processedEntities =
                    allEntities.map { entity ->
                        updateEntityWithLocalPaths(entity, localPaths) as RouteData
                    }

                // Process localizations with local paths (for structure analysis - no actual
                // localization table yet)
                _syncMessage.value = "Processing route localizations..."
                processRouteLocalizationsWithLocalPaths(processedEntities, localPaths)

                // Apply changes to database
                if (tableChanges.created.isNotEmpty()) {
                    _syncMessage.value = "Creating routes..."
                    val createdEntities = processedEntities.take(tableChanges.created.size)
                    database.routeDao().insertRoutes(createdEntities.map { it.toEntity() })
                    completedOperations += createdEntities.size
                    Log.d(TAG, "Created ${createdEntities.size} routes")
                }

                if (tableChanges.updated.isNotEmpty()) {
                    _syncMessage.value = "Updating routes..."
                    val updatedEntities = processedEntities.drop(tableChanges.created.size)
                    database.routeDao().insertRoutes(updatedEntities.map { it.toEntity() })
                    completedOperations += updatedEntities.size
                    Log.d(TAG, "Updated ${updatedEntities.size} routes")
                }
            }

            if (tableChanges.deleted.isNotEmpty()) {
                _syncMessage.value = "Deleting routes..."
                database.routeDao().deleteRoutes(tableChanges.deleted)
                completedOperations += tableChanges.deleted.size
                Log.d(TAG, "Deleted ${tableChanges.deleted.size} routes + localizations")
            }

            // Update progress based on completed operations
            if (totalOperations > 0) {
                val progressIncrement = (8f / totalOperations) // 8% per entity type
                _syncProgress.value =
                    _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /** Generic JSON field extractor with null safety */
    private fun safeExtractJsonField(
        jsonObject: JsonObject?,
        fieldPath: String,
        extractField: String? = null,
        entityId: String = "unknown"
    ): String? {
        return try {
            val pathParts = fieldPath.split(".")
            var currentElement: JsonElement? = jsonObject

            for (part in pathParts) {
                currentElement = currentElement?.asJsonObject?.get(part)
                if (currentElement?.isJsonNull == true) return null
            }

            val targetElement =
                if (extractField != null) {
                    currentElement?.asJsonObject?.get(extractField)
                } else {
                    currentElement
                }

            if (targetElement?.isJsonNull == true) null else targetElement?.asString
        } catch (e: Exception) {
            Log.w(
                TAG,
                "Error extracting JSON field '$fieldPath${extractField?.let { ".$it" } ?: ""}' for entity $entityId: ${e.message}"
            )
            "$fieldPath${extractField?.let { ".$it" } ?: ""}"
        }
    }

    /** Generic JSON integer field extractor with null safety */
    private fun safeExtractJsonInt(
        jsonObject: JsonObject?,
        fieldPath: String,
        extractField: String? = null,
        entityId: String = "unknown"
    ): Int? {
        return try {
            val pathParts = fieldPath.split(".")
            var currentElement: JsonElement? = jsonObject

            for (part in pathParts) {
                currentElement = currentElement?.asJsonObject?.get(part)
                if (currentElement?.isJsonNull == true) return null
            }

            val targetElement =
                if (extractField != null) {
                    currentElement?.asJsonObject?.get(extractField)
                } else {
                    currentElement
                }

            if (targetElement?.isJsonNull == true) null else targetElement?.asInt
        } catch (e: Exception) {
            Log.w(
                TAG,
                "Error extracting JSON int field '$fieldPath${extractField?.let { ".$it" } ?: ""}' for entity $entityId: ${e.message}"
            )
            null
        }
    }

    /** Generic localization processor */
    private suspend fun <T> processLocalizations(
        entities: List<Any>,
        entityType: String,
        localizationBuilder: (entity: Any, langCode: String, langData: JsonObject) -> T?,
        insertLocalizations: suspend (List<T>) -> Unit
    ) {
        if (entities.isEmpty()) return

        val localizations = mutableListOf<T>()
        var processedCount = 0
        val totalEntities = entities.size

        entities.forEach { entity ->
            try {
                val (entityId, localizedDataField) =
                    when (entity) {
                        is PeripheralData -> entity.id to entity.localizedData
                        is ArtifactData -> entity.id to entity.localizedData
                        is SectionData -> entity.id to entity.localizedData
                        is RouteData -> entity.id to entity.localizedData
                        else -> "unknown" to null
                    }

                if (localizedDataField.isNullOrBlank() || localizedDataField == "null") {
                    Log.w(TAG, "Skipping $entityType $entityId - localizedData is null or empty")
                    processedCount++
                    return@forEach
                }

                val localizedData = gson.fromJson(localizedDataField, JsonObject::class.java)

                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)

                    if (langData?.isJsonObject == true) {
                        val localization =
                            localizationBuilder(entity, actualLangCode, langData.asJsonObject)
                        localization?.let { localizations.add(it) }
                    } else {
                        Log.w(
                            TAG,
                            "❌ LangData is not a JsonObject for $actualLangCode in $entityType $entityId"
                        )
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value =
                        "Processing ${entityType} localizations... ($processedCount/$totalEntities)"
                }
            } catch (e: Exception) {
                val entityId =
                    when (entity) {
                        is PeripheralData -> entity.id
                        is ArtifactData -> entity.id
                        is SectionData -> entity.id
                        is RouteData -> entity.id
                        else -> "unknown"
                    }
                Log.w(TAG, "Failed to process localization for $entityType $entityId: ${e.message}")
                e.printStackTrace()
                processedCount++
            }
        }

        if (localizations.isNotEmpty()) {
            _syncMessage.value = "Saving ${entityType} localizations..."
            insertLocalizations(localizations)
            Log.d(TAG, "Processed ${localizations.size} $entityType localizations")
        }
    }

    /** Process peripheral localizations and return the localization entities with local paths */
    private suspend fun processPeripheralLocalizationsAndReturnWithLocalPaths(
        peripherals: List<PeripheralData>,
        localPaths: Map<String, String>
    ): List<PeripheralLocalization> {
        if (peripherals.isEmpty()) return emptyList()

        val localizations = mutableListOf<PeripheralLocalization>()
        var processedCount = 0
        val totalEntities = peripherals.size

        peripherals.forEach { peripheral ->
            try {
                if (peripheral.localizedData.isNullOrBlank() || peripheral.localizedData == "null"
                ) {
                    Log.w(
                        TAG,
                        "Skipping peripheral ${peripheral.id} - localizedData is null or empty"
                    )
                    processedCount++
                    return@forEach
                }

                val localizedData = gson.fromJson(peripheral.localizedData, JsonObject::class.java)

                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)

                    if (langData?.isJsonObject == true) {
                        // Extract description data
                        val descriptionText =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "text",
                                peripheral.id
                            )
                        val descriptionAudioUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "audio",
                                peripheral.id
                            )
                        val descriptionVideoUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "video",
                                peripheral.id
                            )
                        val audioDuration =
                            safeExtractJsonInt(
                                langData.asJsonObject,
                                "description",
                                "audio_duration",
                                peripheral.id
                            )
                        // Extract welcoming data
                        val welcomingText =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "welcoming",
                                "text",
                                peripheral.id
                            )
                        val welcomingAudioUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "welcoming",
                                "audio",
                                peripheral.id
                            )
                        // Extract suggestions array
                        val suggestionsJson =
                            try {
                                val suggestionsElement =
                                    langData.asJsonObject.get("suggestions")
                                if (suggestionsElement?.isJsonNull == true) null
                                else suggestionsElement?.asJsonArray?.toString()
                            } catch (e: Exception) {
                                Log.w(TAG, "Error extracting suggestions: ${e.message}")
                                null
                            }

                        // Get local paths for audio files
                        val localDescriptionAudioUrl =
                            descriptionAudioUrl?.let { url -> localPaths[url] ?: url }
                        val localWelcomingAudioUrl =
                            welcomingAudioUrl?.let { url -> localPaths[url] ?: url }

                        // log the localization data for debugging
                        Log.d(
                            TAG,
                            "Processing localization for peripheral ${peripheral.id} in language $actualLangCode: " +
                                    "descriptionAudioUrl=$localDescriptionAudioUrl, " +
                                    "welcomingAudioUrl=$localWelcomingAudioUrl, suggestionsJson=$suggestionsJson"
                        )
                        // Format duration for UI display
                        val durationString =
                            audioDuration?.let { "${it / 60} phút ${it % 60} giây" }
                                ?: "2 phút 27 giây"

                        val localization =
                            PeripheralLocalization(
                                id = "${peripheral.id}_${actualLangCode}",
                                peripheralId = peripheral.id,
                                languageCode = actualLangCode,
                                name =
                                    safeExtractJsonField(
                                        langData.asJsonObject,
                                        "name",
                                        entityId = peripheral.id
                                    )
                                        ?: "",
                                sectionName = "", // Not available in current data structure
                                description = descriptionText,
                                descriptionAudioUrl = localDescriptionAudioUrl,
                                descriptionVideoUrl = descriptionVideoUrl,
                                descriptionAudioDuration = audioDuration,
                                welcomingText = welcomingText,
                                welcomingAudioUrl = localWelcomingAudioUrl,
                                suggestions = suggestionsJson,
                                duration = durationString,
                                macAddress = peripheral.macAddress ?: "",
                                rssiThreshold = peripheral.rssiThreshold ?: 0.0,
                                x = peripheral.x ?: 0.0,
                                y = peripheral.y ?: 0.0,
                                thumbnailSrc = peripheral.thumbnailSrc ?: "",
                                imgSrcList = peripheral.imgSrcList ?: "",
                                sectionId = peripheral.sectionId ?: "",
                                intId = peripheral.intId ?: 0,
                                itemNumber = peripheral.itemNumber ?: "",
                                codeId = peripheral.codeId ?: "",
                                localizedData = peripheral.localizedData ?: "",
                                createdAt = peripheral.createdAt
                                    ?: System.currentTimeMillis(),
                                updatedAt = peripheral.updatedAt
                                    ?: System.currentTimeMillis()
                            )
                        localizations.add(localization)
                    } else {
                        Log.w(
                            TAG,
                            "❌ LangData is not a JsonObject for $actualLangCode in peripheral ${peripheral.id}"
                        )
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value =
                        "Processing peripheral localizations... ($processedCount/$totalEntities)"
                }
            } catch (e: Exception) {
                Log.w(
                    TAG,
                    "Failed to process localization for peripheral ${peripheral.id}: ${e.message}"
                )
                e.printStackTrace()
                processedCount++
            }
        }

        Log.d(TAG, "Processed ${localizations.size} peripheral localizations")
        return localizations
    }

    /** Process artifact localizations and return the localization entities with local paths */
    private suspend fun processArtifactLocalizationsAndReturnWithLocalPaths(
        artifacts: List<ArtifactData>,
        localPaths: Map<String, String>
    ): List<ArtifactLocalization> {
        if (artifacts.isEmpty()) return emptyList()

        val localizations = mutableListOf<ArtifactLocalization>()
        var processedCount = 0
        val totalEntities = artifacts.size

        artifacts.forEach { artifact ->
            try {
                if (artifact.localizedData.isNullOrBlank() || artifact.localizedData == "null") {
                    Log.w(TAG, "Skipping artifact ${artifact.id} - localizedData is null or empty")
                    processedCount++
                    return@forEach
                }

                val localizedData = gson.fromJson(artifact.localizedData, JsonObject::class.java)

                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)

                    if (langData?.isJsonObject == true) {
                        val descriptionAudioUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "audio",
                                artifact.id
                            )
                        val descriptionVideoUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "video",
                                artifact.id
                            )

                        // Get local paths for media files
                        val localDescriptionAudioUrl =
                            descriptionAudioUrl?.let { url -> localPaths[url] ?: url }
                        val localDescriptionVideoUrl =
                            descriptionVideoUrl?.let { url -> localPaths[url] ?: url }

                        // Get local paths for thumbnail and images
                        val thumbnailSrc =
                            localPaths[artifact.thumbnailSrc] ?: artifact.thumbnailSrc
                        val imgSrcList = artifact.imgSrcList // JSON string, already contains URLs

                        val localization =
                            ArtifactLocalization(
                                id = "${artifact.id}_${actualLangCode}",
                                artifactId = artifact.id,
                                languageCode = actualLangCode,
                                title =
                                    safeExtractJsonField(
                                        langData.asJsonObject,
                                        "name",
                                        entityId = artifact.id
                                    )
                                        ?: "",
                                description =
                                    safeExtractJsonField(
                                        langData.asJsonObject,
                                        "description",
                                        "text",
                                        artifact.id
                                    ),
                                descriptionAudioUrl = localDescriptionAudioUrl,
                                descriptionVideoUrl = localDescriptionVideoUrl,
                                descriptionAudioDuration =
                                    safeExtractJsonInt(
                                        langData.asJsonObject,
                                        "description",
                                        "audio_duration",
                                        artifact.id
                                    ),
                                thumbnailSrc = thumbnailSrc.toString(),
                                imgSrcList = imgSrcList.toString(),
                                createdAt = artifact.createdAt
                                    ?: System.currentTimeMillis(),
                                updatedAt = artifact.updatedAt ?: System.currentTimeMillis()
                            )
                        localizations.add(localization)
                    } else {
                        Log.w(
                            TAG,
                            "❌ LangData is not a JsonObject for $actualLangCode in artifact ${artifact.id}"
                        )
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value =
                        "Processing artifact localizations... ($processedCount/$totalEntities)"
                }
            } catch (e: Exception) {
                Log.w(
                    TAG,
                    "Failed to process localization for artifact ${artifact.id}: ${e.message}"
                )
                e.printStackTrace()
                processedCount++
            }
        }

        Log.d(TAG, "Processed ${localizations.size} artifact localizations")
        return localizations
    }

    /** Process section localizations and return the localization entities with local paths */
    private suspend fun processSectionLocalizationsAndReturnWithLocalPaths(
        sections: List<SectionData>,
        localPaths: Map<String, String>
    ): List<SectionLocalization> {
        if (sections.isEmpty()) return emptyList()

        val localizations = mutableListOf<SectionLocalization>()
        var processedCount = 0
        val totalEntities = sections.size

        sections.forEach { section ->
            try {
                if (section.localizedData.isNullOrBlank() || section.localizedData == "null") {
                    Log.w(TAG, "Skipping section ${section.id} - localizedData is null or empty")
                    processedCount++
                    return@forEach
                }

                val localizedData = gson.fromJson(section.localizedData, JsonObject::class.java)

                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)

                    if (langData?.isJsonObject == true) {
                        val welcomingAudioUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "welcoming",
                                "audio",
                                section.id
                            )

                        // Get local path for welcoming audio
                        val localWelcomingAudioUrl =
                            welcomingAudioUrl?.let { url -> localPaths[url] ?: url }

                        val localization =
                            SectionLocalization(
                                id = "${section.id}_${actualLangCode}",
                                sectionId = section.id,
                                languageCode = actualLangCode,
                                name =
                                    safeExtractJsonField(
                                        langData.asJsonObject,
                                        "name",
                                        entityId = section.id
                                    )
                                        ?: "",
                                description =
                                    safeExtractJsonField(
                                        langData.asJsonObject,
                                        "description",
                                        entityId = section.id
                                    ),
                                welcomingText =
                                    safeExtractJsonField(
                                        langData.asJsonObject,
                                        "welcoming",
                                        "text",
                                        section.id
                                    ),
                                welcomingAudioUrl = localWelcomingAudioUrl,
                                createdAt = section.createdAt ?: System.currentTimeMillis(),
                                updatedAt = section.updatedAt ?: System.currentTimeMillis()
                            )
                        localizations.add(localization)
                    } else {
                        Log.w(
                            TAG,
                            "❌ LangData is not a JsonObject for $actualLangCode in section ${section.id}"
                        )
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value =
                        "Processing section localizations... ($processedCount/$totalEntities)"
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to process localization for section ${section.id}: ${e.message}")
                e.printStackTrace()
                processedCount++
            }
        }

        Log.d(TAG, "Processed ${localizations.size} section localizations")
        return localizations
    }

    /**
     * Process route localizations with local paths (for structure analysis - no actual localization
     * table yet)
     */
    private suspend fun processRouteLocalizationsWithLocalPaths(
        routes: List<RouteData>,
        localPaths: Map<String, String>
    ) {
        routes.forEach { route ->
            try {
                Log.d(TAG, "=== Processing route ${route.id} ===")
                Log.d(TAG, "Raw route localizedData: ${route.localizedData}")
                if (!route.localizedData.isNullOrBlank() && route.localizedData != "null") {
                    val localizedData = gson.fromJson(route.localizedData, JsonObject::class.java)
                    Log.d(TAG, "Route JSON parsed successfully!")
                    Log.d(TAG, "Available languages: ${localizedData?.keySet()}")
                    // Log the first language entry for structure analysis
                    localizedData?.keySet()?.firstOrNull()?.let { firstLang ->
                        val langData = localizedData.get(firstLang)
                        // Example: get local paths for audio/video if present
                        val descriptionAudioUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "audio",
                                route.id
                            )
                        val descriptionVideoUrl =
                            safeExtractJsonField(
                                langData.asJsonObject,
                                "description",
                                "video",
                                route.id
                            )

                        val localDescriptionAudioUrl =
                            descriptionAudioUrl?.let { url -> localPaths[url] ?: url }
                        val localDescriptionVideoUrl =
                            descriptionVideoUrl?.let { url -> localPaths[url] ?: url }

                        Log.d(
                            TAG,
                            "Route $firstLang: local audio=$localDescriptionAudioUrl, local video=$localDescriptionVideoUrl"
                        )
                    }
                } else {
                    Log.d(TAG, "Route has no localized data")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to analyze route localization for ${route.id}: ${e.message}")
            }
        }
    }

    private fun countChanges(changes: SyncChanges): Int {
        var count = 0
        changes.peripherals?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.artifacts?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.sections?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.routes?.let { count += it.created.size + it.updated.size + it.deleted.size }
        changes.appConfig?.let { count += it.created.size + it.updated.size + it.deleted.size }
        return count
    }

    /** Get all peripherals (for UI) */
    fun getAllPeripherals() = database.peripheralDao().getAllPeripherals()

    /** NEW: Get localized peripherals by floor */
    suspend fun getLocalizedPeripheralsByFloor(floor: Int, languageCode: String) =
        database.peripheralLocalizationDao().getLocalizedPeripheralsByFloor(floor, languageCode)

    /** Get peripheral by MAC address */
    suspend fun getPeripheralByMac(macAddress: String) =
        database.peripheralDao().getPeripheralByMac(macAddress)

    /** Get peripherals by floor */
    suspend fun getPeripheralsByFloor(floor: Int) =
        database.peripheralDao().getPeripheralsByFloor(floor)

    /** Get all localized peripherals */
    suspend fun getAllLocalizedPeripherals(languageCode: String) =
        database.peripheralLocalizationDao().getAllLocalizedPeripherals(languageCode)

    /** Get all sections */
    suspend fun getAllSections() = database.sectionDao().getAllSections()

    /** Get sections by floor */
    suspend fun getSectionsByFloor(floor: Int) = database.sectionDao().getSectionsByFloor(floor)

    /** Get localized sections by floor */
    suspend fun getLocalizedSectionsByFloor(floor: Int, languageCode: String) =
        database.sectionLocalizationDao().getLocalizedSectionsByFloor(floor, languageCode)

    suspend fun getAllLocalizedSections(languageCode: String) =
        database.sectionLocalizationDao().getAllLocalizedSections(languageCode)

    /** Get all routes */
    suspend fun getAllRoutes() = database.routeDao().getAllRoutes()

    /** Get all artifacts */
    suspend fun getAllArtifacts() = database.artifactDao().getAllArtifacts()

    /** Get artifacts by peripheral ID */
    suspend fun getArtifactsByPeripheralId(peripheralId: String) =
        database.artifactDao().getArtifactsByPeripheralId(peripheralId)

    /** Get localized artifacts */
    suspend fun getLocalizedArtifacts(languageCode: String) =
        database.artifactLocalizationDao().getAllLocalizedArtifacts(languageCode)

    suspend fun getAllLocalizedArtifactsByPeripheralId(peripheralId: String, languageCode: String) =
        database.artifactLocalizationDao()
            .getAllLocalizedArtifactsByPeripheralId(peripheralId, languageCode)

    /** Get app config value */
    suspend fun getConfigValue(key: String) = database.appConfigDao().getConfigValue(key)

    /** Clear all data (for fresh sync) */
    suspend fun clearAllData() {
        database.peripheralDao().deleteAll()
        database.artifactDao().deleteAll()
        database.sectionDao().deleteAll()
        database.routeDao().deleteAll()
        database.appConfigDao().deleteConfig(SyncDatabase.LAST_PULLED_AT_KEY)
    }

    /** Perform sync - exactly like WatermelonDB's synchronize() */
    suspend fun synchronize(): Result<SyncResult> {
        return try {
            _syncState.value = SyncState.SYNCING
            _syncProgress.value = 0f
            _syncMessage.value = "Connecting to server..."
            Log.i(TAG, "Starting sync...")

            val lastPulledAt = getConfigValue(SyncDatabase.LAST_PULLED_AT_KEY)?.toLongOrNull() ?: 0L

            _syncProgress.value = 10f
            _syncMessage.value = "Downloading peripheral data..."

            val response =
                api.pullChanges(
                    lastPulledAt = lastPulledAt,
                    schemaVersion = 1,
                    accessToken = ApiConstants.API_TOKEN
                )

            if (response.isSuccessful) {
                val syncResponse = response.body()!!
                val changesApplied = countChanges(syncResponse.changes)

                Log.i(TAG, "Sync response received: ${syncResponse.changes}")
                Log.i(TAG, "Changes to apply: $changesApplied")

                _syncProgress.value = 30f
                _syncMessage.value = "Processing localizations..."

                // Apply changes to database AND process localizations
                var changes = syncResponse.changes

                applyChanges(changes)

                _syncProgress.value = 80f
                _syncMessage.value = "Updating database..."

                // Update last pulled timestamp
                database.appConfigDao()
                    .setConfig(
                        AppConfig(
                            SyncDatabase.LAST_PULLED_AT_KEY,
                            syncResponse.timestamp.toString()
                        )
                    )

                _syncProgress.value = 90f
                _syncMessage.value = "Downloading media files..."

                // Simulate media file processing
                kotlinx.coroutines.delay(500)

                _syncProgress.value = 95f
                _syncMessage.value = "Finalizing sync..."

                // Final delay for better UX
                kotlinx.coroutines.delay(300)

                _syncProgress.value = 100f
                _syncMessage.value = "Sync completed successfully!"
                _syncState.value = SyncState.COMPLETED

                Log.i(TAG, "Sync completed successfully. Changes applied: $changesApplied")

                Result.success(SyncResult(true, syncResponse.timestamp, changesApplied))
            } else {
                _syncProgress.value = 0f
                _syncMessage.value = "Sync failed: ${response.code()}"
                _syncState.value = SyncState.FAILED
                Log.e(TAG, "Sync failed: ${response.errorBody()?.string()}")
                Result.failure(Exception("Sync failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            _syncProgress.value = 0f
            _syncMessage.value = "Sync error: ${e.message}"
            _syncState.value = SyncState.FAILED
            Log.e(TAG, "Sync error", e)
            Result.failure(e)
        }
    }

    private suspend fun applyChanges(changes: SyncChanges) {
        Log.i(TAG, "Applying changes to local database...")

        val totalSteps = 5 // peripherals, artifacts, sections, routes, appConfig
        var currentStep = 0

        // Apply peripherals changes + process localizations
        currentStep++
        _syncProgress.value = 30f + (currentStep * 8f) // 30% to 70% for database operations
        _syncMessage.value = "Processing peripherals..."
        applyPeripheralChanges(changes.peripherals)

        // Apply artifacts changes + process localizations
        currentStep++
        _syncProgress.value = 30f + (currentStep * 8f)
        _syncMessage.value = "Processing artifacts..."
        applyArtifactChanges(changes.artifacts)

        // Apply sections changes + process localizations
        currentStep++
        _syncProgress.value = 30f + (currentStep * 8f)
        _syncMessage.value = "Processing sections..."
        applySectionChanges(changes.sections)

        // Apply routes changes + check localization structure
        currentStep++
        _syncProgress.value = 30f + (currentStep * 8f)
        _syncMessage.value = "Processing routes..."
        applyRouteChanges(changes.routes)

        // Apply app config changes
        currentStep++
        _syncProgress.value = 30f + (currentStep * 8f)
        _syncMessage.value = "Updating app configuration..."
        changes.appConfig?.let { configChanges ->
            if (configChanges.created.isNotEmpty()) {
                database.appConfigDao().setConfigs(configChanges.created.map { it.toEntity() })
                Log.d(TAG, "Created ${configChanges.created.size} app configs")
            }

            if (configChanges.updated.isNotEmpty()) {
                database.appConfigDao().setConfigs(configChanges.updated.map { it.toEntity() })
                Log.d(TAG, "Updated ${configChanges.updated.size} app configs")
            }

            if (configChanges.deleted.isNotEmpty()) {
                configChanges.deleted.forEach { key -> database.appConfigDao().deleteConfig(key) }
                Log.d(TAG, "Deleted ${configChanges.deleted.size} app configs")
            }
        }
    }

    /** Get a localized peripheral by id and language code */
    suspend fun getLocalizedPeripheralById(
        peripheralId: String,
        languageCode: String
    ): PeripheralLocalization? =
        database.peripheralLocalizationDao()
            .getPeripheralLocalization(peripheralId, languageCode)
}

/** Sync states */
enum class SyncState {
    IDLE,
    SYNCING,
    COMPLETED,
    FAILED
}

/** Sync result */
data class SyncResult(val success: Boolean, val timestamp: Long, val changesApplied: Int)
