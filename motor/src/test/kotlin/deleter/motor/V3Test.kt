package deleter.motor

import java.io.File
import java.util.TimeZone
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class V3Test {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    private fun calistir(ig: SahteInstagram, m: Motor): Adim.Dur {
        repeat(5_000) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) return a
            ig.uygula(a)
        }
        error("durmadı")
    }

    @Test
    fun `silme listeye yansimazsa durur, parti yine de sayilir`() {
        val ig = SahteInstagram(toplam = 30, silmeYansimaz = true)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizli, gunlukKalan = 1000, partiBoyutu = 10, rastgele = Random(70))
        val d = calistir(ig, m)
        assertEquals(DurmaNedeni.DOGRULANAMADI, d.neden, d.ayrinti)
        // Instagram silmiş de olabilir (liste geç yenilenir): günlük sınır için parti onayda sayılır (denetim, 26 Aralık).
        assertEquals(10, m.silinen, "onaylanan parti sayılır, doğrulanamasa da")
    }

    @Test
    fun `silme yansiyinca dogrulama gecer`() {
        for (boy in listOf(10, 100)) {
            val ig = SahteInstagram(toplam = 64)
            val m = Motor(Tur.BEGENI, deneme = false, hiz = hizli, gunlukKalan = 1000, partiBoyutu = boy, rastgele = Random(71))
            assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
            assertEquals(64, m.silinen)
        }
    }

    @Test
    fun `hatirlatma engelden 24 saat sonra, gunluk sinirda ertesi sabah`() {
        val tz = TimeZone.getTimeZone("Europe/Istanbul")
        val simdi = 1_766_430_000_000L // 2025-12-22 ~22:00 İstanbul
        val engel = simdi - 3_600_000L
        assertEquals(engel + 24 * 3_600_000L, Hatirlatma.zaman(DurmaNedeni.ENGEL, simdi, engel, tz))
        val sabah = Hatirlatma.zaman(DurmaNedeni.GUNLUK_SINIR, simdi, 0, tz)!!
        val c = java.util.Calendar.getInstance(tz).apply { timeInMillis = sabah }
        assertEquals(9, c.get(java.util.Calendar.HOUR_OF_DAY))
        assertTrue(sabah > simdi && sabah - simdi < 24 * 3_600_000L)
        assertNull(Hatirlatma.zaman(DurmaNedeni.LISTE_BOS, simdi, 0, tz))
        assertNull(Hatirlatma.zaman(DurmaNedeni.KULLANICI, simdi, 0, tz))
    }

    @Test
    fun `regresyon seti tum gercek dokumleri tanir`() {
        val klasor = File(TaniOkuyucu::class.java.getResource("/tani")!!.toURI())
        val beklenen = TaniOkuyucu.kaynak("beklenen.txt").lines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .associate { it.substringBefore(':').trim() to EkranTuru.valueOf(it.substringAfter(':').trim()) }
        val dokumler = klasor.listFiles()!!.map { it.name }.filter { it.endsWith(".txt") && it != "beklenen.txt" }.sorted()
        assertTrue(dokumler.isNotEmpty())
        for (ad in dokumler) {
            val tur = beklenen[ad] ?: error("$ad için beklenen.txt'de satır yok")
            assertEquals(tur, EkranTanima.tur(TaniOkuyucu.oku(TaniOkuyucu.kaynak(ad))), ad)
        }
    }

    @Test
    fun `telefon yeniden baslayinca hatirlatma kaybolmaz`() {
        assertEquals(Hatirlatma.Acilis.YENIDEN_KUR, Hatirlatma.acilista(true, 2_000, 1_000))
        assertEquals(Hatirlatma.Acilis.SIMDI_GOSTER, Hatirlatma.acilista(true, 1_000, 2_000))
        assertEquals(Hatirlatma.Acilis.YOK, Hatirlatma.acilista(false, 2_000, 1_000))
        assertEquals(Hatirlatma.Acilis.YOK, Hatirlatma.acilista(true, 0, 1_000))
    }

    @Test
    fun `tani raporu uyari ifadesi gecen yorumu acik etmez`() {
        val yorum = "Ayşe'ye söyle daha sonra tekrar dene, bugün evde değilim"
        val m = Tani.maskele(yorum)!!
        assertFalse(m.contains("Ayşe"), m)
        assertTrue(m.contains("daha sonra tekrar dene"), m)
        assertEquals("Daha Sonra Tekrar Dene", Tani.maskele("Daha Sonra Tekrar Dene"))
        assertTrue(Etiketler.icerir(m, Etiketler.ENGEL), "maskeli yazı test verisinde yine engel sayılmalı")
    }
}
