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
    private val api: SyncApi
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

    // JSON processor for localization data
    private val gson = Gson()

    // Reusable file downloader for audio/video
    private fun downloadAndSaveFile(context: Context, url: String?, entityId: String, langCode: String, type: String, prefix: String): String? {
        if (url.isNullOrBlank() || !url.startsWith("http")) return url
        return try {
            val ext = when (type) {
                "audio" -> ".mp3"
                "video" -> ".mp4"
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
     * Generic database change handler for entity types
     */
    private suspend fun <T> applyEntityChanges(
        changes: TableChanges<*>?,
        entityName: String,
        convertToEntity: (Any) -> T,
        insertEntities: suspend (List<T>) -> Unit,
        deleteEntities: suspend (List<String>) -> Unit,
        processLocalizations: suspend (List<Any>) -> Unit = {}
    ) {
        changes?.let { tableChanges ->
            if (tableChanges.created.isNotEmpty()) {
                val nonNullCreated = tableChanges.created.filterNotNull()
                val entities = nonNullCreated.map { convertToEntity(it) }

                insertEntities(entities)
                processLocalizations(nonNullCreated)
                Log.d(TAG, "Created ${nonNullCreated.size} $entityName + localizations")
            }

            if (tableChanges.updated.isNotEmpty()) {
                val nonNullUpdated = tableChanges.updated.filterNotNull()
                val entities = nonNullUpdated.map { convertToEntity(it) }
                insertEntities(entities)
                processLocalizations(nonNullUpdated)
                Log.d(TAG, "Updated ${nonNullUpdated.size} $entityName + localizations")
            }

            if (tableChanges.deleted.isNotEmpty()) {
                deleteEntities(tableChanges.deleted)
                Log.d(TAG, "Deleted ${tableChanges.deleted.size} $entityName + localizations")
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
        val localizations = mutableListOf<T>()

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
            }
        }

        if (localizations.isNotEmpty()) {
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
            Log.i(TAG, "Starting sync...")

            val lastPulledAt = getConfigValue(SyncDatabase.LAST_PULLED_AT_KEY)?.toLongOrNull() ?: 0L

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

                // Apply changes to database AND process localizations
                applyChanges(syncResponse.changes)

                // Update last pulled timestamp
                database.appConfigDao().setConfig(
                    AppConfig(SyncDatabase.LAST_PULLED_AT_KEY, syncResponse.timestamp.toString())
                )

                _syncState.value = SyncState.COMPLETED
                Log.i(TAG, "Sync completed successfully. Changes applied: $changesApplied")

                Result.success(SyncResult(true, syncResponse.timestamp, changesApplied))
            } else {
                _syncState.value = SyncState.FAILED
                Log.e(TAG, "Sync failed: ${response.errorBody()?.string()}")
                Result.failure(Exception("Sync failed: ${response.code()}"))
            }
        } catch (e: Exception) {
            _syncState.value = SyncState.FAILED
            Log.e(TAG, "Sync error", e)
            Result.failure(e)
        }
    }

    private suspend fun applyChanges(changes: SyncChanges) {
        Log.i(TAG, "Applying changes to local database...")

        // Apply peripherals changes + process localizations
        applyEntityChanges(
            changes = changes.peripherals,
            entityName = "peripherals",
            convertToEntity = { (it as PeripheralData).toEntity() },
            insertEntities = { entities -> database.peripheralDao().insertPeripherals(entities) },
            deleteEntities = { ids -> database.peripheralDao().deletePeripherals(ids) },
            processLocalizations = { entities -> processPeripheralLocalizations(entities.filterIsInstance<PeripheralData>()) }
        )

        // Apply artifacts changes + process localizations
        applyEntityChanges(
            changes = changes.artifacts,
            entityName = "artifacts",
            convertToEntity = { (it as ArtifactData).toEntity() },
            insertEntities = { entities -> database.artifactDao().insertArtifacts(entities) },
            deleteEntities = { ids -> database.artifactDao().deleteArtifacts(ids) },
            processLocalizations = { entities -> processArtifactLocalizations(entities.filterIsInstance<ArtifactData>()) }
        )

        // Apply sections changes + process localizations
        applyEntityChanges(
            changes = changes.sections,
            entityName = "sections",
            convertToEntity = { (it as SectionData).toEntity() },
            insertEntities = { entities -> database.sectionDao().insertSections(entities) },
            deleteEntities = { ids -> database.sectionDao().deleteSections(ids) },
            processLocalizations = { entities -> processSectionLocalizations(entities.filterIsInstance<SectionData>()) }
        )

        // Apply routes changes + check localization structure
        applyEntityChanges(
            changes = changes.routes,
            entityName = "routes",
            convertToEntity = { (it as RouteData).toEntity() },
            insertEntities = { entities -> database.routeDao().insertRoutes(entities) },
            deleteEntities = { ids -> database.routeDao().deleteRoutes(ids) },
            processLocalizations = { entities -> processRouteLocalizations(entities.filterIsInstance<RouteData>()) }
        )

        // Apply app config changes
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
     * Process peripheral localizations using generic processor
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
     * Process artifact localizations using generic processor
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
     * Process section localizations using generic processor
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