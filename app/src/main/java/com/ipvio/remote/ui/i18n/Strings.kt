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

    // Navigation
    val navRemote get() = t("الريموت", "Remote", "Fernbedienung", "Kumanda", "Télécommande", "Mando")
    val navBrowse get() = t("تصفح وبحث", "Browse", "Entdecken", "Keşfet", "Explorer", "Explorar")
    val navPlaylists get() = t("القوائم", "Playlists", "Playlists", "Listeler", "Playlists", "Listas")
    val navSports get() = t("الرياضة", "Sports", "Sport", "Spor", "Sports", "Deportes")
    val navSettings get() = t("الإعدادات", "Settings", "Einstellungen", "Ayarlar", "Réglages", "Ajustes")

    // Connection / Discovery
    val appTitle get() = t("ريموت IPVIO", "IPVIO Remote", "IPVIO Remote", "IPVIO Kumanda", "IPVIO Remote", "IPVIO Remote")
    val connectSubtitle get() = t(
        "ابحث تلقائياً عن شاشة IPVIO على شبكة الواي فاي واتصل فوراً",
        "Auto-discover IPVIO on your Wi-Fi and connect instantly",
        "IPVIO im WLAN automatisch finden und sofort verbinden",
        "Wi-Fi ağınızda IPVIO'yu otomatik bulun ve anında bağlanın",
        "Détectez automatiquement IPVIO sur votre Wi-Fi",
        "Descubre IPVIO automáticamente en tu Wi-Fi"
    )
    val connected get() = t("متصل", "Connected", "Verbunden", "Bağlı", "Connecté", "Conectado")
    val disconnected get() = t("غير متصل", "Disconnected", "Getrennt", "Bağlı değil", "Déconnecté", "Desconectado")
    val scanning get() = t("جارٍ فحص الشبكة...", "Scanning network...", "Netzwerk wird durchsucht...", "Ağ taranıyor...", "Analyse du réseau...", "Escaneando red...")
    val scanNow get() = t("بحث تلقائي الآن", "Auto-Scan Now", "Jetzt suchen", "Otomatik Tara", "Scanner maintenant", "Escanear ahora")
    val discoveredDevices get() = t("الأجهزة المكتشفة", "Discovered TVs", "Gefundene Geräte", "Bulunan Cihazlar", "Appareils détectés", "TVs detectadas")
    val savedDevices get() = t("الأجهزة المحفوظة", "Saved TVs", "Gespeicherte Geräte", "Kayıtlı Cihazlar", "Appareils enregistrés", "TVs guardadas")
    val noDevicesFound get() = t(
        "لم يتم العثور على شاشة. تأكد أن تطبيق IPVIO مفتوح على نفس شبكة الواي فاي.",
        "No TV found yet. Make sure IPVIO is open on the same Wi-Fi.",
        "Kein TV gefunden. Stelle sicher, dass IPVIO im selben WLAN läuft.",
        "TV bulunamadı. IPVIO'nun aynı Wi-Fi ağında açık olduğundan emin olun.",
        "Aucune TV trouvée. Vérifiez qu'IPVIO est ouvert sur le même Wi-Fi.",
        "No se encontró TV. Asegúrate de que IPVIO esté abierto en el mismo Wi-Fi."
    )
    val manualConnect get() = t("إدخال رابط أو IP يدوياً", "Manual IP or Link", "IP oder Link manuell", "Manuel IP / Bağlantı", "IP ou lien manuel", "IP o enlace manual")
    val urlOrIpHint get() = t("http://192.168.1.5:8765/r?code=7992", "http://192.168.1.5:8765/r?code=7992")
    val codeLabel get() = t("الرمز (4 أرقام)", "4-digit PIN", "4-stelliger Code", "4 haneli kod", "Code à 4 chiffres", "Código de 4 dígitos")
    val connect get() = t("اتصال", "Connect", "Verbinden", "Bağlan", "Connecter", "Conectar")
    val disconnect get() = t("قطع الاتصال", "Disconnect", "Trennen", "Bağlantıyı kes", "Déconnecter", "Desconectar")
    val switchTv get() = t("تبديل الشاشة", "Switch TV", "TV wechseln", "TV değiştir", "Changer TV", "Cambiar TV")
    val enterPinPrompt get() = t(
        "أدخل رمز الـ 4 أرقام الظاهر على شاشة التلفاز",
        "Enter the 4-digit code shown on your TV",
        "4-stelligen Code vom Fernseher eingeben",
        "TV ekranındaki 4 haneli kodu girin",
        "Entrez le code à 4 chiffres affiché sur la TV",
        "Introduce el código de 4 dígitos de la TV"
    )
    val wrongPin get() = t("الرمز غير صحيح. حاول مرة أخرى.", "Wrong code. Please try again.", "Falscher Code.", "Yanlış kod.", "Code incorrect.", "Código incorrecto.")
    val lockedPin get() = t("تم القفل مؤقتاً لدقيقة بعد 5 محاولات خاطئة.", "Locked for 1 min after 5 wrong tries.", "Für 1 Min. gesperrt.", "1 dakika kilitlendi.", "Bloqué 1 min.", "Bloqueado 1 min.")
    val delete get() = t("حذف", "Delete", "Löschen", "Sil", "Supprimer", "Eliminar")
    val cancel get() = t("إلغاء", "Cancel", "Abbrechen", "İptal", "Annuler", "Cancelar")
    val save get() = t("حفظ", "Save", "Speichern", "Kaydet", "Enregistrer", "Guardar")
    val ok get() = t("موافق", "OK", "OK", "Tamam", "OK", "OK")
    val close get() = t("إغلاق", "Close", "Schließen", "Kapat", "Fermer", "Cerrar")
    val retry get() = t("إعادة المحاولة", "Retry", "Nochmal", "Tekrar dene", "Réessayer", "Reintentar")

    // Remote
    val nowPlaying get() = t("يُعرض الآن", "Now Playing", "Läuft gerade", "Şimdi Oynatılıyor", "En cours", "Reproduciendo")
    val liveBadge get() = t("مباشر", "LIVE", "LIVE", "CANLI", "DIRECT", "EN VIVO")
    val back get() = t("رجوع", "Back", "Zurück", "Geri", "Retour", "Atrás")
    val mute get() = t("كتم", "Mute", "Stumm", "Sessiz", "Muet", "Silencio")
    val voiceSearch get() = t("بحث صوتي", "Voice Search", "Sprachsuche", "Sesli Arama", "Recherche vocale", "Búsqueda por voz")
    val sleepTimer get() = t("مؤقت النوم", "Sleep Timer", "Schlaf-Timer", "Uyku Zamanlayıcı", "Minuteur", "Temporizador")
    val timerOff get() = t("إيقاف", "Off", "Aus", "Kapalı", "Arrêt", "Apagado")
    val minutes get() = t("د", "m", "Min.", "dk", "min", "min")
    val volume get() = t("الصوت", "Volume", "Lautstärke", "Ses", "Volume", "Volumen")
    val channel get() = t("القناة", "CH", "CH", "Kanal", "CH", "CH")
    val quickLive get() = t("مباشر", "Live TV", "Live TV", "Canlı TV", "Direct", "TV en vivo")
    val quickGuide get() = t("الدليل", "Guide", "Guide", "Rehber", "Guide", "Guía")
    val quickMovies get() = t("أفلام", "Movies", "Filme", "Filmler", "Films", "Películas")
    val quickSeries get() = t("مسلسلات", "Series", "Serien", "Diziler", "Séries", "Series")
    val quickSports get() = t("رياضة", "Sports", "Sport", "Spor", "Sports", "Deportes")
    val notConnectedBanner get() = t(
        "أنت غير متصل بشاشة حالياً — اضغط للبحث والاتصال التلقائي",
        "Not connected to a TV — tap to scan & connect",
        "Nicht verbunden — tippen zum Verbinden",
        "TV bağlı değil — bağlanmak için dokunun",
        "Non connecté — toucher pour scanner",
        "Desconectado — toca para conectar"
    )

    // Browse & Search
    val searchHint get() = t("ابحث عن فيلم، مسلسل، قناة أو برنامج...", "Search movies, series, channels or shows...", "Suche Filme, Serien, Sender...", "Film, dizi, kanal ara...", "Rechercher films, séries, chaînes...", "Buscar películas, series, canales...")
    val tabAll get() = t("بحث", "Search", "Suche", "Ara", "Recherche", "Buscar")
    val tabResume get() = t("إكمال", "Continue", "Weiter", "Devam", "Reprendre", "Continuar")
    val tabFavs get() = t("المفضلة", "Favorites", "Favoriten", "Favoriler", "Favoris", "Favoritos")
    val tabLive get() = t("قنوات", "Live", "Live", "Canlı", "Direct", "Vivo")
    val tabMovies get() = t("أفلام", "Movies", "Filme", "Filmler", "Films", "Películas")
    val tabSeries get() = t("مسلسلات", "Series", "Serien", "Diziler", "Séries", "Series")
    val tabEpg get() = t("الدليل", "EPG", "EPG", "EPG", "EPG", "EPG")
    val playOnTv get() = t("تشغيل على التلفاز", "Play on TV", "Auf TV abspielen", "TV'de Oynat", "Lire sur la TV", "Reproducir en TV")
    val episodes get() = t("الحلقات", "Episodes", "Folgen", "Bölümler", "Épisodes", "Episodios")
    val season get() = t("موسم", "Season", "Staffel", "Sezon", "Saison", "Temporada")
    val emptyList get() = t("لا توجد عناصر لعرضها", "Nothing to show here yet", "Keine Einträge", "Gösterilecek öğe yok", "Aucun élément", "Sin elementos")
    val loading get() = t("جارٍ التحميل...", "Loading...", "Lädt...", "Yükleniyor...", "Chargement...", "Cargando...")

    // Playlists
    val playlistsTitle get() = t("إدارة قوائم التشغيل", "Playlist Manager", "Playlist-Verwaltung", "Liste Yönetimi", "Gestion des playlists", "Gestor de listas")
    val addPlaylist get() = t("إضافة قائمة", "Add Playlist", "Playlist hinzufügen", "Liste Ekle", "Ajouter", "Añadir lista")
    val activeNowBadge get() = t("نشطة على الشاشة", "Active on TV", "Aktiv auf TV", "TV'de Aktif", "Active sur TV", "Activa en TV")
    val primaryBadge get() = t("الأساسية", "Primary", "Hauptliste", "Ana Liste", "Principale", "Principal")
    val useNow get() = t("استخدم الآن", "Use Now", "Jetzt nutzen", "Şimdi Kullan", "Utiliser", "Usar ahora")
    val setPrimary get() = t("تعيين كأساسية", "Set Primary", "Als Hauptliste", "Ana Yap", "Définir principale", "Fijar principal")
    val returnToPrimary get() = t("العودة للقائمة الأساسية", "Return to Primary", "Zur Hauptliste", "Ana listeye dön", "Retour principale", "Volver a principal")
    val browseThis get() = t("عرض المحتوى", "Browse", "Ansehen", "Gözat", "Explorer", "Explorar")
    val rename get() = t("تسمية", "Rename", "Umbenennen", "Yeniden Adlandır", "Renommer", "Renombrar")
    val editLogin get() = t("تعديل الدخول", "Edit Login", "Login ändern", "Giriş Düzenle", "Modifier login", "Editar acceso")
    val confirmDeletePlaylist get() = t("هل تريد حذف هذه القائمة من التلفاز؟", "Delete this playlist from the TV?", "Diese Playlist vom TV löschen?", "Bu liste TV'den silinsin mi?", "Supprimer cette playlist de la TV ?", "¿Eliminar esta lista de la TV?")
    val playlistHintNote get() = t(
        "يمكنك تمييز قائمة واحدة كأساسية للرجوع إليها بضغطة واحدة، والتبديل فوراً إلى أي قائمة أخرى لعرض محتواها على الشاشة.",
        "Pin one playlist as your default Primary, and switch to any other list anytime to browse and play it on TV.",
        "Eine Liste als Hauptliste anheften und jederzeit sofort auf andere wechseln.",
        "Bir listeyi ana liste olarak sabitleyin ve istediğiniz zaman diğerlerine geçin.",
        "Épinglez une playlist principale et basculez à tout moment.",
        "Fija una lista principal y cambia a cualquier otra cuando quieras."
    )
    val m3uUrl get() = t("رابط M3U", "M3U URL")
    val xtreamHost get() = t("السيرفر (مثال: http://host:8080)", "Server (e.g. http://host:8080)")
    val username get() = t("اسم المستخدم", "Username", "Benutzername", "Kullanıcı adı", "Utilisateur", "Usuario")
    val password get() = t("كلمة المرور", "Password", "Passwort", "Şifre", "Mot de passe", "Contraseña")
    val stalkerPortal get() = t("رابط Stalker Portal", "Stalker Portal URL")
    val macAddress get() = t("عنوان MAC", "MAC Address")

    // Sports
    val sportsToday get() = t("اليوم", "Today", "Heute", "Bugün", "Aujourd'hui", "Hoy")
    val sportsFavs get() = t("المفضلة", "Favorites", "Favoriten", "Favoriler", "Favoris", "Favoritos")
    val sportsPinned get() = t("المثبتة", "Pinned", "Angeheftet", "Sabitlenen", "Épinglés", "Fijados")
    val sportsLeagues get() = t("الفرق", "Teams", "Teams", "Takımlar", "Équipes", "Equipos")
    val sportsWatch get() = t("شاهد", "Watch", "Ansehen", "İzle", "Regarder", "Ver")
    val sportsOff get() = t("النتائج المباشرة متوقفة من إعدادات Sports Hub على التلفاز.", "Live sports are disabled in Sports Hub on TV.", "Live-Sport ist am TV deaktiviert.", "Canlı spor TV'de kapalı.", "Sports en direct désactivés sur la TV.", "Deportes en vivo desactivados en TV.")

    // Settings
    val appearance get() = t("المظهر والسمات", "Appearance & Themes", "Design & Themen", "Görünüm ve Temalar", "Apparence et thèmes", "Apariencia y temas")
    val themeCinema get() = t("سينما منتصف الليل", "Cinema Midnight")
    val themeAmoled get() = t("أسود AMOLED", "AMOLED Black")
    val themeEmerald get() = t("نبض الزمرد", "Emerald Pulse")
    val themeDaylight get() = t("نهار هادئ", "Clean Daylight")
    val appLanguage get() = t("لغة التطبيق", "App Language", "App-Sprache", "Uygulama Dili", "Langue de l'app", "Idioma de la app")
    val tvLanguage get() = t("لغة شاشة التلفاز", "TV App Language", "TV-Sprache", "TV Uygulama Dili", "Langue sur la TV", "Idioma en TV")
    val hapticsLabel get() = t("اهتزاز لمسي لأزرار الريموت", "Haptic Feedback", "Vibration", "Titreşim", "Retour haptique", "Vibración háptica")
    val keepScreenOn get() = t("إبقاء الشاشة مضاءة", "Keep Screen On", "Bildschirm an lassen", "Ekranı açık tut", "Garder l'écran allumé", "Mantener pantalla encendida")
    val categoriesManager get() = t("إدارة الفئات على الشاشة", "TV Categories Manager", "Kategorien verwalten", "Kategorileri Yönet", "Gérer les catégories", "Gestionar categorías")
    val parentalControl get() = t("الرقابة الأبوية (إخفاء الكبار)", "Parental Control", "Jugendschutz", "Ebeveyn Kontrolü", "Contrôle parental", "Control parental")
    val hideAdult get() = t("إخفاء محتوى الكبار", "Hide Adult Content", "Erwachsenen-Inhalte ausblenden", "Yetişkin içeriği gizle", "Masquer contenu adulte", "Ocultar adultos")
}
