package deleter.motor

/**
 * Desteklenen uygulamalar. Instagram dışındakiler V4'te tanı paketiyle başlar: ekranları tanınır,
 * dökümleri toplanır; silme, gerçek dökümlerle doğrulanana kadar kapalıdır.
 */
enum class Uygulama(val ad: String, val paketler: List<String>, val silmeAcik: Boolean) {
    INSTAGRAM("Instagram", listOf("com.instagram.android"), true),
    TIKTOK("TikTok", listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill"), false),
    X("X", listOf("com.twitter.android"), false),
    FACEBOOK("Facebook", listOf("com.facebook.katana"), false),
    ;

    companion object {
        fun paketten(paket: String?): Uygulama? = values().firstOrNull { paket in it.paketler }
        val TUM_PAKETLER: List<String> get() = values().flatMap { it.paketler }
    }
}

/**
 * Instagram'ın "Hareketlerin" altındaki ekran türleri. Tanı paketi her kaydedilen ekranı bunlardan
 * birine ayırır; V2'de yeni etkinlik türleri bu dökümlerle açılır.
 * Yazılar telefonda doğrulanmadı (yalnızca Beğeniler doğrulandı); tanı paketleriyle güncellenecek.
 */
enum class EkranTuru(val ad: String, basliklar: List<String>, val uygulama: Uygulama = Uygulama.INSTAGRAM) {
    HAREKETLERIN("Hareketlerin", listOf("Your activity", "Hareketlerin", "Etkinliğin")),
    ETKILESIMLER("Etkileşimler", listOf("Interactions", "Etkileşimler")),
    BEGENILER("Beğeniler", emptyList()),
    YORUMLAR("Yorumlar", emptyList()),
    HIKAYE_YANITLARI("Hikâye yanıtları", listOf("Story replies", "Hikaye yanıtları", "Hikâye yanıtları", "Hikayelere verilen yanıtlar")),
    DEGERLENDIRMELER("Değerlendirmeler", listOf("Reviews", "Değerlendirmeler", "İncelemeler")),
    ETIKETLER("Etiketler", listOf("Tags", "Etiketler", "Etiketlemeler", "Photos and videos of you", "Senin fotoğrafların ve videoların")),
    CIKARTMA_YANITLARI("Çıkartma yanıtları", listOf("Sticker responses", "Çıkartma yanıtları", "Anket yanıtları", "Poll responses")),
    SON_ARAMALAR("Son aramalar", listOf("Recent searches", "Son aramalar", "Arama geçmişi", "Search history")),
    GONDERILER("Gönderiler", listOf("Posts", "Gönderiler", "Gönderilerin")),
    REELS("Reels", listOf("Reels")),
    HIKAYELER("Hikâyeler", listOf("Stories", "Hikayeler", "Hikâyeler", "Story archive", "Hikaye arşivi")),
    KAYDEDILENLER("Kaydedilenler", listOf("Saved", "Kaydedilenler", "Kaydedilen", "All posts", "Tüm gönderiler")),
    TAKIP("Takip edilenler", listOf("Following", "Takip edilenler", "Takip ettiklerin")),

    // V4.1 TikTok (telefonda doğrulanmadı)
    TIKTOK_PROFIL("TikTok profil", listOf("Edit profile", "Profili düzenle"), Uygulama.TIKTOK),
    TIKTOK_BEGENILER("TikTok beğenilen videolar", listOf("Liked videos", "Liked", "Beğenilen videolar", "Beğendiğin videolar", "Beğenilenler", "Beğenilen"), Uygulama.TIKTOK),
    TIKTOK_FAVORILER("TikTok favoriler", listOf("Favorites", "Favoriler"), Uygulama.TIKTOK),
    TIKTOK_YENIDEN_PAYLASIMLAR("TikTok yeniden paylaşımlar", listOf("Reposts", "Yeniden paylaşımlar", "Yeniden gönderiler"), Uygulama.TIKTOK),
    TIKTOK_AYARLAR("TikTok ayarlar", listOf("Settings and privacy", "Ayarlar ve gizlilik"), Uygulama.TIKTOK),
    TIKTOK_ETKINLIK("TikTok etkinlik merkezi", listOf("Activity center", "Etkinlik merkezi", "Etkinlik Merkezi"), Uygulama.TIKTOK),
    TIKTOK_IZLEME_GECMISI("TikTok izleme geçmişi", listOf("Watch history", "İzleme geçmişi"), Uygulama.TIKTOK),
    TIKTOK_YORUM_GECMISI("TikTok yorum geçmişi", listOf("Comment history", "Yorum geçmişi"), Uygulama.TIKTOK),

    // V4.2 X (telefonda doğrulanmadı). X'te profil sekmeleri başlık gibi üstte durur.
    X_PROFIL("X profil", listOf("Edit profile", "Profili düzenle"), Uygulama.X),
    X_GONDERILER("X gönderiler", listOf("Posts", "Gönderiler", "Tweets", "Tweetler"), Uygulama.X),
    X_YANITLAR("X yanıtlar", listOf("Replies", "Yanıtlar"), Uygulama.X),
    X_BEGENILER("X beğeniler", listOf("Likes", "Beğeniler", "Beğenmeler"), Uygulama.X),
    X_MEDYA("X medya", listOf("Media", "Medya"), Uygulama.X),
    X_AYARLAR("X ayarlar", listOf("Settings and privacy", "Ayarlar ve gizlilik", "Settings & privacy"), Uygulama.X),

    // V4.3 Facebook (telefonda doğrulanmadı)
    FB_ETKINLIK_GUNLUGU("Facebook etkinlik günlüğü", listOf("Activity log", "Etkinlik günlüğü", "Etkinlik Günlüğü"), Uygulama.FACEBOOK),
    FB_ETKILESIMLER("Facebook etkileşimler", listOf("Interactions", "Etkileşimler", "Comments and reactions", "Yorumlar ve ifadeler"), Uygulama.FACEBOOK),
    FB_YORUMLAR("Facebook yorumlar", listOf("Comments", "Yorumlar"), Uygulama.FACEBOOK),
    FB_IFADELER("Facebook beğeniler ve ifadeler", listOf("Likes and reactions", "Beğeniler ve ifadeler", "Reactions", "İfadeler"), Uygulama.FACEBOOK),
    FB_GONDERILER("Facebook gönderilerin", listOf("Your posts", "Gönderilerin", "Manage posts", "Gönderileri yönet"), Uygulama.FACEBOOK),
    FB_COP_KUTUSU("Facebook çöp kutusu", listOf("Trash", "Çöp kutusu", "Çöp Kutusu", "Recycle bin", "Geri dönüşüm kutusu"), Uygulama.FACEBOOK),
    FB_ARSIV("Facebook arşiv", listOf("Archive", "Arşiv"), Uygulama.FACEBOOK),

    BILINMIYOR("Bilinmiyor", emptyList());

    val etiketler: Set<String> = when {
        basliklar.isNotEmpty() -> basliklar.map { Metin.cekirdek(it) }.toSet()
        else -> emptySet()
    }

    companion object {
        /** Bütün ekran başlıkları (tanı dökümünde maskelenmez). */
        val TUM_BASLIKLAR: Set<String> by lazy { values().flatMap { it.etiketler }.toSet() }
    }
}

object EkranTanima {
    /**
     * Ekran türü: önce motorun bildiği Beğeniler / Yorumlar tahmini, sonra ekranın üst kısmındaki
     * (yüksekliğin üst %30'u) başlık yazısı. Listenin içindeki kullanıcı yazıları (yorumlar) sayılmaz.
     */
    fun tur(kok: UiDugum, yasak: Dikdortgen? = null, uygulama: Uygulama = Uygulama.INSTAGRAM): EkranTuru =
        tur(EkranAnalizi(kok, yasak), uygulama)

    fun tur(e: EkranAnalizi, uygulama: Uygulama = Uygulama.INSTAGRAM): EkranTuru {
        val kok = e.kok
        if (uygulama == Uygulama.INSTAGRAM) when (e.turTahmini()) {
            Tur.BEGENI -> return EkranTuru.BEGENILER
            Tur.YORUM -> return EkranTuru.YORUMLAR
            else -> Unit
        }
        val listeIci = e.liste?.hepsi()?.map { it.no }?.toSet() ?: emptySet()
        val hepsi = kok.hepsi().toList()
        val yukseklik = hepsi.maxOfOrNull { it.sinir.alt } ?: 0
        val genislik = hepsi.maxOfOrNull { it.sinir.sag } ?: 0
        val ust = if (yukseklik > 0) yukseklik * 3 / 10 else Int.MAX_VALUE
        // Profil sekmeleri (TikTok, X) başlığın, butonların altında, ekranın ortasına yakın durabilir.
        val sekmeSiniri = if (yukseklik > 0) yukseklik * 6 / 10 else Int.MAX_VALUE
        val secili = seciliSekmeler(kok, genislik)
        fun uyan(d: UiDugum): EkranTuru? = EkranTuru.values().firstOrNull {
            it.uygulama == uygulama && it.etiketler.isNotEmpty() && Etiketler.eslesir(d.etiket, it.etiketler)
        }
        val gorunen = hepsi.filter { it.gorunur && it.sinir.gen > 0 }
        // 1) Seçili sekme (X profili: Gönderiler | Yanıtlar | Beğeniler; TikTok: Beğenilenler...). İşaret sekmenin
        // kendisinde ya da yazıyı taşıyan üst düğümde olabilir; sekmeler kayan sayfanın içinde de olabilir
        // (kullanıcı yazıları seçili olmaz).
        for (d in gorunen.filter { it.no in secili && it.sinir.ust < sekmeSiniri }.sortedBy { it.sinir.ust }) uyan(d)?.let { return it }
        // 2) Üstteki başlık; listenin içindeki kullanıcı yazıları sayılmaz.
        for (d in gorunen.filter { it.no !in listeIci && it.sinir.ust < ust }.sortedBy { it.sinir.ust }) uyan(d)?.let { return it }
        return EkranTuru.BILINMIYOR
    }

    /**
     * Seçili sekmelerin ve onların (en fazla 3 kat altındaki) çocuklarının numaraları. Ekranın yarısından
     * geniş seçili düğümler (ör. bütün sayfa) sekme sayılmaz.
     */
    private fun seciliSekmeler(kok: UiDugum, genislik: Int): Set<Int> {
        val sonuc = HashSet<Int>()
        fun gez(d: UiDugum, kalan: Int) {
            val sekme = d.secili && (genislik <= 0 || d.sinir.gen * 2 <= genislik)
            val k = if (sekme) 3 else kalan
            if (k >= 0 && (sekme || kalan >= 0)) sonuc += d.no
            for (c in d.cocuklar) gez(c, k - 1)
        }
        gez(kok, -1)
        return sonuc
    }
}

/**
 * Tanı paketi: kullanıcının kaydettiği ekranların maskeli dökümleri, tek metin.
 *
 * Yalnızca okur: elindeki tek şey ekranın kopyası ([UiDugum]); hiçbir adım ([Adim]) üretmez,
 * hiçbir dokunuşa ya da erişilebilirlik eylemine erişimi yoktur.
 */
class TaniPaketi(val enFazlaEkran: Int = 16, private val ekranBasinaSatir: Int = 2500) {
    class Kayit(val sira: Int, val zaman: String, val tur: EkranTuru, val ozet: String, val dokum: String, val uygulama: Uygulama = Uygulama.INSTAGRAM)

    private val liste = ArrayList<Kayit>()
    val kayitlar: List<Kayit> get() = liste
    val bos: Boolean get() = liste.isEmpty()

    /** Ekranı pakete ekler; paket doluysa en eskisi çıkar. Eklenen kaydı döndürür. */
    fun ekle(kok: UiDugum, zaman: String, yasak: Dikdortgen? = null, uygulama: Uygulama = Uygulama.INSTAGRAM): Kayit {
        val tur = EkranTanima.tur(kok, yasak, uygulama)
        val k = Kayit(
            uygulama = uygulama,
            sira = (liste.lastOrNull()?.sira ?: 0) + 1,
            zaman = zaman,
            tur = tur,
            ozet = Tani.ozet(EkranAnalizi(kok, yasak)),
            dokum = Tani.dokum(kok, ekranBasinaSatir),
        )
        liste += k
        while (liste.size > enFazlaEkran) liste.removeAt(0)
        return k
    }

    fun temizle() = liste.clear()

    /** Toplanan ekranların türleri, sırayla ("Beğeniler, Yorumlar, Bilinmiyor"). */
    fun turler(): String = liste.joinToString(", ") { it.tur.ad }

    fun metin(baslik: String): String = buildString {
        append(baslik)
        if (!baslik.endsWith('\n')) append('\n')
        append("Ekran sayısı: ").append(liste.size).append('\n')
        append("Ekranlar: ").append(turler()).append("\n\n")
        for (k in liste) {
            append("=== Ekran ").append(k.sira).append(": ")
            if (k.uygulama != Uygulama.INSTAGRAM) append(k.uygulama.ad).append(" · ")
            append(k.tur.ad).append(" (").append(k.zaman).append(") ===\n")
            append(k.ozet).append('\n')
            append(k.dokum).append('\n')
        }
    }
}
