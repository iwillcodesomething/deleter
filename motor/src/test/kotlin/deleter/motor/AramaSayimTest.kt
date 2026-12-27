package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Denetim rutini (27 Aralık 21.21): "Tümünü temizle" listeyi eksik sayıp günlük sınırı aşıyordu. */
class AramaSayimTest {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    private fun calistir(s: SahteAramalar, kalan: Int, deneme: Boolean = false): Triple<Adim.Dur?, Int, Int> {
        var kayit = 0
        val m = Motor(Tur.ARAMA, deneme = deneme, hiz = hizli, gunlukKalan = kalan, rastgele = Random(40)) { kayit += it }
        val once = s.adet
        var d: Adim.Dur? = null
        for (i in 0 until 20_000) { val a = m.adim(s.goruntu()); if (a is Adim.Dur) { d = a; break }; s.uygula(a) }
        return Triple(d, once - s.adet, kayit)
    }

    @Test
    fun `kaydirilabilir gorunmeyen liste de sonuna kadar sayilir ve sinir asilmaz`() {
        val (d, silinen, kayit) = calistir(SahteAramalar(adet = 500, listeKayar = false), kalan = 300)
        assertEquals(0, silinen, "${d?.neden}: ${d?.ayrinti}")
        assertEquals(0, kayit)
        assertEquals(DurmaNedeni.GUNLUK_SINIR, d?.neden, d?.ayrinti)
    }

    @Test
    fun `kaydirilabilir gorunmeyen kisa liste yine temizlenir ve tam sayilir`() {
        for (adet in listOf(5, 30, 97)) {
            val (d, silinen, kayit) = calistir(SahteAramalar(adet = adet, listeKayar = false), kalan = 100)
            assertEquals(DurmaNedeni.LISTE_BOS, d?.neden, "$adet: ${d?.ayrinti}")
            assertEquals(adet, silinen)
            assertEquals(adet, kayit)
        }
    }

    @Test
    fun `ayirt edilemeyen satirlarda hic basilmaz`() {
        val s = SahteAramalar(adet = 500, ayniYazi = true)
        val (d, silinen, kayit) = calistir(s, kalan = 300)
        assertEquals(0, silinen, "${d?.neden}: ${d?.ayrinti}")
        assertEquals(0, kayit)
        assertEquals(0, s.dokunus)
        assertTrue(d?.neden != DurmaNedeni.LISTE_BOS, "${d?.neden}")
    }

    @Test
    fun `kaydirma sinirinda bitmeyen liste silinmez`() {
        val s = SahteAramalar(adet = 2000)
        val (d, silinen, kayit) = calistir(s, kalan = 1500)
        assertEquals(0, silinen, "${d?.neden}: ${d?.ayrinti}")
        assertEquals(0, kayit)
        assertEquals(0, s.dokunus)
    }

    @Test
    fun `denemede hicbir seye dokunulmaz`() {
        for (kayar in listOf(true, false)) {
            val s = SahteAramalar(adet = 500, listeKayar = kayar)
            val (d, silinen, _) = calistir(s, kalan = 300, deneme = true)
            assertEquals(DurmaNedeni.DENEME_TAMAM, d?.neden, d?.ayrinti)
            assertEquals(0, silinen)
            assertEquals(0, s.dokunus)
        }
    }
}
