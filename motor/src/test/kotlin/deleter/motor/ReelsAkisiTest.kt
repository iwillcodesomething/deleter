package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Denetim rutini (29 Aralık sabah): Reels akışı arşiv ekranı sanılmasın; alt çubuktaki Reels tür tahminini bozmasın. */
class ReelsAkisiTest {
    private fun altCubuk() = listOf("Ana sayfa", "Reels", "Profil").mapIndexed { i, y ->
        val x = 100 + i * 400
        UiDugum(800 + i, "android.widget.FrameLayout", aciklama = y, tiklanabilir = true, sinir = Dikdortgen(x, 2200, x + 300, 2330))
    }

    @Test
    fun `reels akisi arsiv turu sayilmaz`() {
        val akis = EkranAnalizi(UiDugum(0, cocuklar = listOf(UiDugum(1, "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340),
            cocuklar = listOf(UiDugum(2, "android.widget.TextView", metin = "Reels", sinir = Dikdortgen(40, 80, 400, 180))) + altCubuk()))))
        assertNull(akis.turTahmini())
    }

    @Test
    fun `arsivdeki reels ekrani yine arsiv turu`() {
        val ig = SahteInstagram(toplam = 5, tur = Tur.GONDERI_ARSIV)
        ig.baslikYerine = "Reels"
        assertEquals(Tur.GONDERI_ARSIV, ig.goruntu().turTahmini())
    }

    @Test
    fun `alt cubukta reels gorunurken begeniler ve yorumlar tahmini bozulmaz`() {
        for (tur in listOf(Tur.BEGENI, Tur.YORUM)) for (en in listOf(false, true)) {
            val e = SahteInstagram(toplam = 5, tur = tur, ingilizce = en).goruntu()
            val k = EkranAnalizi(UiDugum(-1, cocuklar = e.kok.cocuklar + UiDugum(799, "android.widget.FrameLayout", sinir = Dikdortgen(0, 2190, 1080, 2340), cocuklar = altCubuk())))
            assertEquals(tur, k.turTahmini(), "$tur en=$en")
        }
    }
}
