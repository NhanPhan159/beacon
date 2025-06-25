package com.example.dnm_beacon.sync

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.sync.database.*
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.google.gson.JsonObject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SyncRepository(
    private val context: Context,
    private val api: SyncApi,
    private val isSyncFile: Boolean = true
) {
    companion object {
        private const val TAG = "SyncRepository"
        private const val DATABASE_NAME = "dnm-beacon"
    }

    // Room database - auto migration for version 2
    private val database = Room.databaseBuilder(
        context,
        SyncDatabase::class.java,
        DATABASE_NAME
    ).fallbackToDestructiveMigration() // For development - will recreate DB if migration fails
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

    // Reusable file downloader for audio/video/images
    private fun downloadAndSaveFile(context: Context, url: String?, entityId: String, langCode: String, type: String, prefix: String): String? {
        if (!isSyncFile) return url
        if (url.isNullOrBlank() || !url.startsWith("http")) return url
        return try {
            val ext = when (type) {
                "audio" -> ".mp3"
                "video" -> ".mp4"
                "image" -> ".jpg"
                "thumbnail" -> ".jpg"
                else -> ""
            }
            val fileName = "${prefix}_${entityId}_${langCode}_${type}${ext}"
            val dir = context.getExternalFilesDir(type) ?: context.filesDir
            val file = java.io.File(dir, fileName)
            if (!file.exists()) {
                val connection = java.net.URL(url).openConnection()
                connection.connect()
                val input = connection.getInputStream()
                val output = java.io.FileOutputStream(file)
                input.use { inp -> output.use { out -> inp.copyTo(out) } }
            }
            Log.i(TAG, "File downloaded and saved: $fileName")
            file.absolutePath
        } catch (e: Exception) {
            Log.w(TAG, "Failed to download file: $url, error: ${e.message}")
            url // fallback to original URL
        }
    }

    /**
     * Apply peripheral changes
     */
    private suspend fun applyPeripheralChanges(changes: TableChanges<PeripheralData>?) {
        changes?.let { tableChanges ->
            val totalOperations = tableChanges.created.size + tableChanges.updated.size + tableChanges.deleted.size
            var completedOperations = 0

            if (tableChanges.created.isNotEmpty()) {
                _syncMessage.value = "Downloading images for peripherals..."
                val nonNullCreated = tableChanges.created.filterNotNull()

                // Download images and get updated entities with local URLs
                val processedCreated = downloadImagesForPeripherals(nonNullCreated)

                _syncMessage.value = "Processing peripheral localizations..."
                // Process localizations first and get the localization entities
                val localizations = processPeripheralLocalizationsAndReturn(processedCreated)

                _syncMessage.value = "Creating peripherals..."
                val entities = processedCreated.map { it.toEntity() }

                // Insert both entities and localizations together
                database.peripheralDao().insertPeripherals(entities)
                if (localizations.isNotEmpty()) {
                    database.peripheralLocalizationDao().insertLocalizations(localizations)
                }
                completedOperations += processedCreated.size
                Log.d(TAG, "Created ${processedCreated.size} peripherals + ${localizations.size} localizations")
            }

            if (tableChanges.updated.isNotEmpty()) {
                _syncMessage.value = "Downloading images for peripherals..."
                val nonNullUpdated = tableChanges.updated.filterNotNull()

                // Download images and get updated entities with local URLs
                val processedUpdated = downloadImagesForPeripherals(nonNullUpdated)

                _syncMessage.value = "Processing peripheral localizations..."
                // Process localizations first and get the localization entities
                val localizations = processPeripheralLocalizationsAndReturn(processedUpdated)

                _syncMessage.value = "Updating peripherals..."
                val entities = processedUpdated.map { it.toEntity() }

                // Insert both entities and localizations together
                database.peripheralDao().insertPeripherals(entities)
                if (localizations.isNotEmpty()) {
                    database.peripheralLocalizationDao().insertLocalizations(localizations)
                }
                completedOperations += processedUpdated.size
                Log.d(TAG, "Updated ${processedUpdated.size} peripherals + ${localizations.size} localizations")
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
                _syncProgress.value = _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /**
     * Apply artifact changes
     */
    private suspend fun applyArtifactChanges(changes: TableChanges<ArtifactData>?) {
        changes?.let { tableChanges ->
            val totalOperations = tableChanges.created.size + tableChanges.updated.size + tableChanges.deleted.size
            var completedOperations = 0

            if (tableChanges.created.isNotEmpty()) {
                _syncMessage.value = "Downloading images for artifacts..."
                val nonNullCreated = tableChanges.created.filterNotNull()

                // Download images and get updated entities with local URLs
                val processedCreated = downloadImagesForArtifacts(nonNullCreated)

                _syncMessage.value = "Processing artifact localizations..."
                // Process localizations first and get the localization entities
                val localizations = processArtifactLocalizationsAndReturn(processedCreated)

                _syncMessage.value = "Creating artifacts..."
                val entities = processedCreated.map { it.toEntity() }

                // Insert both entities and localizations together
                database.artifactDao().insertArtifacts(entities)
                if (localizations.isNotEmpty()) {
                    database.artifactLocalizationDao().insertLocalizations(localizations)
                }
                completedOperations += processedCreated.size
                Log.d(TAG, "Created ${processedCreated.size} artifacts + ${localizations.size} localizations")
            }

            if (tableChanges.updated.isNotEmpty()) {
                _syncMessage.value = "Downloading images for artifacts..."
                val nonNullUpdated = tableChanges.updated.filterNotNull()

                // Download images and get updated entities with local URLs
                val processedUpdated = downloadImagesForArtifacts(nonNullUpdated)

                _syncMessage.value = "Processing artifact localizations..."
                // Process localizations first and get the localization entities
                val localizations = processArtifactLocalizationsAndReturn(processedUpdated)

                _syncMessage.value = "Updating artifacts..."
                val entities = processedUpdated.map { it.toEntity() }

                // Insert both entities and localizations together
                database.artifactDao().insertArtifacts(entities)
                if (localizations.isNotEmpty()) {
                    database.artifactLocalizationDao().insertLocalizations(localizations)
                }
                completedOperations += processedUpdated.size
                Log.d(TAG, "Updated ${processedUpdated.size} artifacts + ${localizations.size} localizations")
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
                _syncProgress.value = _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /**
     * Apply section changes
     */
    private suspend fun applySectionChanges(changes: TableChanges<SectionData>?) {
        changes?.let { tableChanges ->
            val totalOperations = tableChanges.created.size + tableChanges.updated.size + tableChanges.deleted.size
            var completedOperations = 0

            if (tableChanges.created.isNotEmpty()) {
                _syncMessage.value = "Downloading images for sections..."
                val nonNullCreated = tableChanges.created.filterNotNull()

                // Download images and get updated entities with local URLs
                val processedCreated = downloadImagesForSections(nonNullCreated)

                _syncMessage.value = "Processing section localizations..."
                // Process localizations first and get the localization entities
                val localizations = processSectionLocalizationsAndReturn(processedCreated)

                _syncMessage.value = "Creating sections..."
                val entities = processedCreated.map { it.toEntity() }

                // Insert both entities and localizations together
                database.sectionDao().insertSections(entities)
                if (localizations.isNotEmpty()) {
                    database.sectionLocalizationDao().insertLocalizations(localizations)
                }
                completedOperations += processedCreated.size
                Log.d(TAG, "Created ${processedCreated.size} sections + ${localizations.size} localizations")
            }

            if (tableChanges.updated.isNotEmpty()) {
                _syncMessage.value = "Downloading images for sections..."
                val nonNullUpdated = tableChanges.updated.filterNotNull()

                // Download images and get updated entities with local URLs
                val processedUpdated = downloadImagesForSections(nonNullUpdated)

                _syncMessage.value = "Processing section localizations..."
                // Process localizations first and get the localization entities
                val localizations = processSectionLocalizationsAndReturn(processedUpdated)

                _syncMessage.value = "Updating sections..."
                val entities = processedUpdated.map { it.toEntity() }

                // Insert both entities and localizations together
                database.sectionDao().insertSections(entities)
                if (localizations.isNotEmpty()) {
                    database.sectionLocalizationDao().insertLocalizations(localizations)
                }
                completedOperations += processedUpdated.size
                Log.d(TAG, "Updated ${processedUpdated.size} sections + ${localizations.size} localizations")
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
                _syncProgress.value = _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /**
     * Apply route changes
     */
    private suspend fun applyRouteChanges(changes: TableChanges<RouteData>?) {
        changes?.let { tableChanges ->
            val totalOperations = tableChanges.created.size + tableChanges.updated.size + tableChanges.deleted.size
            var completedOperations = 0

            if (tableChanges.created.isNotEmpty()) {
                _syncMessage.value = "Processing routes..."
                val nonNullCreated = tableChanges.created.filterNotNull()

                // Download images and get updated entities with local URLs (if any)
                val processedCreated = downloadImagesForRoutes(nonNullCreated)

                _syncMessage.value = "Processing route localizations..."
                // Process localizations first (for structure analysis - no actual localization table yet)
                processRouteLocalizations(processedCreated)

                _syncMessage.value = "Creating routes..."
                val entities = processedCreated.map { it.toEntity() }

                // Insert entities (no localization table for routes yet)
                database.routeDao().insertRoutes(entities)
                completedOperations += processedCreated.size
                Log.d(TAG, "Created ${processedCreated.size} routes")
            }

            if (tableChanges.updated.isNotEmpty()) {
                _syncMessage.value = "Processing routes..."
                val nonNullUpdated = tableChanges.updated.filterNotNull()

                // Download images and get updated entities with local URLs (if any)
                val processedUpdated = downloadImagesForRoutes(nonNullUpdated)

                _syncMessage.value = "Processing route localizations..."
                // Process localizations first (for structure analysis - no actual localization table yet)
                processRouteLocalizations(processedUpdated)

                _syncMessage.value = "Updating routes..."
                val entities = processedUpdated.map { it.toEntity() }

                // Insert entities (no localization table for routes yet)
                database.routeDao().insertRoutes(entities)
                completedOperations += processedUpdated.size
                Log.d(TAG, "Updated ${processedUpdated.size} routes")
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
                _syncProgress.value = _syncProgress.value + (completedOperations * progressIncrement)
            }
        }
    }

    /**
     * Generic JSON field extractor with null safety
     */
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

            val targetElement = if (extractField != null) {
                currentElement?.asJsonObject?.get(extractField)
            } else {
                currentElement
            }

            if (targetElement?.isJsonNull == true) null else targetElement?.asString
        } catch (e: Exception) {
            Log.w(TAG, "Error extracting JSON field '$fieldPath${extractField?.let { ".$it" } ?: ""}' for entity $entityId: ${e.message}")
            null
        }
    }

    /**
     * Generic JSON integer field extractor with null safety
     */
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

            val targetElement = if (extractField != null) {
                currentElement?.asJsonObject?.get(extractField)
            } else {
                currentElement
            }

            if (targetElement?.isJsonNull == true) null else targetElement?.asInt
        } catch (e: Exception) {
            Log.w(TAG, "Error extracting JSON int field '$fieldPath${extractField?.let { ".$it" } ?: ""}' for entity $entityId: ${e.message}")
            null
        }
    }

    /**
     * Generic localization processor
     */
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
                val (entityId, localizedDataField) = when (entity) {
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
                        val localization = localizationBuilder(entity, actualLangCode, langData.asJsonObject)
                        localization?.let { localizations.add(it) }
                    } else {
                        Log.w(TAG, "❌ LangData is not a JsonObject for $actualLangCode in $entityType $entityId")
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value = "Processing ${entityType} localizations... ($processedCount/$totalEntities)"
                }

            } catch (e: Exception) {
                val entityId = when (entity) {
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

    /**
     * Perform sync - exactly like WatermelonDB's synchronize()
     */
    suspend fun synchronize(): Result<SyncResult> {
        return try {
            _syncState.value = SyncState.SYNCING
            _syncProgress.value = 0f
            _syncMessage.value = "Connecting to server..."
            Log.i(TAG, "Starting sync...")

            val lastPulledAt = getConfigValue(SyncDatabase.LAST_PULLED_AT_KEY)?.toLongOrNull() ?: 0L

            _syncProgress.value = 10f
            _syncMessage.value = "Downloading peripheral data..."

            val response = api.pullChanges(
                lastPulledAt = lastPulledAt,
                schemaVersion = 1,
                accessToken = ApiConstants.API_TOKEN
            )

            if (response.isSuccessful) {
                val syncResponse = response.body()!!
                val changesApplied = countChanges(syncResponse.changes)

                Log.i(TAG, "Sync response received: ${syncResponse.changes}")
                Log.i(TAG, "Changes to apply: $changesApplied")

                // slice the changes to avoid processing too many at once

                _syncProgress.value = 30f
                _syncMessage.value = "Processing localizations..."

                // Apply changes to database AND process localizations
                var changes = syncResponse.changes
//                val SIZE = 2 // Limit to 1000 changes per type to avoid memory issues
//                if ((changes.peripherals?.created?.size ?: 0) > SIZE) {
//                    changes = changes.copy(
//                        peripherals = changes.peripherals?.copy(
//                            created = changes.peripherals.created.take(SIZE),
//                            updated = changes.peripherals.updated.take(SIZE),
//                            deleted = changes.peripherals.deleted.take(SIZE)
//                        )
//                    )
//                }
//
//                if ((changes.artifacts?.created?.size ?: 0) > SIZE) {
//                    changes = changes.copy(
//                        artifacts = changes.artifacts?.copy(
//                            created = changes.artifacts.created.take(SIZE),
//                            updated = changes.artifacts.updated.take(SIZE),
//                            deleted = changes.artifacts.deleted.take(SIZE)
//                        )
//                    )
//                }
//
//                if ((changes.sections?.created?.size ?: 0) > SIZE) {
//                    changes = changes.copy(
//                        sections = changes.sections?.copy(
//                            created = changes.sections.created.take(SIZE),
//                            updated = changes.sections.updated.take(SIZE),
//                            deleted = changes.sections.deleted.take(SIZE)
//                        )
//                    )
//                }

                applyChanges(changes)

                _syncProgress.value = 80f
                _syncMessage.value = "Updating database..."

                // Update last pulled timestamp
                database.appConfigDao().setConfig(
                    AppConfig(SyncDatabase.LAST_PULLED_AT_KEY, syncResponse.timestamp.toString())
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
                database.appConfigDao().setConfigs(
                    configChanges.created.map { it.toEntity() }
                )
                Log.d(TAG, "Created ${configChanges.created.size} app configs")
            }

            if (configChanges.updated.isNotEmpty()) {
                database.appConfigDao().setConfigs(
                    configChanges.updated.map { it.toEntity() }
                )
                Log.d(TAG, "Updated ${configChanges.updated.size} app configs")
            }

            if (configChanges.deleted.isNotEmpty()) {
                configChanges.deleted.forEach { key ->
                    database.appConfigDao().deleteConfig(key)
                }
                Log.d(TAG, "Deleted ${configChanges.deleted.size} app configs")
            }
        }
    }

    /**
     * Process peripheral localizations and return the localization entities
     */
    private suspend fun processPeripheralLocalizationsAndReturn(peripherals: List<PeripheralData>): List<PeripheralLocalization> {
        if (peripherals.isEmpty()) return emptyList()

        val localizations = mutableListOf<PeripheralLocalization>()
        var processedCount = 0
        val totalEntities = peripherals.size

        peripherals.forEach { peripheral ->
            try {
                if (peripheral.localizedData.isNullOrBlank() || peripheral.localizedData == "null") {
                    Log.w(TAG, "Skipping peripheral ${peripheral.id} - localizedData is null or empty")
                    processedCount++
                    return@forEach
                }

                val localizedData = gson.fromJson(peripheral.localizedData, JsonObject::class.java)

                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)

                    if (langData?.isJsonObject == true) {
                        // Extract description data
                        val descriptionText = safeExtractJsonField(langData.asJsonObject, "description", "text", peripheral.id)
                        val descriptionAudioUrl = safeExtractJsonField(langData.asJsonObject, "description", "audio", peripheral.id)
                        val descriptionVideoUrl = safeExtractJsonField(langData.asJsonObject, "description", "video", peripheral.id)
                        val audioDuration = safeExtractJsonInt(langData.asJsonObject, "description", "audio_duration", peripheral.id)
                        // Extract welcoming data
                        val welcomingText = safeExtractJsonField(langData.asJsonObject, "welcoming", "text", peripheral.id)
                        val welcomingAudioUrl = safeExtractJsonField(langData.asJsonObject, "welcoming", "audio", peripheral.id)
                        // Extract suggestions array
                        val suggestionsJson = try {
                            val suggestionsElement = langData.asJsonObject.get("suggestions")
                            if (suggestionsElement?.isJsonNull == true) null else suggestionsElement?.asJsonArray?.toString()
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting suggestions: ${e.message}")
                            null
                        }
                        // Download audio and update URL (ensure IO dispatcher)
                        val localDescriptionAudioUrl = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            downloadAndSaveFile(context, descriptionAudioUrl, peripheral.id, actualLangCode, "audio", "peripheral")
                        }
                        val localWelcomingAudioUrl = welcomingAudioUrl
                        // log the localization data for debugging
                        Log.d(TAG, "Processing localization for peripheral ${peripheral.id} in language $actualLangCode: " +
                                "descriptionAudioUrl=$localDescriptionAudioUrl, " +
                                "welcomingAudioUrl=$localWelcomingAudioUrl, suggestionsJson=$suggestionsJson")
                        // Format duration for UI display
                        val durationString = audioDuration?.let {
                            "${it / 60} phút ${it % 60} giây"
                        } ?: "2 phút 27 giây"

                        val localization = PeripheralLocalization(
                            id = "${peripheral.id}_${actualLangCode}",
                            peripheralId = peripheral.id,
                            languageCode = actualLangCode,
                            name = safeExtractJsonField(langData.asJsonObject, "name", entityId = peripheral.id) ?: "",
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
                            createdAt = peripheral.createdAt ?: System.currentTimeMillis(),
                            updatedAt = peripheral.updatedAt ?: System.currentTimeMillis()
                        )
                        localizations.add(localization)
                    } else {
                        Log.w(TAG, "❌ LangData is not a JsonObject for $actualLangCode in peripheral ${peripheral.id}")
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value = "Processing peripheral localizations... ($processedCount/$totalEntities)"
                }

            } catch (e: Exception) {
                Log.w(TAG, "Failed to process localization for peripheral ${peripheral.id}: ${e.message}")
                e.printStackTrace()
                processedCount++
            }
        }

        Log.d(TAG, "Processed ${localizations.size} peripheral localizations")
        return localizations
    }

    /**
     * Process peripheral localizations using generic processor (LEGACY - kept for compatibility)
     */
    private suspend fun processPeripheralLocalizations(peripherals: List<PeripheralData>) {
        processLocalizations(
            entities = peripherals,
            entityType = "peripheral",
            localizationBuilder = { entity, langCode, langData ->
                val peripheral = entity as PeripheralData
                // Extract description data
                val descriptionText = safeExtractJsonField(langData, "description", "text", peripheral.id)
                val descriptionAudioUrl = safeExtractJsonField(langData, "description", "audio", peripheral.id)
                val descriptionVideoUrl = safeExtractJsonField(langData, "description", "video", peripheral.id)
                val audioDuration = safeExtractJsonInt(langData, "description", "audio_duration", peripheral.id)
                // Extract welcoming data
                val welcomingText = safeExtractJsonField(langData, "welcoming", "text", peripheral.id)
                val welcomingAudioUrl = safeExtractJsonField(langData, "welcoming", "audio", peripheral.id)
                // Extract suggestions array
                val suggestionsJson = try {
                    val suggestionsElement = langData.get("suggestions")
                    if (suggestionsElement?.isJsonNull == true) null else suggestionsElement?.asJsonArray?.toString()
                } catch (e: Exception) {
                    Log.w(TAG, "Error extracting suggestions: ${e.message}")
                    null
                }
                // Download audio and update URL (ensure IO dispatcher)
                val localDescriptionAudioUrl = kotlinx.coroutines.runBlocking {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        downloadAndSaveFile(context, descriptionAudioUrl, peripheral.id, langCode, "audio", "peripheral")
                    }
                }
//                val localWelcomingAudioUrl = kotlinx.coroutines.runBlocking {
//                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
//                        downloadAndSaveFile(context, welcomingAudioUrl, peripheral.id, langCode, "audio", "peripheral_welcoming")
//                    }
//                }
                val localWelcomingAudioUrl = welcomingAudioUrl
                // log the localization data for debugging
                Log.d(TAG, "Processing localization for peripheral ${peripheral.id} in language $langCode: " +
                        "descriptionAudioUrl=$localDescriptionAudioUrl, " +
                        "welcomingAudioUrl=$localWelcomingAudioUrl, suggestionsJson=$suggestionsJson")
                // Format duration for UI display
                val durationString = audioDuration?.let {
                    "${it / 60} phút ${it % 60} giây"
                } ?: "2 phút 27 giây"
                PeripheralLocalization(
                    id = "${peripheral.id}_${langCode}",
                    peripheralId = peripheral.id,
                    languageCode = langCode,
                    name = safeExtractJsonField(langData, "name", entityId = peripheral.id) ?: "",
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
                    createdAt = peripheral.createdAt ?: System.currentTimeMillis(),
                    updatedAt = peripheral.updatedAt ?: System.currentTimeMillis()
                )
            },
            insertLocalizations = { localizations ->
                database.peripheralLocalizationDao().insertLocalizations(localizations)
            }
        )
    }

    /**
     * Process artifact localizations and return the localization entities
     */
    private suspend fun processArtifactLocalizationsAndReturn(artifacts: List<ArtifactData>): List<ArtifactLocalization> {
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
                        val descriptionAudioUrl = safeExtractJsonField(langData.asJsonObject, "description", "audio", artifact.id)
                        val descriptionVideoUrl = safeExtractJsonField(langData.asJsonObject, "description", "video", artifact.id)

                        val localDescriptionAudioUrl = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            downloadAndSaveFile(context, descriptionAudioUrl, artifact.id, actualLangCode, "audio", "artifact")
                        }
                        val localDescriptionVideoUrl = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            downloadAndSaveFile(context, descriptionVideoUrl, artifact.id, actualLangCode, "video", "artifact")
                        }

                        val localization = ArtifactLocalization(
                            id = "${artifact.id}_${actualLangCode}",
                            artifactId = artifact.id,
                            languageCode = actualLangCode,
                            title = safeExtractJsonField(langData.asJsonObject, "name", entityId = artifact.id) ?: "",
                            description = safeExtractJsonField(langData.asJsonObject, "description", "text", artifact.id),
                            descriptionAudioUrl = localDescriptionAudioUrl,
                            descriptionVideoUrl = localDescriptionVideoUrl,
                            descriptionAudioDuration = safeExtractJsonInt(langData.asJsonObject, "description", "audio_duration", artifact.id),
                            createdAt = artifact.createdAt ?: System.currentTimeMillis(),
                            updatedAt = artifact.updatedAt ?: System.currentTimeMillis()
                        )
                        localizations.add(localization)
                    } else {
                        Log.w(TAG, "❌ LangData is not a JsonObject for $actualLangCode in artifact ${artifact.id}")
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value = "Processing artifact localizations... ($processedCount/$totalEntities)"
                }

            } catch (e: Exception) {
                Log.w(TAG, "Failed to process localization for artifact ${artifact.id}: ${e.message}")
                e.printStackTrace()
                processedCount++
            }
        }

        Log.d(TAG, "Processed ${localizations.size} artifact localizations")
        return localizations
    }

    /**
     * Process artifact localizations using generic processor (LEGACY - kept for compatibility)
     */
    private suspend fun processArtifactLocalizations(artifacts: List<ArtifactData>) {
        processLocalizations(
            entities = artifacts,
            entityType = "artifact",
            localizationBuilder = { entity, langCode, langData ->
                val artifact = entity as ArtifactData
                val descriptionAudioUrl = safeExtractJsonField(langData, "description", "audio", artifact.id)
                val descriptionVideoUrl = safeExtractJsonField(langData, "description", "video", artifact.id)
                val localDescriptionAudioUrl = kotlinx.coroutines.runBlocking {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        downloadAndSaveFile(context, descriptionAudioUrl, artifact.id, langCode, "audio", "artifact")
                    }
                }
                val localDescriptionVideoUrl = kotlinx.coroutines.runBlocking {
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                        downloadAndSaveFile(context, descriptionVideoUrl, artifact.id, langCode, "video", "artifact")
                    }
                }
                ArtifactLocalization(
                    id = "${artifact.id}_${langCode}",
                    artifactId = artifact.id,
                    languageCode = langCode,
                    title = safeExtractJsonField(langData, "name", entityId = artifact.id) ?: "",
                    description = safeExtractJsonField(langData, "description", "text", artifact.id),
                    descriptionAudioUrl = localDescriptionAudioUrl,
                    descriptionVideoUrl = localDescriptionVideoUrl,
                    descriptionAudioDuration = safeExtractJsonInt(langData, "description", "audio_duration", artifact.id),
                    createdAt = artifact.createdAt ?: System.currentTimeMillis(),
                    updatedAt = artifact.updatedAt ?: System.currentTimeMillis()
                )
            },
            insertLocalizations = { localizations ->
                database.artifactLocalizationDao().insertLocalizations(localizations)
            }
        )
    }

    /**
     * Process section localizations and return the localization entities
     */
    private suspend fun processSectionLocalizationsAndReturn(sections: List<SectionData>): List<SectionLocalization> {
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
                        val welcomingAudioUrl = safeExtractJsonField(langData.asJsonObject, "welcoming", "audio", section.id)
                        val localWelcomingAudioUrl = welcomingAudioUrl // Keep as original URL for now

                        val localization = SectionLocalization(
                            id = "${section.id}_${actualLangCode}",
                            sectionId = section.id,
                            languageCode = actualLangCode,
                            name = safeExtractJsonField(langData.asJsonObject, "name", entityId = section.id) ?: "",
                            description = safeExtractJsonField(langData.asJsonObject, "description", entityId = section.id),
                            welcomingText = safeExtractJsonField(langData.asJsonObject, "welcoming", "text", section.id),
                            welcomingAudioUrl = localWelcomingAudioUrl,
                            createdAt = section.createdAt ?: System.currentTimeMillis(),
                            updatedAt = section.updatedAt ?: System.currentTimeMillis()
                        )
                        localizations.add(localization)
                    } else {
                        Log.w(TAG, "❌ LangData is not a JsonObject for $actualLangCode in section ${section.id}")
                    }
                }

                processedCount++

                // Update progress for localization processing
                if (totalEntities > 0) {
                    val progressIncrement = (2f / totalEntities) // 2% for localization processing
                    _syncProgress.value = _syncProgress.value + progressIncrement
                    _syncMessage.value = "Processing section localizations... ($processedCount/$totalEntities)"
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
     * Process section localizations using generic processor (LEGACY - kept for compatibility)
     */
    private suspend fun processSectionLocalizations(sections: List<SectionData>) {
        processLocalizations(
            entities = sections,
            entityType = "section",
            localizationBuilder = { entity, langCode, langData ->
                val section = entity as SectionData
                val welcomingAudioUrl = safeExtractJsonField(langData, "welcoming", "audio", section.id)
//                val localWelcomingAudioUrl = kotlinx.coroutines.runBlocking {
//                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
//                        downloadAndSaveFile(context, welcomingAudioUrl, section.id, langCode, "audio", "section")
//                    }
//                }
                val localWelcomingAudioUrl = welcomingAudioUrl
                SectionLocalization(
                    id = "${section.id}_${langCode}",
                    sectionId = section.id,
                    languageCode = langCode,
                    name = safeExtractJsonField(langData, "name", entityId = section.id) ?: "",
                    description = safeExtractJsonField(langData, "description", entityId = section.id),
                    welcomingText = safeExtractJsonField(langData, "welcoming", "text", section.id),
                    welcomingAudioUrl = localWelcomingAudioUrl,
                    createdAt = section.createdAt ?: System.currentTimeMillis(),
                    updatedAt = section.updatedAt ?: System.currentTimeMillis()
                )
            },
            insertLocalizations = { localizations ->
                database.sectionLocalizationDao().insertLocalizations(localizations)
            }
        )
    }

    /**
     * Process route localizations (just for structure analysis)
     */
    private suspend fun processRouteLocalizations(routes: List<RouteData>) {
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
                        // Example: download audio/video if present
                        val descriptionAudioUrl = safeExtractJsonField(langData.asJsonObject, "description", "audio", route.id)
                        val descriptionVideoUrl = safeExtractJsonField(langData.asJsonObject, "description", "video", route.id)
                        val localDescriptionAudioUrl = kotlinx.coroutines.runBlocking {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                downloadAndSaveFile(context, descriptionAudioUrl, route.id, firstLang, "audio", "route")
                            }
                        }
                        val localDescriptionVideoUrl = kotlinx.coroutines.runBlocking {
                            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                                downloadAndSaveFile(context, descriptionVideoUrl, route.id, firstLang, "video", "route")
                            }
                        }
                        Log.d(TAG, "Route $firstLang: local audio=$localDescriptionAudioUrl, local video=$localDescriptionVideoUrl")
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

    /**
     * Get all peripherals (for UI)
     */
    fun getAllPeripherals() = database.peripheralDao().getAllPeripherals()

    /**
     * NEW: Get localized peripherals by floor
     */
    suspend fun getLocalizedPeripheralsByFloor(floor: Int, languageCode: String) =
        database.peripheralLocalizationDao().getLocalizedPeripheralsByFloor(floor, languageCode)

    /**
     * Get peripheral by MAC address
     */
    suspend fun getPeripheralByMac(macAddress: String) =
        database.peripheralDao().getPeripheralByMac(macAddress)

    /**
     * Get peripherals by floor
     */
    suspend fun getPeripheralsByFloor(floor: Int) =
        database.peripheralDao().getPeripheralsByFloor(floor)

    /**
     * Get all localized peripherals
     */
    suspend fun getAllLocalizedPeripherals(languageCode: String) =
        database.peripheralLocalizationDao().getAllLocalizedPeripherals(languageCode)

    /**
     * Get all sections
     */
    suspend fun getAllSections() = database.sectionDao().getAllSections()

    /**
     * Get sections by floor
     */
    suspend fun getSectionsByFloor(floor: Int) =
        database.sectionDao().getSectionsByFloor(floor)

    /**
     * Get localized sections by floor
     */
    suspend fun getLocalizedSectionsByFloor(floor: Int, languageCode: String) =
        database.sectionLocalizationDao().getLocalizedSectionsByFloor(floor, languageCode)

    suspend fun getAllLocalizedSections(languageCode: String) =
        database.sectionLocalizationDao().getAllLocalizedSections(languageCode)

    /**
     * Get all routes
     */
    suspend fun getAllRoutes() = database.routeDao().getAllRoutes()

    /**
     * Get all artifacts
     */
    suspend fun getAllArtifacts() = database.artifactDao().getAllArtifacts()

    /**
     * Get artifacts by peripheral ID
     */
    suspend fun getArtifactsByPeripheralId(peripheralId: String) =
        database.artifactDao().getArtifactsByPeripheralId(peripheralId)

    /**
     * Get localized artifacts
     */
    suspend fun getLocalizedArtifacts(languageCode: String) =
        database.artifactLocalizationDao().getAllLocalizedArtifacts(languageCode)

    /**
     * Get app config value
     */
    suspend fun getConfigValue(key: String) =
        database.appConfigDao().getConfigValue(key)

    /**
     * Clear all data (for fresh sync)
     */
    suspend fun clearAllData() {
        database.peripheralDao().deleteAll()
        database.artifactDao().deleteAll()
        database.sectionDao().deleteAll()
        database.routeDao().deleteAll()
        database.appConfigDao().deleteConfig(SyncDatabase.LAST_PULLED_AT_KEY)
    }

    /**
     * Download images for peripherals and return updated entities with local URLs
     */
    private suspend fun downloadImagesForPeripherals(entities: List<PeripheralData>): List<PeripheralData> {
        if (!isSyncFile) return entities
        if (entities.isEmpty()) return entities

        var downloadedCount = 0
        val totalImages = entities.sumOf { peripheral ->
            var count = 0
            if (!peripheral.thumbnailSrc.isNullOrBlank() && peripheral.thumbnailSrc.startsWith("http")) count++
            if (!peripheral.imgSrcList.isNullOrBlank() && peripheral.imgSrcList.startsWith("http")) count++
            count
        }

        return entities.map { peripheral ->
            try {
                var updatedImgSrcList = peripheral.imgSrcList
                var updatedThumbnailSrc = peripheral.thumbnailSrc

                // Download main image if available
                peripheral.imgSrcList?.let { imgSrcList ->
                    if (imgSrcList.isNotBlank() && imgSrcList.startsWith("http")) {
                        updatedImgSrcList = downloadAndSaveFile(context, imgSrcList, peripheral.id, "default", "image", "peripheral")
                        downloadedCount++
                        updateImageDownloadProgress(downloadedCount, totalImages, "peripheral")
                    }
                }

                // Download thumbnail if available
                peripheral.thumbnailSrc?.let { thumbnailSrc ->
                    if (thumbnailSrc.isNotBlank() && thumbnailSrc.startsWith("http")) {
                        updatedThumbnailSrc = downloadAndSaveFile(context, thumbnailSrc, peripheral.id, "default", "thumbnail", "peripheral")
                        downloadedCount++
                        updateImageDownloadProgress(downloadedCount, totalImages, "peripheral")
                    }
                }

                // Return updated peripheral with local file paths
                peripheral.copy(
                    imgSrcList = updatedImgSrcList,
                    thumbnailSrc = updatedThumbnailSrc
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to download images for peripheral ${peripheral.id}: ${e.message}")
                peripheral // Return original if download fails
            }
        }
    }

    /**
     * Download images for artifacts and return updated entities with local URLs
     */
    private suspend fun downloadImagesForArtifacts(entities: List<ArtifactData>): List<ArtifactData> {
        if (!isSyncFile) return entities
        if (entities.isEmpty()) return entities

        var downloadedCount = 0
        val totalImages = entities.sumOf { artifact ->
            var count = 0
            if (!artifact.thumbnailSrc.isNullOrBlank() && artifact.thumbnailSrc.startsWith("http")) count++
            if (!artifact.imgSrcList.isNullOrBlank() && artifact.imgSrcList.startsWith("http")) count++
            count
        }

        return entities.map { artifact ->
            try {
                var updatedImgSrcList = artifact.imgSrcList
                var updatedThumbnailSrc = artifact.thumbnailSrc

                // Download main image if available
                artifact.imgSrcList?.let { imgSrcList ->
                    if (imgSrcList.isNotBlank() && imgSrcList.startsWith("http")) {
                        updatedImgSrcList = downloadAndSaveFile(context, imgSrcList, artifact.id, "default", "image", "artifact")
                        downloadedCount++
                        updateImageDownloadProgress(downloadedCount, totalImages, "artifact")
                    }
                }

                // Download thumbnail if available
                artifact.thumbnailSrc?.let { thumbnailSrc ->
                    if (thumbnailSrc.isNotBlank() && thumbnailSrc.startsWith("http")) {
                        updatedThumbnailSrc = downloadAndSaveFile(context, thumbnailSrc, artifact.id, "default", "thumbnail", "artifact")
                        downloadedCount++
                        updateImageDownloadProgress(downloadedCount, totalImages, "artifact")
                    }
                }

                // Return updated artifact with local file paths
                artifact.copy(
                    imgSrcList = updatedImgSrcList,
                    thumbnailSrc = updatedThumbnailSrc
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to download images for artifact ${artifact.id}: ${e.message}")
                artifact // Return original if download fails
            }
        }
    }

    /**
     * Download images for sections and return updated entities with local URLs
     */
    private suspend fun downloadImagesForSections(entities: List<SectionData>): List<SectionData> {
        if (!isSyncFile) return entities
        if (entities.isEmpty()) return entities

        var downloadedCount = 0
        val totalImages = entities.sumOf { section ->
            var count = 0
            if (!section.img.isNullOrBlank() && section.img.startsWith("http")) count++
            count
        }

        return entities.map { section ->
            try {
                var updatedImg = section.img

                // Download main image if available
                section.img?.let { img ->
                    if (img.isNotBlank() && img.startsWith("http")) {
                        updatedImg = downloadAndSaveFile(context, img, section.id, "default", "image", "section")
                        downloadedCount++
                        updateImageDownloadProgress(downloadedCount, totalImages, "section")
                    }
                }

                // Return updated section with local file path
                section.copy(img = updatedImg)
            } catch (e: Exception) {
                Log.w(TAG, "Failed to download images for section ${section.id}: ${e.message}")
                section // Return original if download fails
            }
        }
    }

    /**
     * Download images for routes and return updated entities with local URLs
     */
    private suspend fun downloadImagesForRoutes(entities: List<RouteData>): List<RouteData> {
        if (!isSyncFile) return entities
        if (entities.isEmpty()) return entities

        var downloadedCount = 0
        val totalImages = entities.sumOf { route ->
            var count = 0
            // Routes don't have image fields in the current data structure
            count
        }

        // Routes don't have image fields in the current data structure
        // This function is kept for future extensibility
        return if (totalImages > 0) {
            entities.map { route ->
                try {
                    // Future: Add image download logic when route images are available
                    route
                } catch (e: Exception) {
                    Log.w(TAG, "Failed to download images for route ${route.id}: ${e.message}")
                    route // Return original if download fails
                }
            }
        } else {
            entities // Return original entities if no images to download
        }
    }

    /**
     * Update progress for image downloads
     */
    private fun updateImageDownloadProgress(downloadedCount: Int, totalImages: Int, entityType: String) {
        if (totalImages > 0) {
            val progressIncrement = (2f / totalImages) // 2% for image downloads
            _syncProgress.value = _syncProgress.value + progressIncrement
            _syncMessage.value = "Downloading ${entityType} images... ($downloadedCount/$totalImages)"
        }
    }
}

/**
 * Sync states
 */
enum class SyncState {
    IDLE,
    SYNCING,
    COMPLETED,
    FAILED
}

/**
 * Sync result
 */
data class SyncResult(
    val success: Boolean,
    val timestamp: Long,
    val changesApplied: Int
)