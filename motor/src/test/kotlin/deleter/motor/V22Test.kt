package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class V22Test {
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
    fun `gonderiler ekrani arsiv olarak tanınır`() {
        for (en in listOf(false, true)) {
            val ig = SahteInstagram(toplam = 5, tur = Tur.GONDERI_ARSIV, ingilizce = en)
            assertEquals(Tur.GONDERI_ARSIV, ig.goruntu().turTahmini())
        }
        // Kalıcı silme ekranı aynı: başlıktan kalıcı tür çıkmaz.
        val sil = SahteInstagram(toplam = 5, tur = Tur.GONDERI_SIL)
        assertEquals(Tur.GONDERI_ARSIV, sil.goruntu().turTahmini())
    }

    @Test
    fun `gonderiler arsive tasinir`() {
        val ig = SahteInstagram(toplam = 26, tur = Tur.GONDERI_ARSIV)
        val m = Motor(Tur.GONDERI_ARSIV, deneme = false, hiz = hizli, gunlukKalan = 1000, rastgele = Random(60))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(26, ig.silinen, "sahte ekranda arşivlenen")
    }

    @Test
    fun `kalici silme onaysiz hicbir seye dokunmadan durur`() {
        val ig = SahteInstagram(toplam = 12, tur = Tur.GONDERI_SIL)
        val m = Motor(Tur.GONDERI_SIL, deneme = false, hiz = hizli, gunlukKalan = 1000, rastgele = Random(61))
        assertEquals(DurmaNedeni.KALICI_KAPALI, calistir(ig, m).neden)
        assertEquals(0, ig.silinen)
        assertEquals(0, ig.kareDokunusu + ig.tiklamaSayisi + ig.parmakSayisi)
        assertTrue(!ig.secimModu)
    }

    @Test
    fun `kalici silme denemesi onaysiz da calisir ama silmez`() {
        val ig = SahteInstagram(toplam = 12, tur = Tur.GONDERI_SIL)
        val m = Motor(Tur.GONDERI_SIL, deneme = true, hiz = hizli, gunlukKalan = 1000, rastgele = Random(62))
        assertEquals(DurmaNedeni.DENEME_TAMAM, calistir(ig, m).neden)
        assertEquals(0, ig.silinen)
    }

    @Test
    fun `kalici silme acik onayla calisir`() {
        val ig = SahteInstagram(toplam = 9, tur = Tur.GONDERI_SIL)
        val m = Motor(Tur.GONDERI_SIL, deneme = false, hiz = hizli, gunlukKalan = 1000, kaliciOnay = true, rastgele = Random(63))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(9, ig.silinen)
    }

    @Test
    fun `arsiv kalici degil, kalici silme kalici`() {
        assertTrue(!Tur.GONDERI_ARSIV.kalici)
        assertTrue(Tur.GONDERI_SIL.kalici)
        assertTrue(Tur.values().filter { it.kalici } == listOf(Tur.GONDERI_SIL))
    }
}
