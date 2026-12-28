package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Denetim rutini (28 Aralık akşam): bazı durma yollarında ekrandaki işlem engeli kaydedilmiyordu. */
class DurmaKarariTest {
    private val tam = Dikdortgen(0, 0, 1080, 2340)

    /** Yalnız Instagram'ın engel penceresi: başlık yok (turTahmini null). */
    private fun yalnizEngel() = EkranAnalizi(UiDugum(0, cocuklar = listOf(
        UiDugum(1, "android.widget.FrameLayout", sinir = Dikdortgen(100, 900, 980, 1700), cocuklar = listOf(
            UiDugum(2, "android.widget.TextView", metin = "Daha Sonra Tekrar Dene", sinir = Dikdortgen(120, 950, 960, 1050)),
            UiDugum(3, "android.widget.Button", metin = "Tamam", tiklanabilir = true, sinir = Dikdortgen(120, 1400, 960, 1550)),
        )),
    )))

    @Test
    fun `bekletilen adim ekran degistigi icin dururken engel penceresi varsa neden ENGEL`() {
        val ig = SahteInstagram(toplam = 20)
        ig.engel = true
        val d = DurmaKarari.son(Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI, "Beklerken Instagram ekranı değişti; dokunmadan durdum."), ig.goruntu())
        assertEquals(DurmaNedeni.ENGEL, d.neden)
    }

    @Test
    fun `kullanici durdurdugunda ekranda engel varsa neden ENGEL`() {
        val ig = SahteInstagram(toplam = 20)
        ig.engel = true
        assertEquals(DurmaNedeni.ENGEL, DurmaKarari.son(Adim.Dur(DurmaNedeni.KULLANICI), ig.goruntu()).neden)
    }

    @Test
    fun `baslarken baslik yok ama engel penceresi varsa neden ENGEL`() {
        val e = yalnizEngel()
        assertEquals(null, e.turTahmini())
        assertEquals(DurmaNedeni.ENGEL, DurmaKarari.son(Adim.Dur(DurmaNedeni.YANLIS_EKRAN), e).neden)
    }

    @Test
    fun `ekran okunamazsa neden degismez`() {
        val d = Adim.Dur(DurmaNedeni.KULLANICI)
        assertSame(d, DurmaKarari.son(d, null))
    }

    @Test
    fun `engel ifadesi gecen kullanici yorumu 24 saat beklemesini baslatmaz`() {
        val satirlar = listOf("harika", "Daha Sonra Tekrar Dene", "Try Again Later").mapIndexed { i, t ->
            val y = 400 + i * 200
            UiDugum(10 + i * 2, "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, y, 1080, y + 180), cocuklar = listOf(
                UiDugum(11 + i * 2, "android.widget.TextView", metin = t, sinir = Dikdortgen(150, y + 20, 900, y + 160)),
            ))
        }
        val e = EkranAnalizi(UiDugum(0, cocuklar = listOf(
            UiDugum(1, "android.widget.FrameLayout", sinir = tam, cocuklar = listOf(
                UiDugum(2, "android.widget.TextView", metin = "Yorumlar", sinir = Dikdortgen(150, 100, 600, 200)),
                UiDugum(3, "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, 380, 1080, 2300), cocuklar = satirlar),
            )),
        )))
        val d = Adim.Dur(DurmaNedeni.KULLANICI)
        assertEquals(DurmaNedeni.KULLANICI, DurmaKarari.son(d, e).neden)
    }
}
