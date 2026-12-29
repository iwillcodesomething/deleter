package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** "Takip edilenler" listesi: satırda ad ve "Takiptesin"; gizli hesaplarda onay penceresi. */
class SahteTakip(
    val toplam: Int,
    val gizliHer: Int = 3,
    val calismaz: Boolean = false,
    /** Gizli hesapta onay penceresi ancak bu kadar okuma sonra görünür. */
    val onayGecikmesi: Int = 0,
) {
    /** Başlığı değiştirir (başka bir ekrana geçilmiş gibi). */
    var baslikYerine: String? = null
    private var bekleyenOnay: Int? = null
    private var onaySayac = 0
    val takip = BooleanArray(toplam) { true }
    var ilk = 0
    var onayIcin: Int? = null
    var dokunus = 0
    private val roller = HashMap<Int, String>()
    private var no = 0
    private var son: UiDugum? = null

    private fun d(rol: String, sinif: String, s: Dikdortgen, metin: String? = null, tik: Boolean = false, kayar: Boolean = false, c: List<UiDugum> = emptyList()) =
        UiDugum(no++.also { roller[it] = rol }, sinif, metin = metin, tiklanabilir = tik, kaydirilabilir = kayar, sinir = s, cocuklar = c)

    fun goruntu(): EkranAnalizi {
        no = 0
        roller.clear()
        bekleyenOnay?.let { b -> if (onaySayac-- <= 0) { onayIcin = b; bekleyenOnay = null } }
        val baslik = d("baslik", "android.widget.TextView", Dikdortgen(150, 100, 700, 200), baslikYerine ?: "Takip edilenler")
        val satirlar = (ilk until minOf(toplam, ilk + 10)).mapIndexed { k, i ->
            val y = 300 + k * 180
            d("satir:$i", "android.view.ViewGroup", Dikdortgen(0, y, 1080, y + 170), tik = true, c = listOf(
                d("ad:$i", "android.widget.TextView", Dikdortgen(160, y + 30, 650, y + 140), "hesap.$i"),
                d("dugme:$i", "android.widget.Button", Dikdortgen(700, y + 40, 1040, y + 130), if (takip[i]) "Takiptesin" else "Takip et", tik = true),
            ))
        }
        val liste = d("liste", "androidx.recyclerview.widget.RecyclerView", Dikdortgen(0, 280, 1080, 2300), kayar = true, c = satirlar)
        val pencereler = mutableListOf(d("pencere", "android.widget.FrameLayout", Dikdortgen(0, 0, 1080, 2340), c = listOf(baslik, liste)))
        val o = onayIcin
        if (o != null) {
            pencereler += d("diyalog", "android.widget.FrameLayout", Dikdortgen(0, 1500, 1080, 2340), c = listOf(
                d("onay", "android.widget.Button", Dikdortgen(0, 1700, 1080, 1850), "Takibi bırak", tik = true),
                d("vazgec", "android.widget.Button", Dikdortgen(0, 1900, 1080, 2050), "İptal", tik = true),
            ))
        }
        val k = UiDugum(-1, cocuklar = pencereler)
        son = k
        return EkranAnalizi(k)
    }

    fun uygula(a: Adim) {
        when (a) {
            is Adim.Kaydir -> ilk = minOf(ilk + 8, maxOf(0, toplam - 10))
            is Adim.Dokun -> {
                dokunus++
                val k = son ?: return
                // Onay penceresi açıksa yalnızca ona dokunulabilir (üstteki pencere).
                val pencereler = if (onayIcin != null) k.cocuklar.takeLast(1) else k.cocuklar
                val hedef = pencereler.flatMap { it.hepsi().toList() }.filter { it.sinir.icerir(a.x, a.y) && it.tiklanabilir }.lastOrNull() ?: return
                val rol = roller[hedef.no] ?: return
                when {
                    rol == "onay" -> { onayIcin?.let { takip[it] = false }; onayIcin = null }
                    rol == "vazgec" -> onayIcin = null
                    rol.startsWith("dugme:") -> {
                        if (calismaz) return
                        val i = rol.substringAfter(':').toInt()
                        if (!takip[i]) return
                        if (gizliHer > 0 && i % gizliHer == 0) {
                            if (onayGecikmesi > 0) { bekleyenOnay = i; onaySayac = onayGecikmesi } else onayIcin = i
                        } else takip[i] = false
                    }
                }
            }
            else -> Unit
        }
    }

    val cikilan: Int get() = takip.count { !it }
}

class V21Test {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000, 1, 2, 1_000)

    private fun calistir(s: SahteTakip, m: Motor, enFazla: Int = 5_000): Adim.Dur {
        repeat(enFazla) {
            val a = m.adim(s.goruntu())
            if (a is Adim.Dur) return a
            s.uygula(a)
        }
        error("durmadı")
    }

    @Test
    fun `takip edilenlerden tek tek cikar, onay penceresini onaylar`() {
        val s = SahteTakip(toplam = 23)
        assertEquals(Tur.TAKIP, s.goruntu().turTahmini())
        val m = Motor(Tur.TAKIP, deneme = false, hiz = hizli, gunlukKalan = 1000, rastgele = Random(50))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(s, m).neden)
        assertEquals(23, s.cikilan)
        assertEquals(23, m.silinen)
    }

    @Test
    fun `takipten cikmada her hesaptan sonra dinlenir`() {
        val s = SahteTakip(toplam = 6)
        val m = Motor(Tur.TAKIP, deneme = false, hiz = HizAyari.TEMKINLI, gunlukKalan = 1000, rastgele = Random(51))
        val dinlenmeler = ArrayList<Long>()
        var n = 0
        // Dinlenme 1 sn'lik okuma parçalarına bölünür; art arda parçalar tek dinlenme sayılır.
        var suren = 0L
        while (true) {
            val a = m.adim(s.goruntu())
            if (a is Adim.Dur) break
            if (m.sonAsama == Asama.DINLENME) suren += a.sonraBekle else if (suren > 0) { dinlenmeler += suren; suren = 0 }
            s.uygula(a)
            check(n++ < 5000)
        }
        if (suren > 0) dinlenmeler += suren
        assertEquals(6, dinlenmeler.size, "her hesaptan sonra bir dinlenme")
        assertTrue(dinlenmeler.all { it >= HizAyari.TEMKINLI.takipArasiMinMs }, "$dinlenmeler")
    }

    @Test
    fun `takip icin gunluk sinir ayri ve dusuk`() {
        assertEquals(50, HizAyari.TEMKINLI.takipGunluk)
        val i = Ilerleme().ekle(Tur.BEGENI, 290, "2026-12-22").ekle(Tur.TAKIP, 48, "2026-12-22")
        assertEquals(2, i.gunlukKalan(HizAyari.TEMKINLI, "2026-12-22", Tur.TAKIP))
        assertEquals(10, i.gunlukKalan(HizAyari.TEMKINLI, "2026-12-22", Tur.BEGENI))
        assertEquals(50, i.gunlukKalan(HizAyari.TEMKINLI, "2026-12-23", Tur.TAKIP))
        val s = SahteTakip(toplam = 10)
        val m = Motor(Tur.TAKIP, deneme = false, hiz = hizli, gunlukKalan = 2, rastgele = Random(52))
        assertEquals(DurmaNedeni.GUNLUK_SINIR, calistir(s, m).neden)
        assertEquals(2, s.cikilan)
    }

    @Test
    fun `takip denemesi hicbir seye dokunmaz`() {
        val s = SahteTakip(toplam = 12)
        val m = Motor(Tur.TAKIP, deneme = true, hiz = hizli, gunlukKalan = 1000)
        assertEquals(DurmaNedeni.DENEME_TAMAM, calistir(s, m).neden)
        assertEquals(0, s.dokunus)
        assertEquals(0, s.cikilan)
        assertTrue(m.rapor.basarili, m.rapor.ozet(Tur.TAKIP))
    }

    @Test
    fun `dugme ise yaramazsa uc denemede durur`() {
        val s = SahteTakip(toplam = 8, calismaz = true)
        val m = Motor(Tur.TAKIP, deneme = false, hiz = hizli, gunlukKalan = 1000)
        assertEquals(DurmaNedeni.ARAYUZ_TANINMADI, calistir(s, m).neden)
        assertEquals(0, s.cikilan)
        assertEquals(3, s.dokunus)
        assertEquals(3, m.silinen, "dokunulan her satır sayılır; tutmasa da (fazla sayım güvenli yön)")
    }

    @Test
    fun `kaydedilenler secimle kaldirilir`() {
        val ig = SahteInstagram(toplam = 37, tur = Tur.KAYDEDILEN)
        assertEquals(Tur.KAYDEDILEN, ig.goruntu().turTahmini())
        val m = Motor(Tur.KAYDEDILEN, deneme = false, hiz = hizli, gunlukKalan = 1000, rastgele = Random(53))
        var n = 0
        while (true) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) { assertEquals(DurmaNedeni.LISTE_BOS, a.neden, a.ayrinti); break }
            ig.uygula(a)
            check(n++ < 5000)
        }
        assertEquals(37, ig.silinen)
    }
}
