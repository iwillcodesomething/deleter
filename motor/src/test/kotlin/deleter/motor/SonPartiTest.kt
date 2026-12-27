package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Denetim rutini (27 Aralık akşam): son partiden sonra gelen engel ve onayda artan sayaç. */
class SonPartiTest {
    private fun sonrakiEngel(gecikme: Long, toplam: Int): Pair<Adim.Dur?, SahteInstagram> {
        val ig = SahteInstagram(toplam = toplam)
        val m = Motor(Tur.BEGENI, false, HizAyari.TEMKINLI, gunlukKalan = 100, partiBoyutu = 100, rastgele = Random(30))
        var saat = 0L
        var engelBas = -1L
        var d: Adim.Dur? = null
        for (i in 0 until 50_000) {
            if (ig.silinen >= minOf(100, toplam) && engelBas < 0) engelBas = saat + gecikme
            if (engelBas >= 0 && saat >= engelBas) ig.engel = true
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) { d = a; break }
            ig.uygula(a)
            saat += a.sonraBekle
        }
        return d to ig
    }

    @Test
    fun `gunluk siniri dolduran partiden sonra gelen engel de ENGEL ile durdurur`() {
        for (gecikme in listOf(0L, 1_000L, 3_000L)) {
            val (d, ig) = sonrakiEngel(gecikme, toplam = 300)
            assertEquals(DurmaNedeni.ENGEL, d?.neden, "engel ${gecikme} ms sonra: ${d?.ayrinti}")
            assertEquals(100, ig.silinen)
        }
    }

    @Test
    fun `liste bosaldiktan sonra gelen engel de ENGEL ile durdurur`() {
        for (gecikme in listOf(0L, 1_000L, 3_000L)) {
            val (d, ig) = sonrakiEngel(gecikme, toplam = 80)
            assertEquals(DurmaNedeni.ENGEL, d?.neden, "engel ${gecikme} ms sonra: ${d?.ayrinti}")
            assertEquals(80, ig.silinen)
        }
    }

    @Test
    fun `engel gelmezse son partiden sonra yine gunluk sinirda durur`() {
        val ig = SahteInstagram(toplam = 300)
        val m = Motor(Tur.BEGENI, false, HizAyari.TEMKINLI, gunlukKalan = 100, partiBoyutu = 100, rastgele = Random(31))
        var d: Adim.Dur? = null
        var dokunus = 0
        for (i in 0 until 50_000) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) { d = a; break }
            if (ig.silinen >= 100 && (a is Adim.Dokun || a is Adim.Coklu)) dokunus++
            ig.uygula(a)
        }
        assertEquals(DurmaNedeni.GUNLUK_SINIR, d?.neden)
        assertEquals(100, ig.silinen)
        assertEquals(0, dokunus, "son partiden sonra hiçbir şeye dokunulmamalı")
    }

    @Test
    fun `onaydan once sayac artmissa onaylamaz ve gunluk sinir asilmaz`() {
        val ig = SahteInstagram(toplam = 500, secimGecikmesi = 12)
        var kayit = 0
        val m = Motor(Tur.BEGENI, false, HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000), gunlukKalan = 300,
            partiBoyutu = Int.MAX_VALUE, rastgele = Random(1)) { kayit += it }
        for (i in 0 until 200_000) { val a = m.adim(ig.goruntu()); if (a is Adim.Dur) break; ig.uygula(a) }
        assertTrue(ig.silinen <= 300, "${ig.silinen} silindi, sınır 300")
        assertTrue(kayit >= ig.silinen, "sayılan $kayit, silinen ${ig.silinen}")
    }
}

class TakipSonIzlemeTest {
    @Test
    fun `son takipten cikmadan sonra gelen engel de ENGEL ile durdurur`() {
        val s = SahteTakip(toplam = 10, gizliHer = 0)
        val m = Motor(Tur.TAKIP, false, HizAyari.TEMKINLI, gunlukKalan = 3, rastgele = Random(32))
        var d: Adim.Dur? = null
        var engelGoster = false
        var saat = 0L
        var engelBas = -1L
        for (i in 0 until 20_000) {
            // Üçüncü takipten çıkmadan 2 sn sonra engel penceresi çıkar.
            if (s.cikilan >= 3 && engelBas < 0) engelBas = saat + 2_000
            if (engelBas >= 0 && saat >= engelBas) engelGoster = true
            val e = if (engelGoster) EkranAnalizi(UiDugum(0, cocuklar = listOf(
                UiDugum(1, "android.widget.TextView", metin = "Daha Sonra Tekrar Dene", sinir = Dikdortgen(120, 950, 960, 1100)),
                UiDugum(2, "android.widget.Button", metin = "Tamam", tiklanabilir = true, sinir = Dikdortgen(120, 1400, 960, 1550)),
            ))) else s.goruntu()
            val a = m.adim(e)
            if (a is Adim.Dur) { d = a; break }
            if (!engelGoster) s.uygula(a)
            saat += a.sonraBekle
        }
        assertEquals(DurmaNedeni.ENGEL, d?.neden, d?.ayrinti)
        assertEquals(3, s.cikilan)
    }
}
