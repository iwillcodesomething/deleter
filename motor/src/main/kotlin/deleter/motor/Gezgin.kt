package deleter.motor

/**
 * V2.3: Instagram'ın herhangi bir ekranından seçilen "Hareketlerin" ekranına kendiliğinden gitme.
 *
 * Yalnızca gezinme yazılarına (Profil, Seçenekler, Hareketlerin, Etkileşimler, hedefin adı...) dokunur.
 * Her okumada yolun EN İLERİ görünen adımına basar; böylece yolun ortasından da devam eder.
 * Hiçbir silme, seçme ya da onay düğmesine dokunmaz. Tanımadığı ekranda birkaç okumadan sonra durur.
 */
class Gezgin(val hedef: EkranTuru) {
    /** Yolun her adımında basılabilecek yazılar (TR + EN). */
    class Basamak(val ad: String, val yazilar: Set<String>)

    private fun k(vararg s: String): Set<String> = s.map { Metin.cekirdek(it) }.toSet()

    private val profil = Basamak("Profil", k("Profile", "Profil"))
    private val menu = Basamak("Seçenekler", k("Options", "Seçenekler", "Menu", "Menü", "Settings and activity", "Ayarlar ve hareketler"))
    private val hareketlerin = Basamak("Hareketlerin", k("Your activity", "Hareketlerin", "Etkinliğin"))
    private val etkilesimler = Basamak("Etkileşimler", k("Interactions", "Etkileşimler"))
    private val fotoVideo = Basamak("Fotoğraflar ve videolar", k("Photos and videos", "Fotoğraflar ve videolar"))
    private val kaydedilenler = Basamak("Kaydedilenler", k("Saved", "Kaydedilenler"))

    private fun son(t: EkranTuru, vararg ek: String) = Basamak(t.ad, t.etiketler + k(*ek))

    /** Hedefe giden yol, baştan sona. */
    val yol: List<Basamak> = when (hedef) {
        EkranTuru.HAREKETLERIN -> listOf(profil, menu, hareketlerin)
        EkranTuru.ETKILESIMLER -> listOf(profil, menu, hareketlerin, etkilesimler)
        EkranTuru.BEGENILER -> listOf(profil, menu, hareketlerin, etkilesimler, Basamak("Beğeniler", Etiketler.BEGENI_BASLIK))
        EkranTuru.YORUMLAR -> listOf(profil, menu, hareketlerin, etkilesimler, Basamak("Yorumlar", Etiketler.YORUM_BASLIK))
        EkranTuru.HIKAYE_YANITLARI, EkranTuru.DEGERLENDIRMELER, EkranTuru.CIKARTMA_YANITLARI ->
            listOf(profil, menu, hareketlerin, etkilesimler, son(hedef))
        EkranTuru.ETIKETLER -> listOf(profil, menu, hareketlerin, etkilesimler, son(hedef))
        EkranTuru.SON_ARAMALAR -> listOf(profil, menu, hareketlerin, son(hedef))
        EkranTuru.GONDERILER, EkranTuru.REELS, EkranTuru.HIKAYELER -> listOf(profil, menu, hareketlerin, fotoVideo, son(hedef))
        EkranTuru.KAYDEDILENLER -> listOf(profil, menu, kaydedilenler, Basamak("Tüm gönderiler", Etiketler.KAYDEDILEN_EK_BASLIK))
        else -> emptyList() // Takip edilenler, bilinmeyen ve Instagram dışı ekranlar
    }

    val destekleniyor: Boolean get() = yol.isNotEmpty()

    private var bulunamadi = 0
    private val basmaSayisi = IntArray(yol.size)
    var dokunus = 0
        private set

    fun adim(e: EkranAnalizi): Adim {
        if (!destekleniyor) return Adim.Dur(DurmaNedeni.YOL_BULUNAMADI, "${hedef.ad} ekranına kendiliğinden gidilemiyor; elle aç.")
        if (e.engelVar) return Adim.Dur(DurmaNedeni.ENGEL)
        if (hedefte(e)) return Adim.Dur(DurmaNedeni.HEDEFTE, "${hedef.ad} ekranı açık.")
        // En ileri görünen basamak.
        for (i in yol.indices.reversed()) {
            // Son basamağa yalnız yolun bir önceki ekranında basılır: alt çubuktaki "Reels" ya da profildeki
            // "Gönderiler/Reels/Etiketler" sekmeleri aynı yazıyı taşır ama Hareketlerin ekranları değildir.
            if (i == yol.lastIndex && i > 0 && !e.baslikta(yol[i - 1].yazilar)) continue
            val d = e.bul(yol[i].yazilar, sadeceListeDisi = false)
                .filter { it.gorunur }
                .firstOrNull { e.tiklanabilirAta(it).tiklanabilir || it.tiklanabilir }
                ?: continue
            basmaSayisi[i]++
            if (basmaSayisi[i] > 3) return Adim.Dur(DurmaNedeni.YOL_BULUNAMADI, "\"${yol[i].ad}\" açılmadı.")
            bulunamadi = 0
            dokunus++
            if (dokunus > 20) return Adim.Dur(DurmaNedeni.YOL_BULUNAMADI, "Çok adım oldu.")
            val h = e.tiklanabilirAta(d)
            if (i == yol.lastIndex) sonBasamakBasildi = true
            return Adim.Dokun(h.no, d.sinir.ortaX, d.sinir.ortaY, tikla = false, sonraBekle = 700)
        }
        bulunamadi++
        if (bulunamadi >= 6) return Adim.Dur(DurmaNedeni.YOL_BULUNAMADI, "Yolun hiçbir adımı ekranda yok.")
        return Adim.Bekle(400, tazeOku = true)
    }

    /** Son basamağa yolun bir önceki ekranından basıldı mı (bu çalışmada)? */
    private var sonBasamakBasildi = false

    private fun hedefte(e: EkranAnalizi): Boolean = when (hedef) {
        // Kaydedilenlerde silinebilen ekran koleksiyonun içi ("Tüm gönderiler"), menü değil.
        EkranTuru.KAYDEDILENLER -> e.bul(Etiketler.KAYDEDILEN_EK_BASLIK).isNotEmpty()
        // Seçimli ekranlar: başlık yetmez (Reels akışı, profil sekmeleri aynı yazıyı taşır). Ya son basamağa
        // önceki ekrandan basılmış olmalı ya da ekranda "Seç" düğmesi olmalı. Belirsizse hedefte sayılmaz.
        in SECIMLI -> EkranTanima.tur(e.kok) == hedef && (sonBasamakBasildi || e.secButonu != null)
        else -> EkranTanima.tur(e.kok) == hedef
    }

    companion object {
        private val SECIMLI = setOf(
            EkranTuru.BEGENILER, EkranTuru.YORUMLAR, EkranTuru.HIKAYE_YANITLARI, EkranTuru.DEGERLENDIRMELER,
            EkranTuru.CIKARTMA_YANITLARI, EkranTuru.ETIKETLER, EkranTuru.GONDERILER, EkranTuru.REELS, EkranTuru.HIKAYELER,
        )
    }
}
