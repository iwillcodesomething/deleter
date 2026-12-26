package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class TaniPaketiTest {
    private var sayac = 0

    private fun d(
        sinif: String, sinir: Dikdortgen, metin: String? = null, aciklama: String? = null,
        tiklanabilir: Boolean = false, kaydirilabilir: Boolean = false, cocuklar: List<UiDugum> = emptyList(),
    ) = UiDugum(
        no = sayac++, sinif = sinif, metin = metin, aciklama = aciklama, tiklanabilir = tiklanabilir,
        kaydirilabilir = kaydirilabilir, gorunur = true, sinir = sinir, cocuklar = cocuklar,
    )

    /** Başlığı üstte, altında kullanıcı yazılı satırları olan bir Hareketlerin ekranı. */
    private fun ekran(baslik: String, satirlar: List<String>): UiDugum {
        sayac = 0
        val ustCubuk = d("ViewGroup", Dikdortgen(0, 63, 720, 160), cocuklar = listOf(
            d("Button", Dikdortgen(0, 70, 90, 150), aciklama = "Geri", tiklanabilir = true),
            d("TextView", Dikdortgen(100, 80, 600, 140), metin = baslik),
        ))
        val liste = d("RecyclerView", Dikdortgen(0, 160, 720, 1470), kaydirilabilir = true, cocuklar = satirlar.mapIndexed { i, s ->
            val ust = 170 + i * 120
            d("ViewGroup", Dikdortgen(0, ust, 720, ust + 110), tiklanabilir = true, cocuklar = listOf(
                d("TextView", Dikdortgen(120, ust + 10, 700, ust + 50), metin = s),
            ))
        })
        return UiDugum(no = -1, cocuklar = listOf(d("FrameLayout", Dikdortgen(0, 0, 720, 1560), cocuklar = listOf(ustCubuk, liste))))
    }

    @Test
    fun `gercek begeniler dokumu begeniler sayilir`() {
        val kok = TaniOkuyucu.oku(TaniOkuyucu.kaynak("ig459-begeniler-secim.txt"))
        assertEquals(EkranTuru.BEGENILER, EkranTanima.tur(kok))
        val secili = TaniOkuyucu.oku(TaniOkuyucu.kaynak("ig459-begeniler-3-secili.txt"))
        assertEquals(EkranTuru.BEGENILER, EkranTanima.tur(secili))
    }

    @Test
    fun `yorumlar ekrani yorumlar sayilir`() {
        val ig = SahteInstagram(toplam = 8, tur = Tur.YORUM)
        assertEquals(EkranTuru.YORUMLAR, EkranTanima.tur(ig.goruntu().kok))
        val en = SahteInstagram(toplam = 8, ingilizce = true)
        assertEquals(EkranTuru.BEGENILER, EkranTanima.tur(en.goruntu().kok))
    }

    @Test
    fun `hareketlerin altindaki ekranlar basliktan tanınır`() {
        val ornekler = mapOf(
            "Hareketlerin" to EkranTuru.HAREKETLERIN,
            "Your activity" to EkranTuru.HAREKETLERIN,
            "Etkileşimler" to EkranTuru.ETKILESIMLER,
            "Hikaye yanıtları" to EkranTuru.HIKAYE_YANITLARI,
            "Story replies" to EkranTuru.HIKAYE_YANITLARI,
            "Değerlendirmeler" to EkranTuru.DEGERLENDIRMELER,
            "Reviews" to EkranTuru.DEGERLENDIRMELER,
            "Etiketler" to EkranTuru.ETIKETLER,
            "Çıkartma yanıtları" to EkranTuru.CIKARTMA_YANITLARI,
            "Sticker responses" to EkranTuru.CIKARTMA_YANITLARI,
            "Son aramalar" to EkranTuru.SON_ARAMALAR,
            "Recent searches" to EkranTuru.SON_ARAMALAR,
            "Gönderiler" to EkranTuru.GONDERILER,
            "Reels" to EkranTuru.REELS,
            "Kaydedilenler" to EkranTuru.KAYDEDILENLER,
            "Takip edilenler" to EkranTuru.TAKIP,
        )
        for ((baslik, tur) in ornekler) {
            assertEquals(tur, EkranTanima.tur(ekran(baslik, listOf("ali.veli", "çok güzel olmuş"))), baslik)
        }
    }

    @Test
    fun `listedeki kullanici yazisi baslik sayilmaz`() {
        // Bir yorumun metni "Story replies" olsa da ekran türü ondan çıkarılmaz.
        val kok = ekran("Bambaşka bir ekran", listOf("Story replies", "Son aramalar", "Reviews"))
        assertEquals(EkranTuru.BILINMIYOR, EkranTanima.tur(kok))
    }

    @Test
    fun `pakette kisisel yazilar gizlenir, basliklar kalir`() {
        val p = TaniPaketi()
        p.ekle(ekran("Hikaye yanıtları", listOf("ayse.yilmaz42", "bu fotoğraf harika")), "2026-12-22 21:00")
        val ig = SahteInstagram(toplam = 6, tur = Tur.YORUM)
        p.ekle(ig.goruntu().kok, "2026-12-22 21:01")
        val m = p.metin("Deleter tanı paketi")
        assertFalse("ayse.yilmaz42" in m)
        assertFalse("bu fotoğraf harika" in m)
        assertFalse("kullanici" in m, "sahte ekrandaki kullanıcı adları gizli olmalı")
        assertTrue("Hikaye yanıtları" in m)
        assertTrue("=== Ekran 1: Hikâye yanıtları" in m)
        assertTrue("=== Ekran 2: Yorumlar" in m)
        assertEquals("Hikâye yanıtları, Yorumlar", p.turler())
    }

    @Test
    fun `ekrani kaydetmek hicbir seye dokunmaz`() {
        val ig = SahteInstagram(toplam = 30)
        val p = TaniPaketi()
        repeat(20) { p.ekle(ig.goruntu().kok, "t$it") }
        assertEquals(0, ig.kareDokunusu)
        assertEquals(0, ig.tiklamaSayisi)
        assertEquals(0, ig.parmakSayisi)
        assertFalse(ig.secimModu)
        assertTrue(ig.secili.isEmpty())
        assertEquals(0, ig.silinen)
        assertEquals(30, ig.toplam)
        // Paket hiçbir adım üretemez: ne bir Adim döndüren ne de alan herkese açık yöntemi var.
        val adimli = TaniPaketi::class.java.methods.filter { m ->
            Adim::class.java.isAssignableFrom(m.returnType) || m.parameterTypes.any { Adim::class.java.isAssignableFrom(it) }
        }
        assertTrue(adimli.isEmpty(), "TaniPaketi bir eylem yöntemi içermemeli: $adimli")
    }

    @Test
    fun `paket dolunca en eskisi cikar`() {
        val p = TaniPaketi(enFazlaEkran = 3)
        for (b in listOf("Hareketlerin", "Etkileşimler", "Son aramalar", "Reels")) p.ekle(ekran(b, listOf("x")), b)
        assertEquals(listOf(2, 3, 4), p.kayitlar.map { it.sira })
        assertEquals("Etkileşimler, Son aramalar, Reels", p.turler())
    }
}
