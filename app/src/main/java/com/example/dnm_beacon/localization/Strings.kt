package com.example.dnm_beacon.localization

import androidx.compose.runtime.Composable
import com.example.dnm_beacon.constants.LanguageConstants
import com.example.dnm_beacon.state.rememberLanguageState

object Strings {

        private val translations =
                mapOf(
                        // Home Screen
                        "welcome_message" to
                                mapOf(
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
                        "experience_description" to
                                mapOf(
                                        "vi" to
                                                "Hãy chọn chế độ phù hợp với phong cách trải nghiệm của bạn – hệ thống sẽ đồng hành cùng bạn trên mọi bước đường.",
                                        "en" to
                                                "Choose the mode that suits your experience style – the system will accompany you every step of the way.",
                                        "ja" to "あなたの体験スタイルに合ったモードを選択してください。システムがあなたの歩みをサポートします。",
                                        "ko" to "당신의 경험 스타일에 맞는 모드를 선택하세요 – 시스템이 모든 단계에서 함께합니다.",
                                        "zh" to "选择适合您体验风格的模式 – 系统将陪伴您的每一步。",
                                        "fr" to
                                                "Choisissez le mode qui convient à votre style d'expérience – le système vous accompagnera à chaque étape.",
                                        "de" to
                                                "Wählen Sie den Modus, der Ihrem Erlebnisstil entspricht – das System begleitet Sie bei jedem Schritt.",
                                        "es" to
                                                "Elige el modo que se adapte a tu estilo de experiencia – el sistema te acompañará en cada paso.",
                                        "th" to
                                                "เลือกโหมดที่เหมาะกับสไตล์การสัมผัสประสบการณ์ของคุณ – ระบบจะดูแลคุณในทุกขั้นตอน"
                                ),
                        "auto_mode" to
                                mapOf(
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
                        "auto_mode_desc" to
                                mapOf(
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
                        "explore_mode" to
                                mapOf(
                                        "vi" to "Discovery Mode",
                                        "en" to "Discovery Mode",
                                        "ja" to "ディスカバリーモード",
                                        "ko" to "디스커버리 모드",
                                        "zh" to "发现模式",
                                        "fr" to "Mode Découverte",
                                        "de" to "Entdeckungsmodus",
                                        "es" to "Modo Descubrimiento",
                                        "th" to "โหมดค้นพบ"
                                ),
                        "explore_mode_desc" to
                                mapOf(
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
                        "voice_narration" to
                                mapOf(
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
                        "spaces" to
                                mapOf(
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
                        "no_data" to
                                mapOf(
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
                        "please_sync" to
                                mapOf(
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
                        "museum_name" to
                                mapOf(
                                        "vi" to "DA NANG\nMUSEUM",
                                        "en" to "DA NANG\nMUSEUM",
                                        "ja" to "ダナン\n博物館",
                                        "ko" to "다낭\n박물관",
                                        "zh" to "岘港\n博物馆",
                                        "fr" to "MUSÉE DE\nDA NANG",
                                        "de" to "DA NANG\nMUSEUM",
                                        "es" to "MUSEO DE\nDA NANG",
                                        "th" to "พิพิธภัณฑ์\nดานัง"
                                ),

                        // MapScreen UI strings
                        "auto_mode_short" to
                                mapOf(
                                        "vi" to "Tự động",
                                        "en" to "Auto",
                                        "ja" to "オート",
                                        "ko" to "자동",
                                        "zh" to "自动",
                                        "fr" to "Auto",
                                        "de" to "Auto",
                                        "es" to "Auto",
                                        "th" to "อัตโนมัติ"
                                ),
                        "explore_mode_short" to
                                mapOf(
                                        "vi" to "Khám phá",
                                        "en" to "Discovery",
                                        "ja" to "ディスカバリー",
                                        "ko" to "디스커버리",
                                        "zh" to "发现",
                                        "fr" to "Découverte",
                                        "de" to "Entdecken",
                                        "es" to "Descubrir",
                                        "th" to "ค้นพบ"
                                ),
                        "switch_to_explore_mode" to
                                mapOf(
                                        "vi" to "Chuyển sang chế độ khám phá",
                                        "en" to "Switch to Discovery Mode",
                                        "ja" to "ディスカバリーモードに切り替え",
                                        "ko" to "디스커버리 모드로 전환",
                                        "zh" to "切换到发现模式",
                                        "fr" to "Passer en mode découverte",
                                        "de" to "Zum Entdeckungsmodus wechseln",
                                        "es" to "Cambiar a modo descubrimiento",
                                        "th" to "เปลี่ยนเป็นโหมดค้นพบ"
                                ),
                        "back_to_story_list" to
                                mapOf(
                                        "vi" to "Về danh sách câu chuyện",
                                        "en" to "Back to Story List",
                                        "ja" to "ストーリーリストに戻る",
                                        "ko" to "스토리 목록으로 돌아가기",
                                        "zh" to "返回故事列表",
                                        "fr" to "Retour à la liste des histoires",
                                        "de" to "Zurück zur Story-Liste",
                                        "es" to "Volver a la lista de historias",
                                        "th" to "กลับไปที่รายการเรื่องราว"
                                ),
                        "cycle_sheet_size" to
                                mapOf(
                                        "vi" to "Thay đổi kích thước bảng",
                                        "en" to "Cycle Sheet Size",
                                        "ja" to "シートサイズを変更",
                                        "ko" to "시트 크기 변경",
                                        "zh" to "切换表格大小",
                                        "fr" to "Changer la taille de la feuille",
                                        "de" to "Blattgröße ändern",
                                        "es" to "Cambiar tamaño de hoja",
                                        "th" to "เปลี่ยนขนาดแผ่น"
                                ),

                        // Bottom sheet titles
                        "story_list_title" to
                                mapOf(
                                        "vi" to "Danh sách câu chuyện",
                                        "en" to "Story List",
                                        "ja" to "ストーリーリスト",
                                        "ko" to "스토리 목록",
                                        "zh" to "故事列表",
                                        "fr" to "Liste des histoires",
                                        "de" to "Story-Liste",
                                        "es" to "Lista de historias",
                                        "th" to "รายการเรื่องราว"
                                ),
                        "playlist_title" to
                                mapOf(
                                        "vi" to "Danh sách phát",
                                        "en" to "Playlist",
                                        "ja" to "プレイリスト",
                                        "ko" to "재생목록",
                                        "zh" to "播放列表",
                                        "fr" to "Liste de lecture",
                                        "de" to "Wiedergabeliste",
                                        "es" to "Lista de reproducción",
                                        "th" to "เพลย์ลิสต์"
                                ),

                        // Playlist status (UI elements only)
                        "playlist_status_playing" to
                                mapOf(
                                        "vi" to "Đang phát",
                                        "en" to "Playing",
                                        "ja" to "再生中",
                                        "ko" to "재생 중",
                                        "zh" to "正在播放",
                                        "fr" to "En cours",
                                        "de" to "Wird abgespielt",
                                        "es" to "Reproduciendo",
                                        "th" to "กำลังเล่น"
                                ),
                        "playlist_status_waiting" to
                                mapOf(
                                        "vi" to "Chờ",
                                        "en" to "Waiting",
                                        "ja" to "待機中",
                                        "ko" to "대기 중",
                                        "zh" to "等待中",
                                        "fr" to "En attente",
                                        "de" to "Wartend",
                                        "es" to "Esperando",
                                        "th" to "รอ"
                                ),

                        // Beacon detail strings
                        "beacon_detail_title" to
                                mapOf(
                                        "vi" to "Chi tiết điểm tham quan",
                                        "en" to "Beacon Details",
                                        "ja" to "ビーコン詳細",
                                        "ko" to "비콘 세부정보",
                                        "zh" to "信标详情",
                                        "fr" to "Détails du beacon",
                                        "de" to "Beacon-Details",
                                        "es" to "Detalles del beacon",
                                        "th" to "รายละเอียดบีคอน"
                                ),
                        "beacon_detail_active" to
                                mapOf(
                                        "vi" to "Đang hiển thị thông tin điểm tham quan",
                                        "en" to "Showing beacon information",
                                        "ja" to "ビーコン情報を表示中",
                                        "ko" to "비콘 정보 표시 중",
                                        "zh" to "正在显示信标信息",
                                        "fr" to "Affichage des informations du beacon",
                                        "de" to "Beacon-Informationen werden angezeigt",
                                        "es" to "Mostrando información del beacon",
                                        "th" to "กำลังแสดงข้อมูลบีคอน",
                                ),

                        // AI Assistant strings
                        "suggestions" to
                                mapOf(
                                        "vi" to "Gợi ý",
                                        "en" to "Suggestions",
                                        "ja" to "提案",
                                        "ko" to "제안",
                                        "zh" to "建议",
                                        "fr" to "Suggestions",
                                        "de" to "Vorschläge",
                                        "es" to "Sugerencias",
                                        "th" to "คำแนะนำ"
                                ),
                        "representative_artifacts" to
                                mapOf(
                                        "vi" to "Hiện vật tiêu biểu",
                                        "en" to "Representative Artifacts",
                                        "ja" to "代表的な遺物",
                                        "ko" to "대표 유물",
                                        "zh" to "代表性文物",
                                        "fr" to "Artéfacts représentatifs",
                                        "de" to "Vertretende Artefakte",
                                        "es" to "Artefactos representativos",
                                        "th" to "วัตถุโบราณตัวแทน"
                                ),
                        "details" to
                                mapOf(
                                        "vi" to "Chi tiết",
                                        "en" to "Details",
                                        "ja" to "詳細",
                                        "ko" to "세부사항",
                                        "zh" to "详情",
                                        "fr" to "Détails",
                                        "de" to "Einzelheiten",
                                        "es" to "Detalles",
                                        "th" to "รายละเอียด"
                                ),
                        "back_to_current_audio" to
                                mapOf(
                                        "vi" to "Quay về Audio đang phát",
                                        "en" to "Back to Current Audio",
                                        "ja" to "現在のオーディオに戻る",
                                        "ko" to "현재 오디오로 돌아가기",
                                        "zh" to "返回当前音频",
                                        "fr" to "Retour à l'audio en cours",
                                        "de" to "Zurück zum aktuellen Audio",
                                        "es" to "Volver al audio actual",
                                        "th" to "กลับไปที่เสียงปัจจุบัน"
                                ),

                        // Beacon change alert modal
                        "beacon_area_change_title" to
                                mapOf(
                                        "vi" to "Bạn đang tiến vào khu vực số",
                                        "en" to "You are entering area number",
                                        "ja" to "エリア番号に入っています",
                                        "ko" to "지역 번호로 들어가고 있습니다",
                                        "zh" to "您正在进入区域号码",
                                        "fr" to "Vous entrez dans la zone numéro",
                                        "de" to "Sie betreten Bereich Nummer",
                                        "es" to "Estás entrando al área número",
                                        "th" to "คุณกำลังเข้าสู่พื้นที่หมายเลข"
                                ),
                        "beacon_area_change_description" to
                                mapOf(
                                        "vi" to
                                                "Một nội dung mới vừa được phát hiện và sẽ tự động thêm vào danh sách chờ. Hiện tại, bạn vẫn đang nghe <content>. Sau vài giây nữa, hệ thống sẽ chuyển sang nội dung mới. Nếu bạn không muốn điều này, vui lòng nhấn vào nút bên dưới để tiếp tục giữ nội dung hiện tại.",
                                        "en" to
                                                "New content has been detected and will be automatically added to the waiting list. Currently, you are still listening to <content>. In a few seconds, the system will switch to the new content. If you don't want this, please click the button below to continue with the current content.",
                                        "ja" to
                                                "新しいコンテンツが検出され、待機リストに自動的に追加されます。現在、あなたはまだ<content>を聞いています。数秒後、システムは新しいコンテンツに切り替わります。これを望まない場合は、下のボタンをクリックして現在のコンテンツを続行してください。",
                                        "ko" to
                                                "새로운 콘텐츠가 감지되어 대기 목록에 자동으로 추가됩니다. 현재 여전히 <content>를 듣고 있습니다. 몇 초 후 시스템이 새 콘텐츠로 전환됩니다. 원하지 않으시면 아래 버튼을 클릭하여 현재 콘텐츠를 계속하세요.",
                                        "zh" to
                                                "已检测到新内容，将自动添加到等待列表中。目前，您仍在收听<content>。几秒钟后，系统将切换到新内容。如果您不希望这样，请点击下方按钮继续当前内容。",
                                        "fr" to
                                                "Un nouveau contenu a été détecté et sera automatiquement ajouté à la liste d'attente. Actuellement, vous écoutez toujours <content>. Dans quelques secondes, le système basculera vers le nouveau contenu. Si vous ne le souhaitez pas, veuillez cliquer sur le bouton ci-dessous pour continuer avec le contenu actuel.",
                                        "de" to
                                                "Neue Inhalte wurden erkannt und werden automatisch zur Warteschlange hinzugefügt. Derzeit hören Sie noch <content>. In wenigen Sekunden wechselt das System zu den neuen Inhalten. Wenn Sie das nicht möchten, klicken Sie bitte auf die Schaltfläche unten, um mit dem aktuellen Inhalt fortzufahren.",
                                        "es" to
                                                "Se ha detectado contenido nuevo y se agregará automáticamente a la lista de espera. Actualmente, aún estás escuchando <content>. En unos segundos, el sistema cambiará al contenido nuevo. Si no quieres esto, haz clic en el botón de abajo para continuar con el contenido actual.",
                                        "th" to
                                                "ตรวจพบเนื้อหาใหม่และจะถูกเพิ่มลงในรายการรอโดยอัตโนมัติ ขณะนี้คุณยังคงฟัง<content>อยู่ ในอีกไม่กี่วินาที ระบบจะเปลี่ยนไปยังเนื้อหาใหม่ หากคุณไม่ต้องการเช่นนี้ กรุณาคลิกปุ่มด้านล่างเพื่อดำเนินการต่อกับเนื้อหาปัจจุบัน"
                                ),
                        "listen_to_new_content" to
                                mapOf(
                                        "vi" to "Nghe nội dung mới",
                                        "en" to "Listen to new content",
                                        "ja" to "新しいコンテンツを聞く",
                                        "ko" to "새 콘텐츠 듣기",
                                        "zh" to "收听新内容",
                                        "fr" to "Écouter le nouveau contenu",
                                        "de" to "Neue Inhalte anhören",
                                        "es" to "Escuchar contenido nuevo",
                                        "th" to "ฟังเนื้อหาใหม่"
                                ),
                        "continue_listening_to" to
                                mapOf(
                                        "vi" to "Tiếp tục nghe số",
                                        "en" to "Continue listening to number",
                                        "ja" to "番号を聞き続ける",
                                        "ko" to "번호 계속 듣기",
                                        "zh" to "继续收听号码",
                                        "fr" to "Continuer à écouter le numéro",
                                        "de" to "Weiter Nummer hören",
                                        "es" to "Continuar escuchando el número",
                                        "th" to "ฟังหมายเลขต่อไป"
                                ),
                )

        fun get(key: String, languageCode: String): String {
                // Handle Vietnamese variants by mapping them to base "vi" translations
                val effectiveLanguageCode =
                        if (LanguageConstants.isVietnamese(languageCode)) {
                                "vi"
                        } else {
                                languageCode
                        }

                return translations[key]?.get(effectiveLanguageCode)
                        ?: translations[key]?.get("en") ?: translations[key]?.get("vi") ?: key
        }
}

@Composable
fun stringResource(key: String): String {
        val currentLanguage = rememberLanguageState()
        return Strings.get(key, currentLanguage.code)
}

@Composable
fun stringResource(key: String, vararg args: Pair<String, String>): String {
        val currentLanguage = rememberLanguageState()
        val raw = Strings.get(key, currentLanguage.code)
        return if (args.isNotEmpty()) {
                var result = raw
                for ((placeholder, value) in args) {
                        result = result.replace("<${placeholder}>", value)
                }
                result
        } else {
                raw
        }
}
