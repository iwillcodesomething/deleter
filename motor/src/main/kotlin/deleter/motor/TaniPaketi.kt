package deleter.motor

/**
 * Instagram'ın "Hareketlerin" altındaki ekran türleri. Tanı paketi her kaydedilen ekranı bunlardan
 * birine ayırır; V2'de yeni etkinlik türleri bu dökümlerle açılır.
 * Yazılar telefonda doğrulanmadı (yalnızca Beğeniler doğrulandı); tanı paketleriyle güncellenecek.
 */
enum class EkranTuru(val ad: String, basliklar: List<String>) {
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
    fun tur(kok: UiDugum, yasak: Dikdortgen? = null): EkranTuru = tur(EkranAnalizi(kok, yasak))

    fun tur(e: EkranAnalizi): EkranTuru {
        val kok = e.kok
        when (e.turTahmini()) {
            Tur.BEGENI -> return EkranTuru.BEGENILER
            Tur.YORUM -> return EkranTuru.YORUMLAR
            else -> Unit
        }
        val listeIci = e.liste?.hepsi()?.map { it.no }?.toSet() ?: emptySet()
        val yukseklik = kok.hepsi().maxOfOrNull { it.sinir.alt } ?: 0
        val ust = if (yukseklik > 0) yukseklik * 3 / 10 else Int.MAX_VALUE
        val adaylar = kok.hepsi()
            .filter { it.gorunur && it.no !in listeIci && it.sinir.ust < ust && it.sinir.gen > 0 }
            .sortedBy { it.sinir.ust }
        for (d in adaylar) {
            val t = EkranTuru.values().firstOrNull { it.etiketler.isNotEmpty() && Etiketler.eslesir(d.etiket, it.etiketler) }
            if (t != null) return t
        }
        return EkranTuru.BILINMIYOR
    }
}

/**
 * Tanı paketi: kullanıcının kaydettiği ekranların maskeli dökümleri, tek metin.
 *
 * Yalnızca okur: elindeki tek şey ekranın kopyası ([UiDugum]); hiçbir adım ([Adim]) üretmez,
 * hiçbir dokunuşa ya da erişilebilirlik eylemine erişimi yoktur.
 */
class TaniPaketi(val enFazlaEkran: Int = 16, private val ekranBasinaSatir: Int = 2500) {
    class Kayit(val sira: Int, val zaman: String, val tur: EkranTuru, val ozet: String, val dokum: String)

    private val liste = ArrayList<Kayit>()
    val kayitlar: List<Kayit> get() = liste
    val bos: Boolean get() = liste.isEmpty()

    /** Ekranı pakete ekler; paket doluysa en eskisi çıkar. Eklenen kaydı döndürür. */
    fun ekle(kok: UiDugum, zaman: String, yasak: Dikdortgen? = null): Kayit {
        val tur = EkranTanima.tur(kok, yasak)
        val k = Kayit(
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
            append("=== Ekran ").append(k.sira).append(": ").append(k.tur.ad).append(" (").append(k.zaman).append(") ===\n")
            append(k.ozet).append('\n')
            append(k.dokum).append('\n')
        }
    }
}
