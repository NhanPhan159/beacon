package com.example.dnm_beacon.sync.database

import androidx.room.*
import kotlinx.coroutines.flow.Flow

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
    @ColumnInfo(name = "localizedData") val localizedData: String, // JSON string
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "artifacts")
data class Artifact(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "peripheral_id") val peripheralId: String,
    @ColumnInfo(name = "thumbnail_src") val thumbnailSrc: String,
    @ColumnInfo(name = "img_src_list") val imgSrcList: String, // JSON string
    @ColumnInfo(name = "localizedData") val localizedData: String, // JSON string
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
    @ColumnInfo(name = "localizedData") val localizedData: String, // JSON string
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
    @ColumnInfo(name = "created_at") val createdAt: Long = System.currentTimeMillis(),
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_config")
data class AppConfig(
    @PrimaryKey val key: String,
    val value: String,
    @ColumnInfo(name = "updated_at") val updatedAt: Long = System.currentTimeMillis()
)

// DAOs
@Dao
interface PeripheralDao {
    @Query("SELECT * FROM peripherals")
    fun getAllPeripherals(): List<Peripheral>
    
    @Query("SELECT * FROM peripherals WHERE mac_address = :macAddress")
    suspend fun getPeripheralByMac(macAddress: String): Peripheral?
    
    @Query("""
        SELECT p.* FROM peripherals p 
        INNER JOIN sections s ON p.section_id = s.id 
        WHERE s.floor = :floor
    """)
    suspend fun getPeripheralsByFloor(floor: Int): List<Peripheral>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPeripherals(peripherals: List<Peripheral>)
    
    @Query("DELETE FROM peripherals WHERE id IN (:ids)")
    suspend fun deletePeripherals(ids: List<String>)
    
    @Query("DELETE FROM peripherals")
    suspend fun deleteAll()
}

@Dao
interface ArtifactDao {
    @Query("SELECT * FROM artifacts")
    suspend fun getAllArtifacts(): List<Artifact>
    
    @Query("SELECT * FROM artifacts WHERE peripheral_id = :peripheralId")
    suspend fun getArtifactsByPeripheralId(peripheralId: String): List<Artifact>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertArtifacts(artifacts: List<Artifact>)
    
    @Query("DELETE FROM artifacts WHERE id IN (:ids)")
    suspend fun deleteArtifacts(ids: List<String>)
    
    @Query("DELETE FROM artifacts")
    suspend fun deleteAll()
}

@Dao
interface SectionDao {
    @Query("SELECT * FROM sections")
    suspend fun getAllSections(): List<Section>
    
    @Query("SELECT * FROM sections WHERE floor = :floor")
    suspend fun getSectionsByFloor(floor: Int): List<Section>
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSections(sections: List<Section>)
    
    @Query("DELETE FROM sections WHERE id IN (:ids)")
    suspend fun deleteSections(ids: List<String>)
    
    @Query("DELETE FROM sections")
    suspend fun deleteAll()
}

@Dao
interface RouteDao {
    @Query("SELECT * FROM routes")
    suspend fun getAllRoutes(): List<Route>
    
    @Query("SELECT * FROM routes WHERE key = :key")
    suspend fun getRouteByKey(key: String): Route?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRoutes(routes: List<Route>)
    
    @Query("DELETE FROM routes WHERE id IN (:ids)")
    suspend fun deleteRoutes(ids: List<String>)
    
    @Query("DELETE FROM routes")
    suspend fun deleteAll()
}

@Dao
interface AppConfigDao {
    @Query("SELECT * FROM app_config WHERE key = :key")
    suspend fun getConfig(key: String): AppConfig?
    
    @Query("SELECT value FROM app_config WHERE key = :key")
    suspend fun getConfigValue(key: String): String?
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setConfig(config: AppConfig)
    
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setConfigs(configs: List<AppConfig>)
    
    @Query("DELETE FROM app_config WHERE key = :key")
    suspend fun deleteConfig(key: String)
}

// Database
@Database(
    entities = [Peripheral::class, Artifact::class, Section::class, Route::class, AppConfig::class],
    version = 1,
    exportSchema = false
)
abstract class SyncDatabase : RoomDatabase() {
    abstract fun peripheralDao(): PeripheralDao
    abstract fun artifactDao(): ArtifactDao
    abstract fun sectionDao(): SectionDao
    abstract fun routeDao(): RouteDao
    abstract fun appConfigDao(): AppConfigDao
    
    companion object {
        const val LAST_PULLED_AT_KEY = "last_pulled_at"
        const val SCHEMA_VERSION_KEY = "schema_version"
    }
} 