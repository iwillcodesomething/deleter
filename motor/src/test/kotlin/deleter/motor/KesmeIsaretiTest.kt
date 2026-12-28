package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Denetim rutini (28 Aralık gece): kıvrık kesme işaretli (’) hata uyarıları tanınmıyordu. */
class KesmeIsaretiTest {
    private val hiz = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)
    private val ok = Dikdortgen(120, 1400, 960, 1550)

    private fun hataPenceresi(yazi: String) = UiDugum(900, "android.widget.FrameLayout", sinir = Dikdortgen(100, 900, 980, 1700), cocuklar = listOf(
        UiDugum(901, "android.widget.TextView", metin = yazi, sinir = Dikdortgen(120, 950, 960, 1050)),
        UiDugum(902, "android.widget.Button", metin = "OK", tiklanabilir = true, sinir = ok),
    ))

    private fun ustune(e: EkranAnalizi, pencere: UiDugum) = EkranAnalizi(UiDugum(-1, cocuklar = e.kok.cocuklar + pencere))

    @Test
    fun `iki kesme isaretiyle de hata uyarisi taninir`() {
        for (y in listOf("Couldn't unlike", "Couldn’t unlike", "Couldn’t delete comments", "Couldn‘t delete", "Couldnʼt unlike")) {
            val e = ustune(SahteInstagram(toplam = 5, ingilizce = true).goruntu(), hataPenceresi(y))
            assertTrue(e.hataVar, y)
        }
    }

    @Test
    fun `silme sonrasi hata uyarisi iki bicimde de partiyi gecirmez`() {
        for (y in listOf("Couldn't unlike", "Couldn’t unlike")) {
            val ig = SahteInstagram(toplam = 30, ingilizce = true)
            val m = Motor(Tur.BEGENI, false, hiz, gunlukKalan = 300, partiBoyutu = 10, rastgele = Random(80))
            var onaylandi = false
            for (i in 0 until 5_000) {
                val a = m.adim(ig.goruntu())
                ig.uygula(a)
                if (m.faz == Motor.Faz.SILINIYOR && a is Adim.Dokun && !ig.onayAcik && ig.silinen > 0) { onaylandi = true; break }
            }
            assertTrue(onaylandi, "onaya varılmadı")
            val a = m.adim(ustune(ig.goruntu(), hataPenceresi(y)))
            assertIs<Adim.Dokun>(a, "$y: $a")
            assertTrue(ok.icerir(a.x, a.y), "$y: OK'ye dokunulmalı, $a")
            assertEquals(Motor.Faz.BASLA, m.faz, y)
        }
    }

    @Test
    fun `etiket eslesmesi ve tani maskelemesi bozulmaz`() {
        assertTrue(Etiketler.eslesir("Unlike", Etiketler.BEGENI_KALDIR))
        assertTrue(Etiketler.eslesir("Beğenmekten Vazgeç", Etiketler.BEGENI_KALDIR))
        assertEquals(Metin.normal("Couldn't unlike"), Metin.normal("Couldn’t unlike"))
        // Kişisel yazılar, kesme işareti biçiminden bağımsız olarak maskelenir.
        for (y in listOf("Ayşe’nin doğum günü", "Ayşe'nin doğum günü", "Can’t wait!")) {
            val m = Tani.maskele(y)
            assertTrue(m != y && m?.contains("Ayşe") != true && m?.contains("wait") != true, "$y -> $m")
        }
        assertEquals("İptal", Tani.maskele("İptal"))
    }
}
