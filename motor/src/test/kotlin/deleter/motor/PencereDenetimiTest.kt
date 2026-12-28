package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** Denetim rutini (28 Aralık sabah): üst pencere denetimi emin olamayınca "engel yok" sayıyordu. */
class PencereDenetimiTest {
    private val ig = "com.instagram.android"
    private val ben = "io.github.iwillcodesomething.deleter"
    private val tamEkran = Dikdortgen(0, 0, 1080, 2340)
    private val instagram = PencereBilgisi(PencereTuru.UYGULAMA, 1, ig, tamEkran)
    private val dokun = Adim.Dokun(5, 540, 1200, tikla = true, sonraBekle = 100)
    private fun bekci() = PencereBekcisi(ig, ben)

    @Test
    fun `koku okunamayan ust pencere dokunulacak yeri ortuyorsa dokunmaz, surerse durur`() {
        val b = bekci()
        val okunamayan = PencereBilgisi(PencereTuru.UYGULAMA, 3, null, Dikdortgen(100, 900, 980, 1700))
        val ilk = b.denetle(listOf(instagram, okunamayan), dokun)
        assertIs<PencereSonucu.Bekle>(ilk)
        val sonra = (1..PencereBekcisi.BEKLEME_SINIRI).map { b.denetle(listOf(instagram, okunamayan), dokun) }
        assertTrue(sonra.dropLast(1).all { it is PencereSonucu.Bekle })
        assertIs<PencereSonucu.Dur>(sonra.last())
    }

    @Test
    fun `pencereler okunamazsa ya da instagram penceresi yoksa dokunmaz`() {
        for (ws in listOf(null, listOf(PencereBilgisi(PencereTuru.UYGULAMA, 1, "com.baska", tamEkran)), emptyList())) {
            val b = bekci()
            assertIs<PencereSonucu.Bekle>(b.denetle(ws, dokun), "$ws")
            val sonra = (1..PencereBekcisi.BEKLEME_SINIRI).map { b.denetle(ws, dokun) }
            assertTrue(sonra.none { it is PencereSonucu.Uygula }, "$ws")
            assertIs<PencereSonucu.Dur>(sonra.last(), "$ws")
        }
    }

    @Test
    fun `kaydirma yolu ortuluyse kaydirilmaz`() {
        val liste = Dikdortgen(0, 380, 1080, 2300)
        val kaydir = Adim.Kaydir(3, liste, 300)
        val balon = PencereBilgisi(PencereTuru.UYGULAMA, 4, "com.sohbet", Dikdortgen(700, 1000, 900, 1200))
        assertIs<PencereSonucu.Dur>(bekci().denetle(listOf(instagram, balon), kaydir))
        val coklu = Adim.Coklu(listOf(Adim.Dokun(1, 100, 500, true, 0)), 100, kaydir = kaydir)
        assertIs<PencereSonucu.Dur>(bekci().denetle(listOf(instagram, balon), coklu))
        val okunamayan = balon.copy(paket = null)
        assertIs<PencereSonucu.Bekle>(bekci().denetle(listOf(instagram, okunamayan), kaydir))
    }

    @Test
    fun `durma mesajinda paket adi yok`() {
        val arama = PencereBilgisi(PencereTuru.UYGULAMA, 4, "com.samsung.android.incallui", Dikdortgen(0, 0, 1080, 2340))
        val d = bekci().denetle(listOf(instagram, arama), dokun)
        assertIs<PencereSonucu.Dur>(d)
        assertFalse("incallui" in d.ayrinti || "com." in d.ayrinti, d.ayrinti)
        val eski = "Ekrandan çıkıldı.\nInstagram'ın üstünde başka bir pencere (com.samsung.android.incallui) vardı; dokunmadan durdum."
        val temiz = Tani.paketGizle(eski)
        assertFalse("incallui" in temiz || "com." in temiz, temiz)
        assertTrue("1.1.0 sürümü, deleter.apk" == Tani.paketGizle("1.1.0 sürümü, deleter.apk"))
    }

    @Test
    fun `kendi panelimiz, ortmeyen sistem cubuklari ve instagram onay penceresi durdurmaz`() {
        val b = bekci()
        val ws = listOf(
            instagram,
            PencereBilgisi(PencereTuru.ERISILEBILIRLIK, 9, ben, Dikdortgen(0, 800, 120, 1500)),
            PencereBilgisi(PencereTuru.UYGULAMA, 8, ben, Dikdortgen(0, 800, 120, 1500)),
            PencereBilgisi(PencereTuru.SISTEM, 7, "com.android.systemui", Dikdortgen(0, 0, 1080, 90)),
            PencereBilgisi(PencereTuru.SISTEM, 7, null, Dikdortgen(0, 2250, 1080, 2340)),
            PencereBilgisi(PencereTuru.UYGULAMA, 2, ig, Dikdortgen(100, 900, 980, 1700)),
        )
        assertEquals(PencereSonucu.Uygula(dokun), b.denetle(ws, dokun))
        val kaydir = Adim.Kaydir(3, Dikdortgen(0, 380, 1080, 2200), 300)
        assertEquals(PencereSonucu.Uygula(kaydir), b.denetle(ws, kaydir))
    }

    @Test
    fun `coklu dokunusta ortulu kareler cikarilir, kisa okunamama sonrasi devam edilir`() {
        val b = bekci()
        val c = Adim.Coklu(listOf(Adim.Dokun(1, 100, 500, true, 0), Adim.Dokun(2, 800, 1100, true, 0)), 100)
        val balon = PencereBilgisi(PencereTuru.UYGULAMA, 4, "com.sohbet", Dikdortgen(700, 1000, 900, 1200))
        val r = b.denetle(listOf(instagram, balon), c)
        assertIs<PencereSonucu.Uygula>(r)
        assertEquals(listOf(1), (r.adim as Adim.Coklu).dokunuslar.map { it.no })
        // Birkaç kez okunamayıp sonra açılırsa sayaç sıfırlanır ve sonraki okunamamalar yine beklemeyle başlar.
        repeat(3) { assertIs<PencereSonucu.Bekle>(b.denetle(null, dokun)) }
        assertIs<PencereSonucu.Uygula>(b.denetle(listOf(instagram), dokun))
        repeat(3) { assertIs<PencereSonucu.Bekle>(b.denetle(null, dokun)) }
    }

    @Test
    fun `onay dokunusu bekletilip durulsa da parti sayilmis kalir`() {
        val s = SahteInstagram(toplam = 30)
        var kayit = 0
        val m = Motor(Tur.BEGENI, false, HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000), gunlukKalan = 300,
            partiBoyutu = 10, rastgele = Random(50)) { kayit += it }
        for (i in 0 until 5_000) {
            val a = m.adim(s.goruntu())
            if (m.faz == Motor.Faz.SILINIYOR && a is Adim.Dokun) {
                // Onaya dokunulacakken üstte okunamayan pencere: dokunulmadan durulur.
                assertTrue(kayit >= 10, "onay öncesi sayılan $kayit")
                assertEquals(0, s.silinen)
                return
            }
            s.uygula(a)
        }
        error("onay adımına varılmadı")
    }
}
