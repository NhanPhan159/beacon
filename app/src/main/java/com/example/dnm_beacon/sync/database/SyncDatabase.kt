package com.example.dnm_beacon.sync.database

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.RoomDatabase

// Room Entities matching your WatermelonDB schema
@Entity(tableName = "peripherals")
data class Peripheral(
        @PrimaryKey val id: String,
        @ColumnInfo(name = "mac_address") val macAddress: String,
        @ColumnInfo(name = "rssi_threshold") val rssiThreshold: Double,
        val x: Double,
        val y: Double,
        @ColumnInfo(name = "thumbnail_src") val thumbnailSrc: String,
        @ColumnInfo(name = "img_src_list") val imgSrcList: String, // JSON string
        @ColumnInfo(name = "section_id") val sectionId: String,
        @ColumnInfo(name = "int_id") val intId: Int,
        @ColumnInfo(name = "item_number") val itemNumber: String,
        @ColumnInfo(name = "code_id") val codeId: String,
        @ColumnInfo(name = "localizedData")
        val localizedData: String, // JSON string - kept for sync compatibility
        @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// NEW: Pre-processed localized data for peripherals
@Entity(
        tableName = "peripheral_localizations",
        foreignKeys =
                [
                        ForeignKey(
                                entity = Peripheral::class,
                                parentColumns = ["id"],
                                childColumns = ["peripheral_id"],
                                onDelete = ForeignKey.CASCADE
                        )],
        indices =
                [
                        Index(value = ["peripheral_id"]),
                        Index(value = ["language_code"]),
                        Index(value = ["peripheral_id", "language_code"], unique = true)]
)
data class PeripheralLocalization(
        @PrimaryKey val id: String, // composite: "${peripheralId}_${languageCode}"
        @ColumnInfo(name = "peripheral_id") val peripheralId: String,
        @ColumnInfo(name = "language_code")
        val languageCode: String, // vi-south, vi-north, vi-central, vi-human, en, ja, etc.
        val name: String,
        @ColumnInfo(name = "section_name") val sectionName: String,
        val description: String?,
        @ColumnInfo(name = "description_audio_url") val descriptionAudioUrl: String?,
        @ColumnInfo(name = "description_video_url") val descriptionVideoUrl: String?,
        @ColumnInfo(name = "description_audio_duration")
        val descriptionAudioDuration: Int?, // in seconds
        @ColumnInfo(name = "welcoming_text") val welcomingText: String?,
        @ColumnInfo(name = "welcoming_audio_url") val welcomingAudioUrl: String?,
        @ColumnInfo(name = "suggestions")
        val suggestions: String?, // JSON array of suggestion strings
        val duration: String?, // formatted duration string for UI
        @ColumnInfo(name = "mac_address") val macAddress: String = "",
        @ColumnInfo(name = "rssi_threshold") val rssiThreshold: Double = 0.0,
        @ColumnInfo(name = "x") val x: Double = 0.0,
        @ColumnInfo(name = "y") val y: Double = 0.0,
        @ColumnInfo(name = "thumbnail_src") val thumbnailSrc: String = "",
        @ColumnInfo(name = "img_src_list") val imgSrcList: String = "",
        @ColumnInfo(name = "section_id") val sectionId: String = "",
        @ColumnInfo(name = "int_id") val intId: Int = 0,
        @ColumnInfo(name = "item_number") val itemNumber: String = "",
        @ColumnInfo(name = "code_id") val codeId: String = "",
        @ColumnInfo(name = "localizedData") val localizedData: String = "",
        @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "artifacts")
data class Artifact(
        @PrimaryKey val id: String,
        @ColumnInfo(name = "peripheral_id") val peripheralId: String,
        @ColumnInfo(name = "thumbnail_src") val thumbnailSrc: String,
        @ColumnInfo(name = "img_src_list") val imgSrcList: String, // JSON string
        @ColumnInfo(name = "localizedData")
        val localizedData: String, // JSON string - kept for sync compatibility
        @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// NEW: Pre-processed localized data for artifacts
@Entity(
        tableName = "artifact_localizations",
        foreignKeys =
                [
                        ForeignKey(
                                entity = Artifact::class,
                                parentColumns = ["id"],
                                childColumns = ["artifact_id"],
                                onDelete = ForeignKey.CASCADE
                        )],
        indices =
                [
                        Index(value = ["artifact_id"]),
                        Index(value = ["language_code"]),
                        Index(value = ["artifact_id", "language_code"], unique = true)]
)
data class ArtifactLocalization(
    @PrimaryKey val id: String, // composite: "${artifactId}_${languageCode}"
    @ColumnInfo(name = "artifact_id") val artifactId: String,
    @ColumnInfo(name = "language_code") val languageCode: String,
    @ColumnInfo(name = "title") val title: String,
    @ColumnInfo(name = "description") val description: String?,
    @ColumnInfo(name = "description_audio_url") val descriptionAudioUrl: String?,
    @ColumnInfo(name = "description_video_url") val descriptionVideoUrl: String?,
    @ColumnInfo(name = "description_audio_duration")
        val descriptionAudioDuration: Int?, // in seconds
    @ColumnInfo(name = "thumbnail_src") val thumbnailSrc: String = "",
    @ColumnInfo(name = "img_src_list") val imgSrcList: String = "", // JSON string
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "sections")
data class Section(
        @PrimaryKey val id: String,
        val x: Double,
        val y: Double,
        val floor: Int,
        val img: String,
        @ColumnInfo(name = "localizedData")
        val localizedData: String, // JSON string - kept for sync compatibility
        @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// NEW: Pre-processed localized data for sections
@Entity(
        tableName = "section_localizations",
        foreignKeys =
                [
                        ForeignKey(
                                entity = Section::class,
                                parentColumns = ["id"],
                                childColumns = ["section_id"],
                                onDelete = ForeignKey.CASCADE
                        )],
        indices =
                [
                        Index(value = ["section_id"]),
                        Index(value = ["language_code"]),
                        Index(value = ["section_id", "language_code"], unique = true)]
)
data class SectionLocalization(
        @PrimaryKey val id: String, // composite: "${sectionId}_${languageCode}"
        @ColumnInfo(name = "section_id") val sectionId: String,
        @ColumnInfo(name = "language_code") val languageCode: String,
        val name: String,
        val description: String?,
        @ColumnInfo(name = "welcoming_text") val welcomingText: String?,
        @ColumnInfo(name = "welcoming_audio_url") val welcomingAudioUrl: String?,
        @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routes")
data class Route(
        @PrimaryKey val id: String,
        val name: String,
        val destinations: String, // JSON string
        val key: String,
        val value: String,
        @ColumnInfo(name = "localizedData")
        val localizedData: String, // JSON string - kept for sync compatibility
        @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_config")
data class AppConfig(
        @PrimaryKey val key: String,
        val value: String,
        @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// Device configuration for session logging (persistent across rentals)
@Entity(tableName = "device_config")
data class DeviceConfig(
        @PrimaryKey val id: Int = 1,
        @ColumnInfo(name = "device_id") val deviceId: String,
        @ColumnInfo(name = "device_name") val deviceName: String,
        @ColumnInfo(name = "setup_date") val setupDate: Long = System.currentTimeMillis(),
        @ColumnInfo(name = "setup_by") val setupBy: String = "Museum Staff"
)

// DAOs
@Dao
interface PeripheralDao {
    @Query("SELECT * FROM peripherals") fun getAllPeripherals(): List<Peripheral>

    @Query("SELECT * FROM peripherals WHERE mac_address = :macAddress")
    suspend fun getPeripheralByMac(macAddress: String): Peripheral?

    @Query(
            """
        SELECT p.* FROM peripherals p
        INNER JOIN sections s ON p.section_id = s.id
        WHERE s.floor = :floor
    """
    )
    suspend fun getPeripheralsByFloor(floor: Int): List<Peripheral>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeripherals(peripherals: List<Peripheral>)

    @Query("DELETE FROM peripherals WHERE id IN (:ids)")
    suspend fun deletePeripherals(ids: List<String>)

    @Query("DELETE FROM peripherals") suspend fun deleteAll()
}

// NEW: DAO for pre-processed peripheral localizations
@Dao
interface PeripheralLocalizationDao {
    //    @Query("""
    //        SELECT pl.* FROM peripheral_localizations pl
    //        INNER JOIN peripherals p ON pl.peripheral_id = p.id
    //        INNER JOIN sections s ON p.section_id = s.id
    //        WHERE s.floor = :floor AND pl.language_code = :languageCode
    //        ORDER BY p.int_id ASC
    //    """)
    @Query(
            """
        SELECT pl.*, sl.name as section_name FROM peripheral_localizations pl
        INNER JOIN peripherals p ON pl.peripheral_id = p.id
        INNER JOIN sections s ON p.section_id = s.id
        INNER JOIN section_localizations sl ON pl.section_id = sl.section_id
        WHERE s.floor = :floor AND pl.language_code = :languageCode AND sl.language_code = :languageCode
        ORDER BY p.int_id ASC
    """
    )
    suspend fun getLocalizedPeripheralsByFloor(
            floor: Int,
            languageCode: String
    ): List<PeripheralLocalization>

    //    @Query("SELECT * FROM peripheral_localizations WHERE peripheral_id = :peripheralId AND
    // language_code = :languageCode")
    @Query(
            """
        SELECT pl.*, sl.name as section_name FROM peripheral_localizations pl
        INNER JOIN peripherals p ON pl.peripheral_id = p.id
        INNER JOIN section_localizations sl ON pl.section_id = sl.section_id
        WHERE pl.language_code = :languageCode AND sl.language_code = :languageCode AND peripheral_id = :peripheralId
    """
    )
    suspend fun getPeripheralLocalization(
            peripheralId: String,
            languageCode: String
    ): PeripheralLocalization?

    //    @Query("SELECT * FROM peripheral_localizations WHERE language_code = :languageCode")
    @Query(
            """
        SELECT pl.*, sl.name as section_name FROM peripheral_localizations pl
        INNER JOIN peripherals p ON pl.peripheral_id = p.id
        INNER JOIN section_localizations sl ON pl.section_id = sl.section_id
        WHERE pl.language_code = :languageCode AND sl.language_code = :languageCode
    """
    )
    suspend fun getAllLocalizedPeripherals(languageCode: String): List<PeripheralLocalization>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizations(localizations: List<PeripheralLocalization>)

    @Query("DELETE FROM peripheral_localizations WHERE peripheral_id IN (:peripheralIds)")
    suspend fun deleteLocalizationsByPeripheralIds(peripheralIds: List<String>)

    @Query("DELETE FROM peripheral_localizations") suspend fun deleteAll()
}

@Dao
interface ArtifactDao {
    @Query("SELECT * FROM artifacts") suspend fun getAllArtifacts(): List<Artifact>

    @Query("SELECT * FROM artifacts WHERE peripheral_id = :peripheralId")
    suspend fun getArtifactsByPeripheralId(peripheralId: String): List<Artifact>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifacts(artifacts: List<Artifact>)

    @Query("DELETE FROM artifacts WHERE id IN (:ids)")
    suspend fun deleteArtifacts(ids: List<String>)

    @Query("DELETE FROM artifacts") suspend fun deleteAll()
}

// NEW: DAO for pre-processed artifact localizations
@Dao
interface ArtifactLocalizationDao {
    @Query(
            "SELECT * FROM artifact_localizations WHERE artifact_id = :artifactId AND language_code = :languageCode"
    )
    suspend fun getArtifactLocalization(
            artifactId: String,
            languageCode: String
    ): ArtifactLocalization?

    @Query("SELECT * FROM artifact_localizations WHERE language_code = :languageCode")
    suspend fun getAllLocalizedArtifacts(languageCode: String): List<ArtifactLocalization>

    @Query(
            """
        SELECT al.* FROM artifact_localizations al
        INNER JOIN artifacts a ON al.artifact_id = a.id
        WHERE a.peripheral_id = :peripheralId AND al.language_code = :languageCode
    """
    )
    suspend fun getAllLocalizedArtifactsByPeripheralId(
            peripheralId: String,
            languageCode: String
    ): List<ArtifactLocalization>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizations(localizations: List<ArtifactLocalization>)

    @Query("DELETE FROM artifact_localizations WHERE artifact_id IN (:artifactIds)")
    suspend fun deleteLocalizationsByArtifactIds(artifactIds: List<String>)

    @Query("DELETE FROM artifact_localizations") suspend fun deleteAll()
}

@Dao
interface SectionDao {
    @Query("SELECT * FROM sections") suspend fun getAllSections(): List<Section>

    @Query("SELECT * FROM sections WHERE floor = :floor")
    suspend fun getSectionsByFloor(floor: Int): List<Section>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<Section>)

    @Query("DELETE FROM sections WHERE id IN (:ids)") suspend fun deleteSections(ids: List<String>)

    @Query("DELETE FROM sections") suspend fun deleteAll()
}

// NEW: DAO for pre-processed section localizations
@Dao
interface SectionLocalizationDao {
    @Query(
            "SELECT * FROM section_localizations WHERE section_id = :sectionId AND language_code = :languageCode"
    )
    suspend fun getSectionLocalization(
            sectionId: String,
            languageCode: String
    ): SectionLocalization?

    @Query("SELECT * FROM section_localizations WHERE language_code = :languageCode")
    suspend fun getAllLocalizedSections(languageCode: String): List<SectionLocalization>

    @Query(
            "SELECT sl.* FROM section_localizations sl INNER JOIN sections s ON sl.section_id = s.id WHERE s.floor = :floor AND sl.language_code = :languageCode"
    )
    suspend fun getLocalizedSectionsByFloor(
            floor: Int,
            languageCode: String
    ): List<SectionLocalization>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLocalizations(localizations: List<SectionLocalization>)

    @Query("DELETE FROM section_localizations WHERE section_id IN (:sectionIds)")
    suspend fun deleteLocalizationsBySectionIds(sectionIds: List<String>)

    @Query("DELETE FROM section_localizations") suspend fun deleteAll()
}

@Dao
interface RouteDao {
    @Query("SELECT * FROM routes") suspend fun getAllRoutes(): List<Route>

    @Query("SELECT * FROM routes WHERE key = :key") suspend fun getRouteByKey(key: String): Route?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertRoutes(routes: List<Route>)

    @Query("DELETE FROM routes WHERE id IN (:ids)") suspend fun deleteRoutes(ids: List<String>)

    @Query("DELETE FROM routes") suspend fun deleteAll()
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE key = :key")
    suspend fun getConfig(key: String): AppConfig?

    @Query("SELECT value FROM app_config WHERE key = :key")
    suspend fun getConfigValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun setConfig(config: AppConfig)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setConfigs(configs: List<AppConfig>)

    @Query("DELETE FROM app_config WHERE key = :key") suspend fun deleteConfig(key: String)
}

// Device configuration DAO for session logging
@Dao
interface DeviceConfigDao {
    @Query("SELECT * FROM device_config WHERE id = 1")
    suspend fun getDeviceConfig(): DeviceConfig?

    @Query("SELECT device_id FROM device_config WHERE id = 1")
    suspend fun getDeviceId(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setDeviceConfig(config: DeviceConfig)

    @Query("DELETE FROM device_config")
    suspend fun clearDeviceConfig()
}

// Database
@Database(
        entities =
                [
                        Peripheral::class,
                        PeripheralLocalization::class,
                        Artifact::class,
                        ArtifactLocalization::class,
                        Section::class,
                        SectionLocalization::class,
                        Route::class,
                        AppConfig::class,
                        DeviceConfig::class],
        version = 9, // BUMPED VERSION for DeviceConfig entity (session logging)
        exportSchema = false
)
abstract class SyncDatabase : RoomDatabase() {
    abstract fun peripheralDao(): PeripheralDao
    abstract fun peripheralLocalizationDao(): PeripheralLocalizationDao
    abstract fun artifactDao(): ArtifactDao
    abstract fun artifactLocalizationDao(): ArtifactLocalizationDao
    abstract fun sectionDao(): SectionDao
    abstract fun sectionLocalizationDao(): SectionLocalizationDao
    abstract fun routeDao(): RouteDao
    abstract fun appConfigDao(): AppConfigDao
    abstract fun deviceConfigDao(): DeviceConfigDao

    companion object {
        const val LAST_PULLED_AT_KEY = "last_pulled_at"
        const val SCHEMA_VERSION_KEY = "schema_version"
    }
}
