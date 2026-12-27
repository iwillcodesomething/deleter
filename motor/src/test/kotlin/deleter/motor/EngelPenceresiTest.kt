package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/** Denetim rutini (27 Aralık): engel penceresinin kaçması ve "Kapat"ın seçim modu sanılması. */
class EngelPenceresiTest {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    /** Arkadaki ekran ağaçta yok; engel yazısı pencerenin kaydırılabilir gövdesinde. */
    private fun engelPenceresi(yazi: String = "Daha Sonra Tekrar Dene", dugme: String = "Tamam") = UiDugum(
        0, "android.widget.FrameLayout", sinir = Dikdortgen(100, 800, 980, 1600), cocuklar = listOf(
            UiDugum(1, "android.widget.ScrollView", kaydirilabilir = true, sinir = Dikdortgen(120, 820, 960, 1350), cocuklar = listOf(
                UiDugum(2, "android.widget.TextView", metin = yazi, sinir = Dikdortgen(140, 840, 940, 940)),
                UiDugum(3, "android.widget.TextView", metin = "Topluluğumuzu korumak için belirli etkinlikleri kısıtlıyoruz.", sinir = Dikdortgen(140, 960, 940, 1200)),
            )),
            UiDugum(4, "android.widget.Button", metin = dugme, tiklanabilir = true, sinir = Dikdortgen(120, 1400, 960, 1550)),
        ),
    )

    /** Kullanıcının kendi yorumlarında engel ifadeleri geçen Yorumlar ekranı. */
    private fun yorumlarEkrani() = UiDugum(
        0, "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = listOf(
            UiDugum(1, "android.widget.TextView", metin = "Yorumlar", sinir = Dikdortgen(150, 100, 600, 200)),
            UiDugum(2, "android.widget.Button", metin = "Seç", tiklanabilir = true, sinir = Dikdortgen(880, 100, 1060, 200)),
            UiDugum(3, "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, 300, 1080, 2200), cocuklar = listOf(
                UiDugum(4, "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, 300, 1080, 500), cocuklar = listOf(
                    UiDugum(5, "android.widget.TextView", metin = "Daha sonra tekrar dene bence, şimdi olmaz", sinir = Dikdortgen(40, 320, 1040, 480)),
                )),
                UiDugum(6, "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, 520, 1080, 720), cocuklar = listOf(
                    UiDugum(7, "android.widget.TextView", metin = "Action blocked yazıyor bana da, ilginç", sinir = Dikdortgen(40, 540, 1040, 700)),
                )),
            )),
        ),
    )

    @Test
    fun `kaydirilabilir govdeli engel penceresi tek basina okununca da engel sayilir`() {
        assertTrue(EkranAnalizi(engelPenceresi()).engelVar)
        assertTrue(EkranAnalizi(engelPenceresi("Try Again Later", "OK")).engelVar)
    }

    @Test
    fun `silme sirasinda gelen engel penceresi ENGEL ile durdurur`() {
        val ig = SahteInstagram(toplam = 100, silmeGecikmesi = 5)
        val m = Motor(Tur.BEGENI, false, hizli, 1000, rastgele = Random(12))
        var i = 0
        while (m.faz != Motor.Faz.SILINIYOR) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) fail("erken durdu: ${a.neden}")
            ig.uygula(a)
            if (++i > 5_000) fail("silmeye varmadı")
        }
        val a = m.adim(EkranAnalizi(engelPenceresi()))
        assertTrue(a is Adim.Dur && a.neden == DurmaNedeni.ENGEL, "beklenen ENGEL, gelen $a")
    }

    @Test
    fun `kullanicinin yorumundaki engel ifadesi yanlis alarm vermez`() {
        val e = EkranAnalizi(yorumlarEkrani())
        assertFalse(e.engelVar)
        assertFalse(e.hataVar)
    }

    /** Bir gönderinin yorum sayfası: başlık "Yorumlar", sağ üstte "Kapat", Seç yok, işaret kutusu yok. */
    private fun gonderiYorumSayfasi() = UiDugum(
        0, "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = listOf(
            UiDugum(1, "android.widget.TextView", metin = "Yorumlar", sinir = Dikdortgen(150, 100, 600, 200)),
            UiDugum(2, "android.widget.Button", metin = "Kapat", tiklanabilir = true, sinir = Dikdortgen(880, 100, 1060, 200)),
            UiDugum(3, "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, 300, 1080, 2200),
                cocuklar = (0 until 9).map { k ->
                    val y = 300 + k * 200
                    UiDugum(10 + k * 2, "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, y, 1080, y + 190), cocuklar = listOf(
                        UiDugum(11 + k * 2, "android.widget.TextView", metin = "yorum $k çok güzel olmuş", sinir = Dikdortgen(40, y + 20, 1040, y + 170)),
                    ))
                }),
        ),
    )

    @Test
    fun `kapat dugmesi secim modu sayilmaz, satirlara dokunulmaz`() {
        val e = EkranAnalizi(gonderiYorumSayfasi())
        assertFalse(e.secimModu(Tur.YORUM), "Kapat seçim modu sayılmamalı")
        val m = Motor(Tur.YORUM, false, hizli, 1000, rastgele = Random(13))
        var dokunus = 0
        var d: Adim.Dur? = null
        for (i in 0 until 200) {
            val a = m.adim(EkranAnalizi(gonderiYorumSayfasi()))
            if (a is Adim.Dur) { d = a; break }
            if (a is Adim.Dokun || a is Adim.Coklu) dokunus++
        }
        assertTrue(d != null, "durmalıydı")
        assertEquals(0, dokunus, "yorum satırlarına dokunulmamalı (${d?.neden})")
    }

    @Test
    fun `gercek secim modu bozulmaz`() {
        val ig = SahteInstagram(toplam = 30, tur = Tur.YORUM)
        ig.secimModu = true
        assertTrue(ig.goruntu().secimModu(Tur.YORUM), "İptal'li sahte seçim modu")
        val m = Motor(Tur.YORUM, false, hizli, 1000, rastgele = Random(14))
        var d: Adim.Dur? = null
        for (i in 0 until 20_000) { val a = m.adim(ig.goruntu()); if (a is Adim.Dur) { d = a; break }; ig.uygula(a) }
        assertEquals(DurmaNedeni.LISTE_BOS, d?.neden, d?.ayrinti)
        assertEquals(30, ig.silinen)
    }
}
