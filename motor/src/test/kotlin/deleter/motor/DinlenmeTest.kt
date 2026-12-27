package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Denetim rutini (27 Aralık öğlen): dinlenmede çıkan engel ve binlik ayraçlı sayaç. */
class DinlenmeTest {
    @Test
    fun `dinlenme sirasinda cikip kapanan engel uyarisi da durdurur`() {
        val ig = SahteInstagram(toplam = 600)
        val m = Motor(Tur.BEGENI, false, HizAyari.TEMKINLI, gunlukKalan = 300, partiBoyutu = 50, rastgele = Random(20))
        var saat = 0L
        var engelBas = -1L
        var d: Adim.Dur? = null
        var dinlenmedeDokunus = 0
        for (i in 0 until 50_000) {
            // İlk parti silindikten 2 sn sonra engel penceresi çıkar, kullanıcı 4 sn sonra Tamam'a basar.
            if (m.partiSayisi == 1 && engelBas < 0) engelBas = saat + 2_000
            ig.engel = engelBas >= 0 && saat >= engelBas && saat < engelBas + 4_000
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) { d = a; break }
            if (m.sonAsama == Asama.DINLENME && (a is Adim.Dokun || a is Adim.Coklu)) dinlenmedeDokunus++
            ig.uygula(a)
            saat += a.sonraBekle
        }
        assertEquals(DurmaNedeni.ENGEL, d?.neden, "silinen ${ig.silinen}, ${d?.ayrinti}")
        assertEquals(50, ig.silinen)
        assertEquals(0, dinlenmedeDokunus)
    }

    @Test
    fun `dinlenmenin toplam suresi ayardan kisa olmaz ve dinlenirken dokunulmaz`() {
        val ig = SahteInstagram(toplam = 150)
        val m = Motor(Tur.BEGENI, false, HizAyari.TEMKINLI, gunlukKalan = 300, partiBoyutu = 50, rastgele = Random(21))
        val dinlenmeler = ArrayList<Long>()
        var suren = 0L
        for (i in 0 until 50_000) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) break
            if (m.sonAsama == Asama.DINLENME) {
                assertTrue(a is Adim.Bekle, "dinlenirken yalnızca beklenir: $a")
                assertTrue(a.sonraBekle <= 1_000, "dinlenme parçası en çok 1 sn: ${a.sonraBekle}")
                suren += a.sonraBekle
            } else if (suren > 0) { dinlenmeler += suren; suren = 0 }
            ig.uygula(a)
        }
        assertTrue(dinlenmeler.size >= 2, "$dinlenmeler")
        assertTrue(dinlenmeler.all { it >= HizAyari.TEMKINLI.partiArasiMinMs }, "$dinlenmeler")
    }

    @Test
    fun `binlik ayracli sayilar dogru okunur`() {
        assertEquals(1000, Metin.sayi("Beğenmekten Vazgeç (1.000)"))
        assertEquals(1000, Metin.sayi("Unlike (1,000)"))
        assertEquals(1234, Metin.sayi("Unlike (1 234)"))
        assertEquals(1234, Metin.sayi("Unlike (1\u00A0234)"))
        assertEquals(12, Metin.sayi("Sil (12)"))
        assertEquals(3, Metin.sayi("Beğenmekten Vazgeç (3)"))
    }

    @Test
    fun `binlik ayracli sayacta gunluk sinir asilmaz ve sayim eksik kalmaz`() {
        for (bicim in listOf<(Int) -> String>({ "%,d".format(it).replace(',', '.') }, { "%,d".format(it) })) {
            val ig = SahteInstagram(toplam = 6000)
            ig.sayiYazimi = bicim
            ig.kaydirmaAdimi = 15
            var kayit = 0
            val m = Motor(Tur.BEGENI, false, HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000), gunlukKalan = 1500,
                partiBoyutu = Int.MAX_VALUE, rastgele = Random(22)) { kayit += it }
            for (i in 0 until 200_000) { val a = m.adim(ig.goruntu()); if (a is Adim.Dur) break; ig.uygula(a) }
            assertTrue(ig.silinen <= 1500, "${bicim(1234)}: ${ig.silinen} silindi")
            assertTrue(kayit >= ig.silinen, "${bicim(1234)}: sayılan $kayit, silinen ${ig.silinen}")
        }
    }
}

class TakipDinlenmeTest {
    @Test
    fun `takipten cikmada da dinlenme okuma parcalarina bolunur`() {
        val s = SahteTakip(toplam = 4, gizliHer = 0)
        val m = Motor(Tur.TAKIP, false, HizAyari.TEMKINLI, gunlukKalan = 50, rastgele = Random(23))
        var parca = 0
        for (i in 0 until 20_000) {
            val a = m.adim(s.goruntu())
            if (a is Adim.Dur) break
            if (m.sonAsama == Asama.DINLENME) {
                assertTrue(a is Adim.Bekle && a.sonraBekle <= 1_000, "dinlenme parçası: $a")
                parca++
            }
            s.uygula(a)
        }
        assertTrue(parca > 3, "dinlenme hiç parçalanmadı")
    }
}
