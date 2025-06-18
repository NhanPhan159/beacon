package com.example.dnm_beacon.localization

import androidx.compose.runtime.Composable
import com.example.dnm_beacon.state.rememberLanguageState
import com.example.dnm_beacon.constants.LanguageConstants

object Strings {
    
    private val translations = mapOf(
        // Home Screen
        "welcome_message" to mapOf(
            "vi" to "Chào mừng bạn đến với Bảo tàng Đà Nẵng",
            "en" to "Welcome to Da Nang Museum",
            "ja" to "ダナン博物館へようこそ",
            "ko" to "다낭 박물관에 오신 것을 환영합니다",
            "zh" to "欢迎来到岘港博物馆",
            "fr" to "Bienvenue au Musée de Da Nang",
            "de" to "Willkommen im Da Nang Museum",
            "es" to "Bienvenido al Museo de Da Nang",
            "th" to "ยินดีต้อนรับสู่พิพิธภัณฑ์ดานัง"
        ),
        "experience_description" to mapOf(
            "vi" to "Hãy chọn chế độ phù hợp với phong cách trải nghiệm của bạn – hệ thống sẽ đồng hành cùng bạn trên mọi bước đường.",
            "en" to "Choose the mode that suits your experience style – the system will accompany you every step of the way.",
            "ja" to "あなたの体験スタイルに合ったモードを選択してください。システムがあなたの歩みをサポートします。",
            "ko" to "당신의 경험 스타일에 맞는 모드를 선택하세요 – 시스템이 모든 단계에서 함께합니다.",
            "zh" to "选择适合您体验风格的模式 – 系统将陪伴您的每一步。",
            "fr" to "Choisissez le mode qui convient à votre style d'expérience – le système vous accompagnera à chaque étape.",
            "de" to "Wählen Sie den Modus, der Ihrem Erlebnisstil entspricht – das System begleitet Sie bei jedem Schritt.",
            "es" to "Elige el modo que se adapte a tu estilo de experiencia – el sistema te acompañará en cada paso.",
            "th" to "เลือกโหมดที่เหมาะกับสไตล์การสัมผัสประสบการณ์ของคุณ – ระบบจะดูแลคุณในทุกขั้นตอน"
        ),
        "auto_mode" to mapOf(
            "vi" to "Auto Mode",
            "en" to "Auto Mode",
            "ja" to "オートモード",
            "ko" to "자동 모드",
            "zh" to "自动模式",
            "fr" to "Mode Auto",
            "de" to "Auto-Modus",
            "es" to "Modo Automático",
            "th" to "โหมดอัตโนมัติ"
        ),
        "auto_mode_desc" to mapOf(
            "vi" to "Âm thanh theo từng bước chân.",
            "en" to "Audio follows every step.",
            "ja" to "歩みに合わせた音声案内。",
            "ko" to "발걸음에 따른 오디오.",
            "zh" to "音频跟随每一步。",
            "fr" to "Audio qui suit chaque pas.",
            "de" to "Audio folgt jedem Schritt.",
            "es" to "Audio que sigue cada paso.",
            "th" to "เสียงตามทุกย่างก้าว"
        ),
        "explore_mode" to mapOf(
            "vi" to "Explore Mode",
            "en" to "Explore Mode",
            "ja" to "探索モード",
            "ko" to "탐색 모드",
            "zh" to "探索模式",
            "fr" to "Mode Exploration",
            "de" to "Erkundungsmodus",
            "es" to "Modo Exploración",
            "th" to "โหมดสำรวจ"
        ),
        "explore_mode_desc" to mapOf(
            "vi" to "Khám phá theo cách của bạn.",
            "en" to "Explore in your own way.",
            "ja" to "あなた自身の方法で探索。",
            "ko" to "당신만의 방식으로 탐험하세요.",
            "zh" to "以您自己的方式探索。",
            "fr" to "Explorez à votre façon.",
            "de" to "Erkunden Sie auf Ihre Weise.",
            "es" to "Explora a tu manera.",
            "th" to "สำรวจในแบบของคุณ"
        ),
        "voice_narration" to mapOf(
            "vi" to "Giọng thuyết minh",
            "en" to "Voice Narration",
            "ja" to "音声ナレーション",
            "ko" to "음성 내레이션",
            "zh" to "语音解说",
            "fr" to "Narration vocale",
            "de" to "Sprachkommentar",
            "es" to "Narración de voz",
            "th" to "การบรรยายด้วยเสียง"
        ),
        "spaces" to mapOf(
            "vi" to "Không gian",
            "en" to "Spaces",
            "ja" to "スペース",
            "ko" to "공간",
            "zh" to "空间",
            "fr" to "Espaces",
            "de" to "Räume",
            "es" to "Espacios",
            "th" to "พื้นที่"
        ),
        "no_data" to mapOf(
            "vi" to "📄 Chưa có dữ liệu",
            "en" to "📄 No data available",
            "ja" to "📄 データがありません",
            "ko" to "📄 데이터가 없습니다",
            "zh" to "📄 没有数据",
            "fr" to "📄 Aucune donnée disponible",
            "de" to "📄 Keine Daten verfügbar",
            "es" to "📄 No hay datos disponibles",
            "th" to "📄 ไม่มีข้อมูล"
        ),
        "please_sync" to mapOf(
            "vi" to "Vui lòng đồng bộ dữ liệu trước",
            "en" to "Please sync data first",
            "ja" to "最初にデータを同期してください",
            "ko" to "먼저 데이터를 동기화해 주세요",
            "zh" to "请先同步数据",
            "fr" to "Veuillez d'abord synchroniser les données",
            "de" to "Bitte synchronisieren Sie zuerst die Daten",
            "es" to "Por favor sincroniza los datos primero",
            "th" to "กรุณาซิงค์ข้อมูลก่อน"
        ),
        "museum_name" to mapOf(
            "vi" to "DA NANG\nMUSEUM",
            "en" to "DA NANG\nMUSEUM",
            "ja" to "ダナン\n博物館",
            "ko" to "다낭\n박물관",
            "zh" to "岘港\n博物馆",
            "fr" to "MUSÉE DE\nDA NANG",
            "de" to "DA NANG\nMUSEUM",
            "es" to "MUSEO DE\nDA NANG",
            "th" to "พิพิธภัณฑ์\nดานัง"
        )
    )
    
    fun get(key: String, languageCode: String): String {
        // Handle Vietnamese variants by mapping them to base "vi" translations
        val effectiveLanguageCode = if (LanguageConstants.isVietnamese(languageCode)) {
            "vi"
        } else {
            languageCode
        }
        
        return translations[key]?.get(effectiveLanguageCode) 
            ?: translations[key]?.get("en") 
            ?: translations[key]?.get("vi") 
            ?: key
    }
}

@Composable
fun stringResource(key: String): String {
    val currentLanguage = rememberLanguageState()
    return Strings.get(key, currentLanguage.code)
} 