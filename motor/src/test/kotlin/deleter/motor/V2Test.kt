package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

private fun calistir(goruntu: () -> EkranAnalizi, uygula: (Adim) -> Unit, m: Motor, enFazla: Int = 5_000): Adim.Dur {
    repeat(enFazla) {
        val a = m.adim(goruntu())
        if (a is Adim.Dur) return a
        uygula(a)
    }
    error("Motor durmadı, faz=${m.faz}")
}

/** "Son aramalar" benzeri ekran: satırlar, üstte "Tümünü temizle", onay penceresi. */
class SahteAramalar(
    var adet: Int, val ingilizce: Boolean = false, val onaySorulmaz: Boolean = false,
    /** Liste düğümü kaydırılabilir görünür mü (S25+ ızgarası gibi görünmeyebilir; parmakla yine kayar). */
    val listeKayar: Boolean = true,
    /** Bütün satırlar aynı yazıyı taşır. */
    val ayniYazi: Boolean = false,
) {
    var onayAcik = false
    var dokunus = 0
    /** Başlığı değiştirir (başka bir ekrana geçilmiş gibi). */
    var baslikYerine: String? = null
    /** Listenin ekrandaki ilk satırı (kaydırınca ilerler). */
    var bas = 0
    private val roller = HashMap<Int, String>()
    private var no = 0
    private var son: UiDugum? = null

    private fun d(rol: String, sinif: String, s: Dikdortgen, metin: String? = null, tik: Boolean = false, kayar: Boolean = false, c: List<UiDugum> = emptyList()) =
        UiDugum(no++.also { roller[it] = rol }, sinif, metin = metin, tiklanabilir = tik, kaydirilabilir = kayar, sinir = s, cocuklar = c)

    fun goruntu(): EkranAnalizi {
        no = 0
        roller.clear()
        val temizle = if (ingilizce) "Clear all" else "Tümünü temizle"
        val ust = listOf(
            d("baslik", "android.widget.TextView", Dikdortgen(150, 100, 600, 200), baslikYerine ?: if (ingilizce) "Recent searches" else "Son aramalar"),
        )
        if (bas > maxOf(0, adet - 12)) bas = maxOf(0, adet - 12)
        val satirlar = (bas until minOf(adet, bas + 12)).map { i ->
            val y = 400 + (i - bas) * 140
            d("satir", "android.view.ViewGroup", Dikdortgen(0, y, 1080, y + 130), tik = true, c = listOf(
                d("ad", "android.widget.TextView", Dikdortgen(150, y + 20, 800, y + 110), if (ayniYazi) "arama" else "arama.$i"),
            ))
        }
        val tumu = if (adet > 0) listOf(d("temizle", "android.widget.Button", Dikdortgen(700, 260, 1060, 340), temizle, tik = true)) else emptyList()
        val liste = d("liste", "androidx.recyclerview.widget.RecyclerView", Dikdortgen(0, 380, 1080, 2300), kayar = listeKayar, c = satirlar)
        val pencereler = mutableListOf(d("pencere", "android.widget.FrameLayout", Dikdortgen(0, 0, 1080, 2340), c = ust + tumu + liste))
        if (onayAcik) {
            pencereler += d("diyalog", "android.widget.FrameLayout", Dikdortgen(100, 900, 980, 1700), c = listOf(
                d("soru", "android.widget.TextView", Dikdortgen(120, 950, 960, 1100), if (ingilizce) "Clear search history?" else "Arama geçmişi temizlensin mi?"),
                d("onay", "android.widget.Button", Dikdortgen(100, 1200, 980, 1350), temizle, tik = true),
                d("iptal", "android.widget.Button", Dikdortgen(100, 1400, 980, 1550), if (ingilizce) "Cancel" else "İptal", tik = true),
            ))
        }
        val k = UiDugum(-1, cocuklar = pencereler)
        son = k
        return EkranAnalizi(k)
    }

    fun uygula(a: Adim) {
        if (a is Adim.Kaydir) { bas = minOf(bas + 8, maxOf(0, adet - 12)); return }
        val dok = (a as? Adim.Dokun) ?: return
        dokunus++
        val k = son ?: return
        val hedef = k.hepsi().filter { it.no >= 0 && it.sinir.icerir(dok.x, dok.y) }.lastOrNull { it.tiklanabilir } ?: return
        when (roller[hedef.no]) {
            "temizle" -> if (onaySorulmaz) adet = 0 else onayAcik = true
            "onay" -> { onayAcik = false; adet = 0 }
            "iptal" -> onayAcik = false
        }
    }
}

class V2Test {
    @Test
    fun `yeni secimli turler sahte ekranda silinir`() {
        for (tur in listOf(Tur.HIKAYE_YANITI, Tur.DEGERLENDIRME, Tur.ETIKET, Tur.CIKARTMA)) for (en in listOf(false, true)) {
            val ig = SahteInstagram(toplam = 41, tur = tur, ingilizce = en)
            assertEquals(tur, ig.goruntu().turTahmini(), "$tur en=$en")
            val m = Motor(tur, deneme = false, hiz = hizli, gunlukKalan = 1000, partiBoyutu = 100, rastgele = Random(40))
            val d = calistir({ ig.goruntu() }, { ig.uygula(it) }, m)
            assertEquals(DurmaNedeni.LISTE_BOS, d.neden, "$tur en=$en: ${d.ayrinti}")
            assertEquals(41, ig.silinen, "$tur en=$en")
            assertEquals(41, m.silinen)
        }
    }

    @Test
    fun `yeni turlerde deneme hicbir sey silmez`() {
        val ig = SahteInstagram(toplam = 30, tur = Tur.HIKAYE_YANITI)
        val m = Motor(Tur.HIKAYE_YANITI, deneme = true, hiz = hizli, gunlukKalan = 1000, rastgele = Random(41))
        assertEquals(DurmaNedeni.DENEME_TAMAM, calistir({ ig.goruntu() }, { ig.uygula(it) }, m).neden)
        assertEquals(0, ig.silinen)
        assertTrue(m.rapor.basarili, m.rapor.ozet(Tur.HIKAYE_YANITI))
    }

    @Test
    fun `yanlis turde baslamaz`() {
        val ig = SahteInstagram(toplam = 10, tur = Tur.DEGERLENDIRME)
        val m = Motor(Tur.HIKAYE_YANITI, deneme = false, hiz = hizli, gunlukKalan = 1000)
        assertEquals(DurmaNedeni.YANLIS_EKRAN, calistir({ ig.goruntu() }, { ig.uygula(it) }, m).neden)
        assertEquals(0, ig.silinen)
    }

    @Test
    fun `son aramalar tek dugme ve onayla temizlenir`() {
        for (en in listOf(false, true)) {
            val s = SahteAramalar(adet = 9, ingilizce = en)
            assertEquals(Tur.ARAMA, s.goruntu().turTahmini())
            val m = Motor(Tur.ARAMA, deneme = false, hiz = hizli, gunlukKalan = 1000)
            assertEquals(DurmaNedeni.LISTE_BOS, calistir({ s.goruntu() }, { s.uygula(it) }, m).neden)
            assertEquals(0, s.adet)
            assertEquals(9, m.silinen)
            assertEquals(2, s.dokunus, "yalnızca Tümünü temizle ve onay")
        }
    }

    @Test
    fun `son aramalar onay sorulmasa da biter`() {
        val s = SahteAramalar(adet = 4, onaySorulmaz = true)
        val m = Motor(Tur.ARAMA, deneme = false, hiz = hizli, gunlukKalan = 1000)
        assertEquals(DurmaNedeni.LISTE_BOS, calistir({ s.goruntu() }, { s.uygula(it) }, m).neden)
        assertEquals(4, m.silinen)
    }

    @Test
    fun `son aramalar denemesi hicbir seye dokunmaz`() {
        val s = SahteAramalar(adet = 6)
        val m = Motor(Tur.ARAMA, deneme = true, hiz = hizli, gunlukKalan = 1000)
        val d = calistir({ s.goruntu() }, { s.uygula(it) }, m)
        assertEquals(DurmaNedeni.DENEME_TAMAM, d.neden)
        assertEquals(0, s.dokunus)
        assertEquals(6, s.adet)
        assertTrue(m.rapor.basarili, m.rapor.ozet(Tur.ARAMA))
        assertTrue("Tümünü temizle" in m.rapor.ozet(Tur.ARAMA))
    }

    @Test
    fun `gunluk sinir bittiyse aramalar temizlenmez`() {
        val s = SahteAramalar(adet = 3)
        val m = Motor(Tur.ARAMA, deneme = false, hiz = hizli, gunlukKalan = 0)
        assertEquals(DurmaNedeni.GUNLUK_SINIR, calistir({ s.goruntu() }, { s.uygula(it) }, m).neden)
        assertEquals(3, s.adet)
    }

    @Test
    fun `birden cok tur basligi gorunurse tur tahmini yok`() {
        val k = UiDugum(-1, cocuklar = listOf(UiDugum(0, "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = listOf(
            UiDugum(1, "android.widget.TextView", metin = "Beğeniler", tiklanabilir = true, sinir = Dikdortgen(0, 300, 1080, 400)),
            UiDugum(2, "android.widget.TextView", metin = "Hikaye yanıtları", tiklanabilir = true, sinir = Dikdortgen(0, 420, 1080, 520)),
        ))))
        assertNull(EkranAnalizi(k).turTahmini())
    }

    @Test
    fun `yeni turler deneysel, begeni ve yorum dogrulanmis`() {
        assertTrue(Tur.BEGENI.dogrulandi)
        assertTrue(Tur.YORUM.dogrulandi)
        for (t in listOf(Tur.HIKAYE_YANITI, Tur.DEGERLENDIRME, Tur.ETIKET, Tur.CIKARTMA, Tur.ARAMA)) assertFalse(t.dogrulandi, "$t")
    }

    @Test
    fun `diger turler ayri sayilir ve gunluk sinira dahildir`() {
        val i = Ilerleme().ekle(Tur.HIKAYE_YANITI, 7, "2026-12-22").ekle(Tur.ARAMA, 3, "2026-12-22").ekle(Tur.BEGENI, 5, "2026-12-22")
        assertEquals(10, i.digerToplam)
        assertEquals(5, i.begeniToplam)
        assertEquals(15, i.gunSayi)
    }
}
