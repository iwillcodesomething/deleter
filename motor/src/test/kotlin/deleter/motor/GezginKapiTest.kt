package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Denetim rutini (28 Aralık öğle): "Git" pencere denetiminden geçmiyor ve engelde 24 saat beklemesi başlamıyordu. */
class GezginKapiTest {
    private val ig = "com.instagram.android"
    private val ben = "io.github.iwillcodesomething.deleter"
    private val tam = Dikdortgen(0, 0, 1080, 2340)
    private val instagram = PencereBilgisi(PencereTuru.UYGULAMA, 1, ig, tam)

    /** Profil sekmesi görünen bir Instagram ekranı. */
    private fun anaEkran(ek: String = "") = UiDugum(0, cocuklar = listOf(
        UiDugum(1, "android.widget.FrameLayout", sinir = tam, cocuklar = listOf(
            UiDugum(2, "android.widget.TextView", metin = "Akış$ek", sinir = Dikdortgen(40, 100, 600, 200)),
            UiDugum(3, "android.widget.Button", aciklama = "Profil", tiklanabilir = true, sinir = Dikdortgen(900, 2200, 1080, 2340)),
        )),
    ))

    @Test
    fun `git adimi ustte baska uygulama varken dokunmaz`() {
        val g = Gezgin(EkranTuru.HAREKETLERIN)
        val kapi = AdimKapisi(ig, ben)
        val arama = PencereBilgisi(PencereTuru.UYGULAMA, 5, "com.arama", tam)
        val a = kapi.adim(anaEkran(), listOf(instagram, arama)) { g.adim(EkranAnalizi(anaEkran())) }
        assertIs<Adim.Dur>(a, "$a")
        assertEquals(DurmaNedeni.EKRANDAN_CIKILDI, a.neden)
    }

    @Test
    fun `git adimi belirsizlikte bekler, ekran degisirse dokunmaz`() {
        val g = Gezgin(EkranTuru.HAREKETLERIN)
        val kapi = AdimKapisi(ig, ben)
        val okunamayan = PencereBilgisi(PencereTuru.UYGULAMA, 5, null, tam)
        val ilk = kapi.adim(anaEkran(), listOf(instagram, okunamayan)) { g.adim(EkranAnalizi(anaEkran())) }
        assertIs<Adim.Bekle>(ilk, "$ilk")
        var uretildi = false
        val ikinci = kapi.adim(anaEkran(" yeni"), listOf(instagram)) { uretildi = true; g.adim(EkranAnalizi(anaEkran(" yeni"))) }
        assertIs<Adim.Dur>(ikinci, "$ikinci")
        assertTrue(!uretildi, "bekleyen adım varken yeni adım üretilmemeli")
    }

    @Test
    fun `git adimi ekran ayni kaldiysa beklemeden sonra uygulanir`() {
        val g = Gezgin(EkranTuru.HAREKETLERIN)
        val kapi = AdimKapisi(ig, ben)
        val okunamayan = PencereBilgisi(PencereTuru.UYGULAMA, 5, null, tam)
        assertIs<Adim.Bekle>(kapi.adim(anaEkran(), listOf(instagram, okunamayan)) { g.adim(EkranAnalizi(anaEkran())) })
        val a = kapi.adim(anaEkran(), listOf(instagram)) { error("yeni adım üretilmemeli") }
        assertIs<Adim.Dokun>(a, "$a")
    }

    @Test
    fun `git sirasinda engel 24 saat beklemesini baslatir`() {
        val i = Ilerleme().durdu(DurmaNedeni.ENGEL, 1_000_000L)
        assertTrue(i.engelBekleniyor(1_000_000L + 60_000L))
        val j = Ilerleme().durdu(DurmaNedeni.EKRANDAN_CIKILDI, 1_000_000L)
        assertTrue(!j.engelBekleniyor(1_000_000L + 60_000L))
    }

    @Test
    fun `git beklerken engel penceresi acilirsa neden ENGEL`() {
        val g = Gezgin(EkranTuru.HAREKETLERIN)
        val kapi = AdimKapisi(ig, ben)
        val okunamayan = PencereBilgisi(PencereTuru.UYGULAMA, 5, null, tam)
        assertIs<Adim.Bekle>(kapi.adim(anaEkran(), listOf(instagram, okunamayan)) { g.adim(EkranAnalizi(anaEkran())) })
        val engelli = UiDugum(0, cocuklar = listOf(
            UiDugum(1, "android.widget.FrameLayout", sinir = Dikdortgen(100, 900, 980, 1700), cocuklar = listOf(
                UiDugum(2, "android.widget.TextView", metin = "Daha Sonra Tekrar Dene", sinir = Dikdortgen(120, 950, 960, 1050)),
                UiDugum(3, "android.widget.Button", metin = "Tamam", tiklanabilir = true, sinir = Dikdortgen(120, 1400, 960, 1550)),
            )),
        ))
        val a = kapi.adim(engelli, listOf(instagram)) { error("yeni adım üretilmemeli") }
        assertIs<Adim.Dur>(a, "$a")
        assertEquals(DurmaNedeni.ENGEL, a.neden)
    }
}
