package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals

/** Denetim rutini (28 Aralık öğle): tanıma ile motorun kabul ettiği ekranlar tutarlı olsun. */
class EkranKabulTest {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    private fun calistir(ig: SahteInstagram, tur: Tur, degistir: (Int) -> Unit = {}): Adim.Dur? {
        val m = Motor(tur, deneme = false, hiz = hizli, gunlukKalan = 1000, partiBoyutu = 4, rastgele = Random(70))
        for (i in 0 until 20_000) {
            degistir(ig.silinen)
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) return a
            ig.uygula(a)
        }
        return null
    }

    @Test
    fun `kaydedilenlerin tum gonderiler ekraninda calisir`() {
        for ((baslik, en) in listOf("Tüm gönderiler" to false, "All posts" to true)) {
            val ig = SahteInstagram(toplam = 12, tur = Tur.KAYDEDILEN, ingilizce = en)
            ig.baslikYerine = baslik
            assertEquals(Tur.KAYDEDILEN, ig.goruntu().turTahmini(), baslik)
            val d = calistir(ig, Tur.KAYDEDILEN)
            assertEquals(DurmaNedeni.LISTE_BOS, d?.neden, "$baslik: ${d?.ayrinti}")
            assertEquals(12, ig.silinen, baslik)
        }
    }

    @Test
    fun `kaydedilenlerde baslayan is baska ekrana gecilince durur`() {
        val ig = SahteInstagram(toplam = 12, tur = Tur.KAYDEDILEN)
        val d = calistir(ig, Tur.KAYDEDILEN) { if (it >= 4) ig.baslikYerine = "Gönderiler" }
        assertEquals(DurmaNedeni.YANLIS_EKRAN, d?.neden, d?.ayrinti)
        assertEquals(4, ig.silinen)
    }
}
