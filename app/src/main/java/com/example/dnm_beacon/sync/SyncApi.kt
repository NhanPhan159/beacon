package com.example.dnm_beacon.sync

import com.example.dnm_beacon.config.ApiConstants
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Query
import retrofit2.http.Header

// Sync models matching WatermelonDB pattern
data class SyncChanges(
    @SerializedName("peripherals") val peripherals: TableChanges<PeripheralData>? = null,
    @SerializedName("artifacts") val artifacts: TableChanges<ArtifactData>? = null,
    @SerializedName("sections") val sections: TableChanges<SectionData>? = null,
    @SerializedName("routes") val routes: TableChanges<RouteData>? = null,
    @SerializedName("app_config") val appConfig: TableChanges<AppConfigData>? = null
)

data class TableChanges<T>(
    @SerializedName("created") val created: List<T> = emptyList(),
    @SerializedName("updated") val updated: List<T> = emptyList(),
    @SerializedName("deleted") val deleted: List<String> = emptyList()
)

data class SyncResponse(
    @SerializedName("changes") val changes: SyncChanges,
    @SerializedName("timestamp") val timestamp: Long
)

// Data transfer objects matching your schema
data class PeripheralData(
    @SerializedName("id") val id: String,
    @SerializedName("mac_address") val macAddress: String,
    @SerializedName("rssi_threshold") val rssiThreshold: Double? = null,
    @SerializedName("x") val x: Double? = null,
    @SerializedName("y") val y: Double? = null,
    @SerializedName("thumbnail_src") val thumbnailSrc: String? = null,
    @SerializedName("img_src_list") val imgSrcList: String? = null,
    @SerializedName("section_id") val sectionId: String? = null,
    @SerializedName("int_id") val intId: Int? = null,
    @SerializedName("item_number") val itemNumber: String? = null,
    @SerializedName("code_id") val codeId: String? = null,
    @SerializedName("localizedData") val localizedData: String? = null,
    @SerializedName("created_at") val createdAt: Long? = null,
    @SerializedName("updated_at") val updatedAt: Long? = null
)

data class ArtifactData(
    @SerializedName("id") val id: String,
    @SerializedName("peripheral_id") val peripheralId: String,
    @SerializedName("thumbnail_src") val thumbnailSrc: String? = null,
    @SerializedName("img_src_list") val imgSrcList: String? = null,
    @SerializedName("localizedData") val localizedData: String? = null,
    @SerializedName("created_at") val createdAt: Long? = null,
    @SerializedName("updated_at") val updatedAt: Long? = null
)

data class SectionData(
    @SerializedName("id") val id: String,
    @SerializedName("x") val x: Double? = null,
    @SerializedName("y") val y: Double? = null,
    @SerializedName("floor") val floor: Int? = null,
    @SerializedName("img") val img: String? = null,
    @SerializedName("localizedData") val localizedData: String? = null,
    @SerializedName("created_at") val createdAt: Long? = null,
    @SerializedName("updated_at") val updatedAt: Long? = null
)

data class RouteData(
    @SerializedName("id") val id: String,
    @SerializedName("name") val name: String? = null,
    @SerializedName("destinations") val destinations: String? = null,
    @SerializedName("key") val key: String? = null,
    @SerializedName("value") val value: String? = null,
    @SerializedName("localizedData") val localizedData: String? = null,
    @SerializedName("created_at") val createdAt: Long? = null,
    @SerializedName("updated_at") val updatedAt: Long? = null
)

data class AppConfigData(
    @SerializedName("key") val key: String,
    @SerializedName("value") val value: String,
    @SerializedName("updated_at") val updatedAt: Long? = null
)

interface SyncApi {

    @POST(ApiConstants.Endpoints.SYNC)
    suspend fun pullChanges(
        @Query("lastPulledAt") lastPulledAt: Long?,
        @Query("schemaVersion") schemaVersion: Int? = 1,
        @Header("access-token") accessToken: String,
        @Header("Content-Type") contentType: String? = "application/json",
        @Header("accept") accept: String? = "application/json"
    ): Response<SyncResponse>
}

// Extension functions to convert between DTOs and Room entities
fun PeripheralData.toEntity(): com.example.dnm_beacon.sync.database.Peripheral {
    return com.example.dnm_beacon.sync.database.Peripheral(
        id = id,
        macAddress = macAddress,
        rssiThreshold = rssiThreshold ?: 0.0,
        x = x ?: 0.0,
        y = y ?: 0.0,
        thumbnailSrc = thumbnailSrc ?: "",
        imgSrcList = imgSrcList ?: "",
        sectionId = sectionId ?: "",
        intId = intId ?: 0,
        itemNumber = itemNumber ?: "",
        codeId = codeId ?: "",
        localizedData = localizedData ?: "",
        createdAt = createdAt ?: System.currentTimeMillis(),
        updatedAt = updatedAt ?: System.currentTimeMillis()
    )
}

fun ArtifactData.toEntity(): com.example.dnm_beacon.sync.database.Artifact {
    return com.example.dnm_beacon.sync.database.Artifact(
        id = id,
        peripheralId = peripheralId,
        thumbnailSrc = thumbnailSrc ?: "",
        imgSrcList = imgSrcList ?: "",
        localizedData = localizedData ?: "",
        createdAt = createdAt ?: System.currentTimeMillis(),
        updatedAt = updatedAt ?: System.currentTimeMillis()
    )
}

fun SectionData.toEntity(): com.example.dnm_beacon.sync.database.Section {
    return com.example.dnm_beacon.sync.database.Section(
        id = id,
        x = x ?: 0.0,
        y = y ?: 0.0,
        floor = floor ?: 0,
        img = img ?: "",
        localizedData = localizedData ?: "",
        createdAt = createdAt ?: System.currentTimeMillis(),
        updatedAt = updatedAt ?: System.currentTimeMillis()
    )
}

fun RouteData.toEntity(): com.example.dnm_beacon.sync.database.Route {
    return com.example.dnm_beacon.sync.database.Route(
        id = id,
        name = name ?: "",
        destinations = destinations ?: "",
        key = key ?: "",
        value = value ?: "",
        localizedData = localizedData ?: "",
        createdAt = createdAt ?: System.currentTimeMillis(),
        updatedAt = updatedAt ?: System.currentTimeMillis()
    )
}

fun AppConfigData.toEntity(): com.example.dnm_beacon.sync.database.AppConfig {
    return com.example.dnm_beacon.sync.database.AppConfig(
        key = key,
        value = value,
        updatedAt = updatedAt ?: System.currentTimeMillis()
    )
} 