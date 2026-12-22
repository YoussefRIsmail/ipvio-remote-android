package com.ipvio.remote.ui.i18n

import com.ipvio.remote.data.AppLang

class S(val lang: AppLang) {
    private fun t(ar: String, en: String, de: String = en, tr: String = en, fr: String = en, es: String = en): String =
        when (lang) {
            AppLang.AR -> ar
            AppLang.EN -> en
            AppLang.DE -> de
            AppLang.TR -> tr
            AppLang.FR -> fr
            AppLang.ES -> es
        }

    val appTitle get() = t("IPVIO Pulse", "IPVIO Pulse")
    val appSubtitle get() = t("ريموت IPVIO الذكي", "Smart IPVIO Remote", "Smarter IPVIO Remote", "Akıllı IPVIO Kumanda", "Télécommande IPVIO", "Mando IPVIO")

    val navRemote get() = t("الريموت", "Remote", "Remote", "Kumanda", "Mando", "Mando")
    val navBrowse get() = t("تصفح", "Browse", "Entdecken", "Keşfet", "Explorer", "Explorar")
    val navPlaylists get() = t("القوائم", "Playlists", "Playlists", "Listeler", "Playlists", "Listas")
    val navSports get() = t("الرياضة", "Sports", "Sport", "Spor", "Sports", "Deportes")
    val navSettings get() = t("الإعدادات", "Settings", "Einstellungen", "Ayarlar", "Réglages", "Ajustes")

    val connectSubtitle get() = t(
        "يبحث تلقائياً عن شاشة IPVIO على شبكة الواي فاي ويتصل فوراً",
        "Auto-discovers IPVIO on your Wi-Fi and connects instantly",
        "Findet IPVIO automatisch im WLAN",
        "Wi-Fi ağınızda IPVIO'yu otomatik bulur",
        "Détecte automatiquement IPVIO sur votre Wi-Fi",
        "Descubre IPVIO automáticamente en tu Wi-Fi"
    )
    val connected get() = t("متصل", "Connected", "Verbunden", "Bağlı", "Connecté", "Conectado")
    val disconnected get() = t("غير متصل", "Disconnected", "Getrennt", "Bağlı değil", "Déconnecté", "Desconectado")
    val scanning get() = t("جارٍ المسح الذكي للشبكة...", "Smart scanning network...", "Netzwerk-Scan...", "Ağ taranıyor...", "Analyse du réseau...", "Escaneando red...")
    val scanNow get() = t("بحث تلقائي الآن", "Scan Network Now", "Jetzt suchen", "Ağı Tara", "Scanner", "Escanear")
    val discoveredDevices get() = t("الأجهزة المكتشفة", "Discovered TVs", "Gefundene TVs", "Bulunan TV'ler", "TV détectées", "TVs detectadas")
    val savedDevices get() = t("الشاشات المحفوظة", "Saved TVs", "Gespeicherte TVs", "Kayıtlı TV'ler", "TV enregistrées", "TVs guardadas")
    val noDevicesFound get() = t(
        "لم يتم العثور على شاشة. تأكد أن IPVIO مفتوح على نفس شبكة الواي فاي.",
        "No TV found yet. Make sure IPVIO is open on the same Wi-Fi.",
        "Kein TV gefunden.",
        "TV bulunamadı.",
        "Aucune TV trouvée.",
        "No se encontró TV."
    )
    val manualConnect get() = t("إدخال رابط أو IP يدوياً", "Manual IP or Link", "Manuelle IP / Link", "Manuel IP / Link", "IP ou lien", "IP o enlace")
    val urlOrIpHint get() = "http://192.168.1.5:8765/r?code=7992"
    val codeLabel get() = t("الرمز (4 أرقام)", "4-digit PIN", "4-stelliger Code", "4 haneli kod", "Code 4 chiffres", "Código 4 dígitos")
    val connect get() = t("اتصال", "Connect", "Verbinden", "Bağlan", "Connecter", "Conectar")
    val disconnect get() = t("قطع الاتصال", "Disconnect", "Trennen", "Kes", "Déconnecter", "Desconectar")
    val switchTv get() = t("تبديل الشاشة", "Switch TV", "TV wechseln", "TV değiştir", "Changer TV", "Cambiar TV")
    val enterPinPrompt get() = t("أدخل رمز الـ 4 أرقام الظاهر على شاشة التلفاز", "Enter the 4-digit code shown on your TV")
    val wrongPin get() = t("الرمز غير صحيح. حاول مرة أخرى.", "Wrong code. Please try again.")
    val lockedPin get() = t("تم القفل مؤقتاً لدقيقة بعد 5 محاولات خاطئة.", "Locked for 1 min after 5 wrong tries.")
    val delete get() = t("حذف", "Delete", "Löschen", "Sil", "Supprimer", "Eliminar")
    val cancel get() = t("إلغاء", "Cancel", "Abbrechen", "İptal", "Annuler", "Cancelar")
    val save get() = t("حفظ", "Save", "Speichern", "Kaydet", "Enregistrer", "Guardar")
    val ok get() = t("OK", "OK")
    val close get() = t("إغلاق", "Close", "Schließen", "Kapat", "Fermer", "Cerrar")

    // Remote
    val dpadMode get() = t("أزرار", "D-Pad")
    val touchpadMode get() = t("لمس", "Touchpad")
    val touchpadHint get() = t("اسحب للتنقل • اضغط للاختيار • مطولاً للرجوع", "Swipe to move • Tap for OK • Hold for Back")
    val nowPlaying get() = t("يُعرض الآن", "Now Playing", "Läuft gerade", "Şimdi Oynatılıyor", "En cours", "Reproduciendo")
    val liveBadge get() = t("مباشر", "LIVE", "LIVE", "CANLI", "DIRECT", "EN VIVO")
    val back get() = t("رجوع", "Back", "Zurück", "Geri", "Retour", "Atrás")
    val mute get() = t("كتم", "Mute", "Stumm", "Sessiz", "Muet", "Silencio")
    val voiceSearch get() = t("بحث صوتي", "Voice", "Sprache", "Sesli", "Vocal", "Voz")
    val sleepTimer get() = t("نوم", "Sleep", "Timer", "Uyku", "Minuterie", "Temporizador")
    val timerOff get() = t("إيقاف", "Off", "Aus", "Kapalı", "Arrêt", "Apagado")
    val minutes get() = t("د", "m", "Min.", "dk", "min", "min")
    val volume get() = t("الصوت", "VOL", "VOL", "SES", "VOL", "VOL")
    val channel get() = t("القناة", "CH", "CH", "KAN", "CH", "CH")
    val quickLive get() = t("مباشر", "Live", "Live", "Canlı", "Direct", "Vivo")
    val quickGuide get() = t("الدليل", "Guide", "Guide", "Rehber", "Guide", "Guía")
    val quickMovies get() = t("أفلام", "Movies", "Filme", "Filmler", "Films", "Pelis")
    val quickSeries get() = t("مسلسلات", "Series", "Serien", "Diziler", "Séries", "Series")
    val quickSports get() = t("رياضة", "Sports", "Sport", "Spor", "Sports", "Deportes")
    val notConnectedBanner get() = t("غير متصل بشاشة — اضغط للبحث التلقائي والاتصال", "Not connected — tap to scan & connect")

    // Browse
    val searchHint get() = t("ابحث عن فيلم، مسلسل، قناة أو برنامج...", "Search movies, series, channels or shows...")
    val tabAll get() = t("بحث", "Search")
    val tabResume get() = t("إكمال", "Continue")
    val tabFavs get() = t("المفضلة", "Favorites")
    val tabLive get() = t("قنوات", "Live")
    val tabMovies get() = t("أفلام", "Movies")
    val tabSeries get() = t("مسلسلات", "Series")
    val tabEpg get() = t("الدليل", "EPG")
    val playOnTv get() = t("تشغيل على التلفاز", "Play on TV")
    val episodes get() = t("الحلقات", "Episodes")
    val season get() = t("موسم", "Season")
    val emptyList get() = t("لا توجد عناصر لعرضها", "Nothing to show here yet")

    // Playlists
    val playlistsTitle get() = t("إدارة قوائم التشغيل", "Playlist Studio")
    val addPlaylist get() = t("إضافة قائمة", "Add Playlist")
    val activeNowBadge get() = t("نشطة على الشاشة", "ACTIVE ON TV")
    val primaryBadge get() = t("الأساسية", "PRIMARY")
    val useNow get() = t("استخدم الآن", "Use Now")
    val setPrimary get() = t("تعيين كأساسية", "Set Primary")
    val returnToPrimary get() = t("العودة للقائمة الأساسية", "Back to Primary")
    val browseThis get() = t("استعراض المحتوى", "Browse Content")
    val rename get() = t("تسمية", "Rename")
    val editLogin get() = t("تعديل الدخول", "Edit Login")
    val confirmDeletePlaylist get() = t("هل تريد حذف هذه القائمة من التلفاز؟", "Delete this playlist from the TV?")
    val playlistHintNote get() = t(
        "ميّز قائمتك الأساسية لتعود إليها بضغطة واحدة، وبدّل بحرية بين أي قائمة لعرضها على الشاشة.",
        "Pin your default Primary list for 1-tap return, and switch freely to browse any other list on TV."
    )
    val m3uUrl get() = t("رابط M3U", "M3U URL")
    val xtreamHost get() = t("السيرفر (http://host:8080)", "Server (http://host:8080)")
    val username get() = t("اسم المستخدم", "Username")
    val password get() = t("كلمة المرور", "Password")
    val stalkerPortal get() = t("رابط Stalker Portal", "Stalker Portal URL")
    val macAddress get() = t("عنوان MAC", "MAC Address")

    // Sports
    val sportsToday get() = t("اليوم", "Today")
    val sportsFavs get() = t("المفضلة", "Favorites")
    val sportsPinned get() = t("المثبتة", "Pinned")
    val sportsLeagues get() = t("الفرق", "Teams")
    val sportsWatch get() = t("شاهد الآن", "Watch")
    val sportsOff get() = t("النتائج المباشرة متوقفة من إعدادات Sports Hub على التلفاز.", "Live sports are disabled in Sports Hub on TV.")

    // Settings
    val appearance get() = t("المظهر والسمات", "Appearance & Themes")
    val themeAurora get() = t("شفق منتصف الليل", "Midnight Aurora")
    val themeAmoled get() = t("أوبسيديان AMOLED", "AMOLED Obsidian")
    val themeEmerald get() = t("إشارة الزمرد", "Emerald Signal")
    val themeDaylight get() = t("نهار هادئ", "Sunlit Slate")
    val appLanguage get() = t("لغة التطبيق", "App Language")
    val tvLanguage get() = t("لغة شاشة التلفاز", "TV App Language")
    val hapticsLabel get() = t("اهتزاز لمسي لأزرار الريموت", "Haptic Feedback")
    val keepScreenOn get() = t("إبقاء الشاشة مضاءة", "Keep Screen On")
    val categoriesManager get() = t("إدارة الفئات على الشاشة", "TV Categories Manager")
    val parentalControl get() = t("الرقابة الأبوية", "Parental Control")
    val hideAdult get() = t("إخفاء محتوى الكبار", "Hide Adult Content")
}
