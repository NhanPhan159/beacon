package com.example.dnm_beacon.sync

import android.content.Context
import android.util.Log
import androidx.room.Room
import com.example.dnm_beacon.config.ApiConstants
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.sync.database.*
import com.google.gson.Gson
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
        changes.peripherals?.let { peripheralChanges ->
            if (peripheralChanges.created.isNotEmpty()) {
                val peripherals = peripheralChanges.created.map { it.toEntity() }
                database.peripheralDao().insertPeripherals(peripherals)
                
                // Process localizations for created peripherals
                processPeripheralLocalizations(peripheralChanges.created)
                Log.d(TAG, "Created ${peripheralChanges.created.size} peripherals + localizations")
            }

            if (peripheralChanges.updated.isNotEmpty()) {
                val peripherals = peripheralChanges.updated.map { it.toEntity() }
                database.peripheralDao().insertPeripherals(peripherals)
                
                // Process localizations for updated peripherals
                processPeripheralLocalizations(peripheralChanges.updated)
                Log.d(TAG, "Updated ${peripheralChanges.updated.size} peripherals + localizations")
            }

            if (peripheralChanges.deleted.isNotEmpty()) {
                database.peripheralDao().deletePeripherals(peripheralChanges.deleted)
                // Foreign key constraint will automatically delete related localizations
                Log.d(TAG, "Deleted ${peripheralChanges.deleted.size} peripherals + localizations")
            }
        }

        // Apply artifacts changes + process localizations
        changes.artifacts?.let { artifactChanges ->
            if (artifactChanges.created.isNotEmpty()) {
                val artifacts = artifactChanges.created.map { it.toEntity() }
                database.artifactDao().insertArtifacts(artifacts)
                
                // Process localizations for created artifacts
                processArtifactLocalizations(artifactChanges.created)
                Log.d(TAG, "Created ${artifactChanges.created.size} artifacts + localizations")
            }

            if (artifactChanges.updated.isNotEmpty()) {
                val artifacts = artifactChanges.updated.map { it.toEntity() }
                database.artifactDao().insertArtifacts(artifacts)
                
                // Process localizations for updated artifacts
                processArtifactLocalizations(artifactChanges.updated)
                Log.d(TAG, "Updated ${artifactChanges.updated.size} artifacts + localizations")
            }

            if (artifactChanges.deleted.isNotEmpty()) {
                database.artifactDao().deleteArtifacts(artifactChanges.deleted)
                Log.d(TAG, "Deleted ${artifactChanges.deleted.size} artifacts + localizations")
            }
        }

        // Apply sections changes + process localizations
        changes.sections?.let { sectionChanges ->
            if (sectionChanges.created.isNotEmpty()) {
                val sections = sectionChanges.created.map { it.toEntity() }
                database.sectionDao().insertSections(sections)
                
                // Process localizations for created sections
                processSectionLocalizations(sectionChanges.created)
                Log.d(TAG, "Created ${sectionChanges.created.size} sections + localizations")
            }

            if (sectionChanges.updated.isNotEmpty()) {
                val sections = sectionChanges.updated.map { it.toEntity() }
                database.sectionDao().insertSections(sections)
                
                // Process localizations for updated sections
                processSectionLocalizations(sectionChanges.updated)
                Log.d(TAG, "Updated ${sectionChanges.updated.size} sections + localizations")
            }

            if (sectionChanges.deleted.isNotEmpty()) {
                database.sectionDao().deleteSections(sectionChanges.deleted)
                Log.d(TAG, "Deleted ${sectionChanges.deleted.size} sections + localizations")
            }
        }

        // Apply routes changes + check localization structure
        changes.routes?.let { routeChanges ->
            if (routeChanges.created.isNotEmpty()) {
                database.routeDao().insertRoutes(
                    routeChanges.created.map { it.toEntity() }
                )
                
                // Check route localization structure
                processRouteLocalizations(routeChanges.created)
                Log.d(TAG, "Created ${routeChanges.created.size} routes")
            }

            if (routeChanges.updated.isNotEmpty()) {
                database.routeDao().insertRoutes(
                    routeChanges.updated.map { it.toEntity() }
                )
                
                // Check route localization structure
                processRouteLocalizations(routeChanges.updated)
                Log.d(TAG, "Updated ${routeChanges.updated.size} routes")
            }

            if (routeChanges.deleted.isNotEmpty()) {
                database.routeDao().deleteRoutes(routeChanges.deleted)
                Log.d(TAG, "Deleted ${routeChanges.deleted.size} routes")
            }
        }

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
     * NEW: Process peripheral localizations during sync (NO UI BLOCKING!)
     */
    private suspend fun processPeripheralLocalizations(peripherals: List<PeripheralData>) {
        val localizations = mutableListOf<PeripheralLocalization>()
        
        peripherals.forEach { peripheral ->
            try {
                  // Check if localizedData is null or empty
                if (peripheral.localizedData.isNullOrBlank() || peripheral.localizedData == "null") {
                    Log.w(TAG, "Skipping peripheral ${peripheral.id} - localizedData is null or empty")
                    return@forEach
                }
                
                val localizedData = gson.fromJson(peripheral.localizedData, JsonObject::class.java)
                
                // Process each language variant found in the data (keep full language codes like vi-south, vi-north)
                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)
                    
                    if (langData?.isJsonObject == true) {
                        val langDataObj = langData.asJsonObject
                        
                        // Extract description data
                        val descriptionElement = langDataObj.get("description")
                        
                        val descriptionObj = descriptionElement?.asJsonObject
                        // Safe extraction with JsonNull handling
                        val descriptionText = try {
                            val textElement = descriptionObj?.get("text")
                            if (textElement?.isJsonNull == true) null else textElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting description text: ${e.message}")
                            null
                        }
                        
                        val descriptionAudioUrl = try {
                            val audioElement = descriptionObj?.get("audio")
                            if (audioElement?.isJsonNull == true) null else audioElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting audio URL: ${e.message}")
                            null
                        }
                        
                        val descriptionVideoUrl = try {
                            val videoElement = descriptionObj?.get("video")
                            if (videoElement?.isJsonNull == true) null else videoElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting video URL: ${e.message}")
                            null
                        }
                        
                        val audioDuration = try {
                            val durationElement = descriptionObj?.get("audio_duration")
                            if (durationElement?.isJsonNull == true) null else durationElement?.asInt
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting audio duration: ${e.message}")
                            null
                        }
                        
                        // Extract welcoming data with null safety
                        val welcomingObj = langDataObj.get("welcoming")?.asJsonObject
                        val welcomingText = try {
                            val textElement = welcomingObj?.get("text")
                            if (textElement?.isJsonNull == true) null else textElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting welcoming text: ${e.message}")
                            null
                        }
                        
                        val welcomingAudioUrl = try {
                            val audioElement = welcomingObj?.get("audio")
                            if (audioElement?.isJsonNull == true) null else audioElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting welcoming audio: ${e.message}")
                            null
                        }
                        
                        // Extract suggestions array with null safety
                        val suggestionsArray = try {
                            val suggestionsElement = langDataObj.get("suggestions")
                            if (suggestionsElement?.isJsonNull == true) null else suggestionsElement?.asJsonArray
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting suggestions: ${e.message}")
                            null
                        }
                        val suggestionsJson = suggestionsArray?.toString()
                        
                        // Format duration for UI display
                        val durationString = audioDuration?.let { 
                            "${it / 60} phút ${it % 60} giây" 
                        } ?: "2 phút 27 giây"
                        
                        val localization = PeripheralLocalization(
                            id = "${peripheral.id}_${actualLangCode}",
                            peripheralId = peripheral.id,
                            languageCode = actualLangCode, // Keep full language code (vi-south, vi-north, etc.)
                            name = langDataObj.get("name")?.asString ?: "",
                            sectionName = "", // Not available in current data structure
                            description = descriptionText,
                            descriptionAudioUrl = descriptionAudioUrl,
                            descriptionVideoUrl = descriptionVideoUrl,
                            descriptionAudioDuration = audioDuration,
                            welcomingText = welcomingText,
                            welcomingAudioUrl = welcomingAudioUrl,
                            suggestions = suggestionsJson,
                            duration = durationString,
                            createdAt = peripheral.createdAt ?: System.currentTimeMillis(),
                            updatedAt = peripheral.updatedAt ?: System.currentTimeMillis()
                        )
                        
                        localizations.add(localization)
                        
                    } else {
                        Log.w(TAG, "❌ LangData is not a JsonObject for $actualLangCode")
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to process localization for peripheral ${peripheral.id}: ${e.message}")
                e.printStackTrace()
            }
        }
        
        // Bulk insert all localizations
        if (localizations.isNotEmpty()) {
            database.peripheralLocalizationDao().insertLocalizations(localizations)
            Log.d(TAG, "Processed ${localizations.size} peripheral localizations")
        }
    }

    /**
     * NEW: Process artifact localizations during sync
     */
    private suspend fun processArtifactLocalizations(artifacts: List<ArtifactData>) {
        val localizations = mutableListOf<ArtifactLocalization>()
        
        artifacts.forEach { artifact ->
            try {
                val localizedData = gson.fromJson(artifact.localizedData, JsonObject::class.java)
                
                // Process each language variant found in the data
                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)
                    
                    if (langData?.isJsonObject == true) {
                        val langDataObj = langData.asJsonObject
                        
                        // Safe extraction of name with null safety
                        val name = try {
                            val nameElement = langDataObj.get("name")
                            if (nameElement?.isJsonNull == true) null else nameElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting artifact name: ${e.message}")
                            null
                        }
                        
                        // Extract description data
                        val descriptionElement = langDataObj.get("description")
                        val descriptionObj = descriptionElement?.asJsonObject
                        
                        // Safe extraction of description fields
                        val descriptionText = try {
                            val textElement = descriptionObj?.get("text")
                            if (textElement?.isJsonNull == true) null else textElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting artifact description text: ${e.message}")
                            null
                        }
                        
                        val descriptionAudioUrl = try {
                            val audioElement = descriptionObj?.get("audio")
                            if (audioElement?.isJsonNull == true) null else audioElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting artifact audio URL: ${e.message}")
                            null
                        }
                        
                        val descriptionVideoUrl = try {
                            val videoElement = descriptionObj?.get("video")
                            if (videoElement?.isJsonNull == true) null else videoElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting artifact video URL: ${e.message}")
                            null
                        }
                        
                        val audioDuration = try {
                            val durationElement = descriptionObj?.get("audio_duration")
                            if (durationElement?.isJsonNull == true) null else durationElement?.asInt
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting artifact audio duration: ${e.message}")
                            null
                        }
                        
                        localizations.add(
                            ArtifactLocalization(
                                id = "${artifact.id}_${actualLangCode}",
                                artifactId = artifact.id,
                                languageCode = actualLangCode,
                                title = name ?: "",
                                description = descriptionText,
                                descriptionAudioUrl = descriptionAudioUrl,
                                descriptionVideoUrl = descriptionVideoUrl,
                                descriptionAudioDuration = audioDuration,
                                createdAt = artifact.createdAt ?: System.currentTimeMillis(),
                                updatedAt = artifact.updatedAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to process localization for artifact ${artifact.id}: ${e.message}")
            }
        }
        
        if (localizations.isNotEmpty()) {
            database.artifactLocalizationDao().insertLocalizations(localizations)
            Log.d(TAG, "Processed ${localizations.size} artifact localizations")
        }
    }

    /**
     * NEW: Process route localizations during sync (just for structure analysis)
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
                        Log.d(TAG, "Sample language ($firstLang) structure: $langData")
                    }
                } else {
                    Log.d(TAG, "Route has no localized data")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to analyze route localization for ${route.id}: ${e.message}")
            }
        }
    }

    /**
     * NEW: Process section localizations during sync
     */
    private suspend fun processSectionLocalizations(sections: List<SectionData>) {
        val localizations = mutableListOf<SectionLocalization>()
        
        sections.forEach { section ->
            try {
                val localizedData = gson.fromJson(section.localizedData, JsonObject::class.java)
                
                // Process each language variant found in the data
                localizedData?.keySet()?.forEach { actualLangCode ->
                    val langData = localizedData.get(actualLangCode)
                    
                    if (langData?.isJsonObject == true) {
                        val langDataObj = langData.asJsonObject
                        
                        // Safe extraction of name with null safety
                        val name = try {
                            val nameElement = langDataObj.get("name")
                            if (nameElement?.isJsonNull == true) null else nameElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting section name: ${e.message}")
                            null
                        }
                        
                        // Safe extraction of description (direct string, not object)
                        val description = try {
                            val descriptionElement = langDataObj.get("description")
                            if (descriptionElement?.isJsonNull == true) null else descriptionElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting section description: ${e.message}")
                            null
                        }
                        
                        // Extract welcoming data with null safety
                        val welcomingObj = langDataObj.get("welcoming")?.asJsonObject
                        val welcomingText = try {
                            val textElement = welcomingObj?.get("text")
                            if (textElement?.isJsonNull == true) null else textElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting section welcoming text: ${e.message}")
                            null
                        }
                        
                        val welcomingAudioUrl = try {
                            val audioElement = welcomingObj?.get("audio")
                            if (audioElement?.isJsonNull == true) null else audioElement?.asString
                        } catch (e: Exception) {
                            Log.w(TAG, "Error extracting section welcoming audio: ${e.message}")
                            null
                        }
                        
                        localizations.add(
                            SectionLocalization(
                                id = "${section.id}_${actualLangCode}",
                                sectionId = section.id,
                                languageCode = actualLangCode,
                                name = name ?: "",
                                description = description,
                                welcomingText = welcomingText,
                                welcomingAudioUrl = welcomingAudioUrl,
                                createdAt = section.createdAt ?: System.currentTimeMillis(),
                                updatedAt = section.updatedAt ?: System.currentTimeMillis()
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Failed to process localization for section ${section.id}: ${e.message}")
            }
        }
        
        if (localizations.isNotEmpty()) {
            database.sectionLocalizationDao().insertLocalizations(localizations)
            Log.d(TAG, "Processed ${localizations.size} section localizations")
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
     * Get all peripherals (for UI) - LEGACY METHOD
     */
    fun getAllPeripherals() = database.peripheralDao().getAllPeripherals()

    /**
     * NEW: Get localized peripherals by floor - SUPER FAST, NO JSON PARSING!
     */
    suspend fun getLocalizedPeripheralsByFloor(floor: Int, languageCode: String) = 
        database.peripheralLocalizationDao().getLocalizedPeripheralsByFloor(floor, languageCode)

    /**
     * Get peripheral by MAC address
     */
    suspend fun getPeripheralByMac(macAddress: String) = 
        database.peripheralDao().getPeripheralByMac(macAddress)

    /**
     * Get peripherals by floor - LEGACY METHOD (still needed for non-UI purposes)
     */
    suspend fun getPeripheralsByFloor(floor: Int) = 
        database.peripheralDao().getPeripheralsByFloor(floor)

    /**
     * NEW: Get all localized peripherals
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
     * NEW: Get localized sections by floor
     */
    suspend fun getLocalizedSectionsByFloor(floor: Int, languageCode: String) = 
        database.sectionLocalizationDao().getLocalizedSectionsByFloor(floor, languageCode)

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
     * NEW: Get localized artifacts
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
        // Localization tables will be cleared automatically via foreign key constraints
        database.artifactDao().deleteAll()
        database.sectionDao().deleteAll()
        database.routeDao().deleteAll()
        // Don't clear app_config as it contains sync timestamp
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