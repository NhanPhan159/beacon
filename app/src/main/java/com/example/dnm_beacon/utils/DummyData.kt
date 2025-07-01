package com.example.dnm_beacon.utils

import com.example.dnm_beacon.R
import com.example.dnm_beacon.sync.database.Route
import com.example.dnm_beacon.sync.database.Peripheral
import com.example.dnm_beacon.models.TourRoute
import com.example.dnm_beacon.models.RouteDestination
import com.example.dnm_beacon.models.RouteStep
import com.google.gson.Gson

/**
 * Dummy data for development and testing purposes.
 * 
 * CURRENT SETUP: UI DEVELOPMENT MODE
 * - Database fetching code is commented out in screens
 * - Dummy data is used directly for UI preview
 * - To switch back to real data: uncomment the database code in screens
 * 
 * Remove this file or set DUMMY_DATA_ENABLED to false for production.
 */
object DummyData {
    // TODO: Set to false when switching back to real data
    const val DUMMY_DATA_ENABLED = false // Set to false to disable dummy data
    
    // NOTE: This is currently set to false for production use with real API
    // When you want to use dummy data for testing, set this to true
    
    // Dummy Routes
    val DUMMY_ROUTES = listOf(
        Route(
            id = "route_1",
            name = "Bảo tàng Dân tộc học Việt Nam - Tour Tổng quan",
            destinations = createDummyDestinationsJson(15),
            key = "general_tour",
            value = "comprehensive_museum_experience",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Route(
            id = "route_2", 
            name = "Văn hóa các dân tộc miền núi phía Bắc",
            destinations = createDummyDestinationsJson(12),
            key = "northern_mountain",
            value = "northern_ethnic_culture",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Route(
            id = "route_3",
            name = "Đời sống người dân đồng bằng sông Hồng",
            destinations = createDummyDestinationsJson(18),
            key = "red_river_delta",
            value = "red_river_delta_life",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Route(
            id = "route_4",
            name = "Văn hóa Tây Nguyên và Nam Bộ",
            destinations = createDummyDestinationsJson(20),
            key = "central_highlands_south",
            value = "central_highlands_southern_culture",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Route(
            id = "route_5",
            name = "Nghề thủ công truyền thống Việt Nam",
            destinations = createDummyDestinationsJson(14),
            key = "traditional_crafts",
            value = "vietnamese_traditional_crafts",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    )
    
    // Dummy Peripherals
    val DUMMY_PERIPHERALS = listOf(
        Peripheral(
            id = "peripheral_001",
            macAddress = "AA:BB:CC:DD:EE:01",
            rssiThreshold = -70.0,
            x = 100.0,
            y = 150.0,
            thumbnailSrc = "https://example.com/thumb1.jpg",
            imgSrcList = "https://example.com/img1.jpg,https://example.com/img2.jpg",
            sectionId = "section_1",
            intId = 1,
            itemNumber = "ITEM001",
            codeId = "CODE001",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Peripheral(
            id = "peripheral_002",
            macAddress = "AA:BB:CC:DD:EE:02",
            rssiThreshold = -65.0,
            x = 200.0,
            y = 250.0,
            thumbnailSrc = "https://example.com/thumb2.jpg",
            imgSrcList = "https://example.com/img3.jpg,https://example.com/img4.jpg",
            sectionId = "section_2",
            intId = 2,
            itemNumber = "ITEM002",
            codeId = "CODE002",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Peripheral(
            id = "peripheral_003",
            macAddress = "AA:BB:CC:DD:EE:03",
            rssiThreshold = -75.0,
            x = 300.0,
            y = 350.0,
            thumbnailSrc = "https://example.com/thumb3.jpg",
            imgSrcList = "https://example.com/img5.jpg,https://example.com/img6.jpg",
            sectionId = "section_3",
            intId = 3,
            itemNumber = "ITEM003",
            codeId = "CODE003",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Peripheral(
            id = "peripheral_004",
            macAddress = "AA:BB:CC:DD:EE:04",
            rssiThreshold = -68.0,
            x = 400.0,
            y = 450.0,
            thumbnailSrc = "https://example.com/thumb4.jpg",
            imgSrcList = "https://example.com/img7.jpg,https://example.com/img8.jpg",
            sectionId = "section_4",
            intId = 4,
            itemNumber = "ITEM004",
            codeId = "CODE004",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        ),
        Peripheral(
            id = "peripheral_005",
            macAddress = "AA:BB:CC:DD:EE:05",
            rssiThreshold = -72.0,
            x = 500.0,
            y = 550.0,
            thumbnailSrc = "https://example.com/thumb5.jpg",
            imgSrcList = "https://example.com/img9.jpg,https://example.com/img10.jpg",
            sectionId = "section_5",
            intId = 5,
            itemNumber = "ITEM005",
            codeId = "CODE005",
            localizedData = "{}",
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
    )
    
    // Route metadata for UI display
    data class RouteMetadata(
        val routeId: String,
        val minDuration: Int, // minutes
        val maxDuration: Int, // minutes
        val topicCount: Int,
        val imageRes: Int,
        val description: String
    )
    
    val ROUTE_METADATA = mapOf(
        "route_1" to RouteMetadata(
            routeId = "route_1",
            minDuration = 180,
            maxDuration = 240,
            topicCount = 34,
            imageRes = R.drawable.dnm_g,
            description = "Khám phá toàn bộ bảo tàng với các hiện vật tiêu biểu từ 54 dân tộc Việt Nam"
        ),
        "route_2" to RouteMetadata(
            routeId = "route_2",
            minDuration = 120,
            maxDuration = 150,
            topicCount = 28,
            imageRes = R.drawable.dnm_f1,
            description = "Tìm hiểu văn hóa độc đáo của các dân tộc vùng núi phía Bắc"
        ),
        "route_3" to RouteMetadata(
            routeId = "route_3",
            minDuration = 150,
            maxDuration = 180,
            topicCount = 32,
            imageRes = R.drawable.dnm_f2,
            description = "Khám phá đời sống và văn hóa của người dân đồng bằng sông Hồng"
        ),
        "route_4" to RouteMetadata(
            routeId = "route_4",
            minDuration = 200,
            maxDuration = 250,
            topicCount = 38,
            imageRes = R.drawable.dnm_g,
            description = "Tìm hiểu văn hóa đặc sắc của Tây Nguyên và Nam Bộ"
        ),
        "route_5" to RouteMetadata(
            routeId = "route_5",
            minDuration = 140,
            maxDuration = 170,
            topicCount = 26,
            imageRes = R.drawable.dnm_f1,
            description = "Khám phá các nghề thủ công truyền thống của Việt Nam"
        )
    )
    
    // Peripheral metadata for UI display
    data class PeripheralMetadata(
        val peripheralId: String,
        val displayName: String,
        val category: String,
        val description: String
    )
    
    val PERIPHERAL_METADATA = mapOf(
        "peripheral_001" to PeripheralMetadata(
            peripheralId = "peripheral_001",
            displayName = "Nhà sàn người Tày",
            category = "Kiến trúc",
            description = "Mô hình nhà sàn truyền thống của người Tày"
        ),
        "peripheral_002" to PeripheralMetadata(
            peripheralId = "peripheral_002",
            displayName = "Trang phục người H'Mông",
            category = "Trang phục",
            description = "Bộ trang phục truyền thống của người H'Mông"
        ),
        "peripheral_003" to PeripheralMetadata(
            peripheralId = "peripheral_003",
            displayName = "Cồng chiêng Tây Nguyên",
            category = "Nhạc cụ",
            description = "Bộ cồng chiêng truyền thống của Tây Nguyên"
        ),
        "peripheral_004" to PeripheralMetadata(
            peripheralId = "peripheral_004",
            displayName = "Gốm Bát Tràng",
            category = "Thủ công mỹ nghệ",
            description = "Sản phẩm gốm truyền thống làng Bát Tràng"
        ),
        "peripheral_005" to PeripheralMetadata(
            peripheralId = "peripheral_005",
            displayName = "Lễ hội đền Hùng",
            category = "Lễ hội",
            description = "Mô hình lễ hội đền Hùng truyền thống"
        )
    )
    
    // Helper function to create dummy destinations JSON
    private fun createDummyDestinationsJson(count: Int): String {
        val destinations = (1..count).map { index ->
            RouteDestination(
                peripheral_id = "peripheral_${String.format("%03d", index)}",
                beaconMacAddr = "AA:BB:CC:DD:EE:${String.format("%02d", index)}",
                steps = listOf(
                    RouteStep(x = 100.0 + index * 50, y = 150.0 + index * 50, floor = 1),
                    RouteStep(x = 120.0 + index * 50, y = 170.0 + index * 50, floor = 1)
                )
            )
        }
        return Gson().toJson(destinations)
    }
    
    // Helper function to get route metadata
    fun getRouteMetadata(routeId: String): RouteMetadata? {
        return ROUTE_METADATA[routeId]
    }
    
    // Helper function to get peripheral metadata
    fun getPeripheralMetadata(peripheralId: String): PeripheralMetadata? {
        return PERIPHERAL_METADATA[peripheralId]
    }
    
    // Helper function to get dummy routes if enabled
    fun getDummyRoutes(): List<Route> {
        return if (DUMMY_DATA_ENABLED) DUMMY_ROUTES else emptyList()
    }
    
    // Helper function to get dummy peripherals if enabled
    fun getDummyPeripherals(): List<Peripheral> {
        return if (DUMMY_DATA_ENABLED) DUMMY_PERIPHERALS else emptyList()
    }
    
    // Dummy Assistant Response Data
    data class DummyAssistantResponse(
        val conversationId: String,
        val assistantReply: DummyAssistantReply,
        val hasImages: Boolean
    )
    
    data class DummyAssistantReply(
        val role: String,
        val userQuery: String,
        val content: String
    )
    
    data class DummyImagesResponse(
        val conversationId: String,
        val imagePaths: List<String>
    )
    
    // Sample assistant response data for testing
    val DUMMY_ASSISTANT_RESPONSE = DummyAssistantResponse(
        conversationId = "5364D0CE40E947B58B6348DC64BF9277_2025-07-01 09:48:55.001499+07:00_a06e17c3-01da-4e6b-9fae-86324c01e9e5_2025-07-01 09:49:03.230475+07:00",
        assistantReply = DummyAssistantReply(
            role = "assistant",
            userQuery = "giới thiệu về bảo tàng đà nẵng",
            content = """### Giới thiệu về Bảo tàng Đà Nẵng

Bảo tàng Đà Nẵng là một công trình văn hóa tiêu biểu, được xây dựng tại địa chỉ **42-44 Bạch Đằng** và **31 Trần Phú**, thành phố Đà Nẵng. Đây là một điểm nhấn kiến trúc độc đáo bên bờ sông Hàn, kết hợp giữa phong cách truyền thống và công nghệ hiện đại.

#### Lịch sử và vị trí
- Trước đây, bảo tàng nằm trong khuôn viên Di tích quốc gia đặc biệt **Thành Điện Hải**, biểu tượng của tinh thần yêu nước và ý chí quật cường của người dân Đà Nẵng.
- Năm 2019, chính quyền thành phố quyết định sử dụng công trình **Tòa Thị chính** (xây dựng từ 1898 - 1900) làm nơi đặt bảo tàng.
- Công trình mới được thiết kế bởi kiến trúc sư Pháp **Jean François Milou** và dự kiến khánh thành vào ngày **01/04/2025**.

#### Không gian trưng bày
Bảo tàng trưng bày gần **3.000 tài liệu và hiện vật**, được lựa chọn từ hơn **27.000 tài liệu và hiện vật**. Các không gian trưng bày bao gồm:
- **Bức tường ảnh**: Giới thiệu tổng quan về lịch sử và văn hóa Đà Nẵng qua 76 bức ảnh và 8 màn hình chiếu.
- Các thước phim tài liệu giúp du khách khám phá lịch sử thành phố từ quá khứ đến hiện tại.

#### Mục tiêu
Bảo tàng Đà Nẵng hướng đến việc kết nối quá khứ với hiện tại, giới thiệu lịch sử và văn hóa của thành phố đến du khách trong nước và quốc tế. Đây là một công trình văn hóa hiện đại, tương xứng với tầm vóc của một thành phố "thủ phủ miền Trung".

#### Thời gian mở cửa (sau ngày khánh thành 01/04/2025)
- **Buổi sáng**: 08h00 - 11h30
- **Buổi chiều**: 14h00 - 17h00 (ngưng nhận khách sau 16h30)
- Nghỉ vào thứ Hai và chiều thứ Sáu.

Nếu bạn muốn tìm hiểu thêm hoặc lên kế hoạch tham quan, hãy liên hệ trực tiếp với bảo tàng qua số điện thoại **02363886236**."""
        ),
        hasImages = true
    )
    
    val DUMMY_IMAGES_RESPONSE = DummyImagesResponse(
        conversationId = "5364D0CE40E947B58B6348DC64BF9277_2025-07-01 09:48:55.001499+07:00_a06e17c3-01da-4e6b-9fae-86324c01e9e5_2025-07-01 09:49:03.230475+07:00",
        imagePaths = listOf(
            "https://dnmuseum.blob.core.windows.net/dnmuseum-index/322_Gi%E1%BB%9Bi_thi%E1%BB%87u_b%E1%BA%A3o_t%C3%A0ng_%C4%90%C3%A0_N%E1%BA%B5ng.jpg",
            "https://dnmuseum.blob.core.windows.net/dnmuseum-index/322_Gi%E1%BB%9Bi_thi%E1%BB%87u_B%E1%BA%A3o_t%C3%A0ng_%C4%90%C3%A0_N%E1%BA%B5ng.jpg"
        )
    )
    
    // Helper function to get dummy assistant response
    fun getDummyAssistantResponse(): DummyAssistantResponse {
        return DUMMY_ASSISTANT_RESPONSE
    }
    
    // Helper function to get dummy images response
    fun getDummyImagesResponse(): DummyImagesResponse {
        return DUMMY_IMAGES_RESPONSE
    }
} 