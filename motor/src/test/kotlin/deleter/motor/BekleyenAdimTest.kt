package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

/** Koordinatörün PR #16 incelemesi: bekletilen adım ekran yeniden okunmadan, bayat koordinatla uygulanıyordu. */
class BekleyenAdimTest {
    private val hiz = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    /** Motoru onaya dokunacağı adıma kadar sürer; o andaki ekranı, adımı ve sayılanı döner. */
    private fun onayAdimi(s: SahteInstagram): Triple<UiDugum, Adim.Dokun, () -> Int> {
        var kayit = 0
        val m = Motor(Tur.BEGENI, false, hiz, gunlukKalan = 300, partiBoyutu = 10, rastgele = Random(60)) { kayit += it }
        for (i in 0 until 5_000) {
            val e = s.goruntu()
            val a = m.adim(e)
            if (m.faz == Motor.Faz.SILINIYOR && a is Adim.Dokun && s.onayAcik) return Triple(e.kok, a, { kayit })
            s.uygula(a)
        }
        error("onay adımına varılmadı")
    }

    @Test
    fun `ekran ayni kaldiysa bekletilen adim uygulanir`() {
        val s = SahteInstagram(toplam = 30)
        val (eski, adim, _) = onayAdimi(s)
        val yeni = BekleyenAdim.yenile(eski, s.goruntu().kok, adim)
        assertNotNull(yeni)
        assertEquals(adim.x to adim.y, (yeni as Adim.Dokun).x to yeni.y)
    }

    @Test
    fun `beklerken onay penceresi kapanirsa dokunulmaz ve parti bir kez sayili kalir`() {
        val s = SahteInstagram(toplam = 30)
        val (eski, adim, sayilan) = onayAdimi(s)
        val once = sayilan()
        s.onayAcik = false
        assertNull(BekleyenAdim.yenile(eski, s.goruntu().kok, adim))
        assertEquals(once, sayilan())
        assertEquals(0, s.silinen)
    }

    @Test
    fun `beklerken baska ekrana gecilirse dokunulmaz`() {
        val s = SahteInstagram(toplam = 30)
        val (eski, adim, _) = onayAdimi(s)
        s.onayAcik = false
        s.secimModu = false
        s.baslikYerine = "Gönderiler"
        assertNull(BekleyenAdim.yenile(eski, s.goruntu().kok, adim))
    }

    @Test
    fun `beklerken secim sayisi degisirse onaylanmaz`() {
        val s = SahteInstagram(toplam = 30)
        val (eski, adim, _) = onayAdimi(s)
        s.secili.add(s.secili.size + 100)
        assertNull(BekleyenAdim.yenile(eski, s.goruntu().kok, adim))
    }

    @Test
    fun `kaydirma da yalniz liste ayniysa yeniden denenir`() {
        val s = SahteInstagram(toplam = 30)
        val e = s.goruntu()
        val l = EkranAnalizi(e.kok).liste!!
        val k = Adim.Kaydir(l.no, l.sinir, 100)
        assertNotNull(BekleyenAdim.yenile(e.kok, s.goruntu().kok, k))
        s.baslikYerine = "Gönderiler"
        assertNull(BekleyenAdim.yenile(e.kok, s.goruntu().kok, k))
    }
}
