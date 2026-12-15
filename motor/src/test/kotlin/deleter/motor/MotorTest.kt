package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class MotorTest {
    private val hizliTest = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    /** Motoru sahte ekranda durana kadar çalıştırır; durma adımını döndürür. */
    private fun calistir(ig: SahteInstagram, m: Motor, enFazla: Int = 5_000, yasak: Dikdortgen? = null): Adim.Dur {
        repeat(enFazla) {
            val a = m.adim(ig.goruntu(yasak))
            if (a is Adim.Dur) return a
            ig.uygula(a)
        }
        error("Motor durmadı, faz=${m.faz}")
    }

    @Test
    fun `tum begenileri siler ve listeyi bos bulunca durur`() {
        val ig = SahteInstagram(toplam = 47)
        var kayit = 0
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(1)) { kayit += it }
        val d = calistir(ig, m)
        assertEquals(DurmaNedeni.LISTE_BOS, d.neden)
        assertEquals(47, ig.silinen)
        assertEquals(47, m.silinen)
        assertEquals(47, kayit)
        assertFalse(ig.acilanGonderi, "Seçim modu dışında gönderi açılmamalı")
    }

    @Test
    fun `ingilizce arayuzde ve satir duzeninde de calisir`() {
        val ig = SahteInstagram(toplam = 20, ingilizce = true, satirlar = true)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(2))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(20, ig.silinen)
    }

    @Test
    fun `yorumlar sil dugmesiyle silinir`() {
        val ig = SahteInstagram(toplam = 12, tur = Tur.YORUM)
        val m = Motor(Tur.YORUM, deneme = false, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(3))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(12, ig.silinen)
    }

    @Test
    fun `onay dugmesi alt cubukla ayni yerde cikinca da onaylar`() {
        val ig = SahteInstagram(toplam = 9, onayAyniYerde = true)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(4))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(9, ig.silinen)
    }

    @Test
    fun `deneme modu hicbir sey silmez ve rapor verir`() {
        val ig = SahteInstagram(toplam = 30)
        val m = Motor(Tur.BEGENI, deneme = true, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(5))
        val d = calistir(ig, m)
        assertEquals(DurmaNedeni.DENEME_TAMAM, d.neden)
        assertEquals(0, ig.silinen)
        assertFalse(ig.secimModu, "Deneme sonunda seçim iptal edilmeli")
        assertTrue(m.rapor.basarili, m.rapor.ozet(Tur.BEGENI))
        // Denemede bir ekran ve bir kaydırma: 20 öğe seçilip bırakılır.
        assertEquals(Motor.DENEME_HEDEF, m.rapor.dokunulan)
        assertEquals(Motor.DENEME_HEDEF, m.rapor.eylemSayisi)
    }

    @Test
    fun `ekrandaki kareler tek geciste secilir`() {
        val ig = SahteInstagram(toplam = 40)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = 100, rastgele = Random(11))
        var coklu = 0
        var tekKare = 0
        var okuma = 0
        while (ig.silinen == 0) {
            val a = m.adim(ig.goruntu())
            okuma++
            if (a is Adim.Dur) error("Durmamalıydı: ${a.ayrinti}")
            if (a is Adim.Coklu) coklu++
            if (a is Adim.Dokun && m.faz == Motor.Faz.SECILIYOR) tekKare++
            ig.uygula(a)
            check(okuma < 200)
        }
        assertEquals(40, ig.silinen)
        assertEquals(0, tekKare, "Kareler tek tek değil, geçiş geçiş seçilmeli")
        assertTrue(coklu <= 4, "40 öğe için en fazla 4 geçiş beklenir, $coklu oldu")
    }

    @Test
    fun `tiklama ise yaramazsa parmak dokunusuna gecer`() {
        val ig = SahteInstagram(toplam = 30, tiklamaCalismaz = true)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(12))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(30, ig.silinen)
        assertFalse(m.tiklamaModu)
        assertTrue(ig.parmakSayisi >= 30)
    }

    @Test
    fun `instagram secim sinirina gelince o kadarini siler ve devam eder`() {
        val ig = SahteInstagram(toplam = 250, secimSiniri = 100)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = Int.MAX_VALUE, rastgele = Random(13))
        assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
        assertEquals(250, ig.silinen)
        assertEquals(3, m.partiSayisi)
        assertTrue(m.secimSiniriGoruldu)
    }

    @Test
    fun `parti boyu ayara uyar`() {
        for ((boy, parti) in listOf(10 to 5, 50 to 1)) {
            val ig = SahteInstagram(toplam = 47)
            val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = boy, rastgele = Random(14))
            assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden)
            assertEquals(47, ig.silinen)
            assertEquals(parti, m.partiSayisi, "parti boyu $boy")
        }
    }

    /**
     * Telefondaki süreyi kabaca canlandırır. Varsayımlar: bir ekran okuması 100 ms, erişilebilirlik
     * tıklaması 3 ms, parmak dokunuşları tek harekette [Adim.Dokun.sonraBekle] arayla, kaydırma
     * hareketi 310 ms. Motorun istediği beklemeler eklenir; partiler arası dinlenme sayılmaz.
     */
    private fun yuzBegeniSuresi(hiz: HizAyari, tiklamaCalismaz: Boolean, gecikme: Int = 0): Pair<Long, Long> {
        val okuma = 100L
        val ig = SahteInstagram(toplam = 100, tiklamaCalismaz = tiklamaCalismaz, secimGecikmesi = gecikme)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hiz, gunlukKalan = 1000, partiBoyutu = 100, rastgele = Random(15))
        var secim = 0L
        var toplamSure = 0L
        var secimBitti = false
        var adim = 0
        while (ig.silinen < 100) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) error("Durmamalıydı: ${a.ayrinti}")
            check(adim++ < 500)
            val sure = okuma + when (a) {
                is Adim.Coklu -> {
                    val dokun = if (a.dokunuslar.all { it.tikla } && !tiklamaCalismaz) 3L * a.dokunuslar.size
                    else a.dokunuslar.sumOf { it.sonraBekle } + 15
                    dokun + (if (a.kaydir != null) 310 else 0) + a.sonraBekle
                }
                is Adim.Kaydir -> 310 + a.sonraBekle
                else -> maxOf(50L, a.sonraBekle)
            }
            toplamSure += sure
            if (!secimBitti && m.faz != Motor.Faz.SECILIYOR && m.faz != Motor.Faz.BASLA && m.faz != Motor.Faz.SECIM_BEKLE) {
                secimBitti = true
                secim = toplamSure
            }
            ig.uygula(a)
        }
        assertEquals(100, ig.silinen)
        return secim to toplamSure
    }

    @Test
    fun `yuz begeni suresi olculur`() {
        val (tSecim, tToplam) = yuzBegeniSuresi(HizAyari.TEMKINLI, tiklamaCalismaz = false)
        val (pSecim, pToplam) = yuzBegeniSuresi(HizAyari.TEMKINLI, tiklamaCalismaz = true)
        val (gSecim, gToplam) = yuzBegeniSuresi(HizAyari.TEMKINLI, tiklamaCalismaz = true, gecikme = 2)
        println("Tıklama ile: 100 beğeni ${tSecim / 1000.0} sn'de seçildi, ${tToplam / 1000.0} sn'de silindi")
        println("Parmakla: 100 beğeni ${pSecim / 1000.0} sn'de seçildi, ${pToplam / 1000.0} sn'de silindi")
        println("Parmakla, ekran 2 okuma geç: 100 beğeni ${gSecim / 1000.0} sn'de seçildi, ${gToplam / 1000.0} sn'de silindi")
        assertTrue(tSecim < 6_000, "tıklama: $tSecim ms")
        assertTrue(pSecim < 10_000, "parmak: $pSecim ms")
        assertTrue(gSecim < 13_000, "gecikmeli: $gSecim ms")
    }

    @Test
    fun `ekran gec guncellenince ayni kareye iki kez dokunmaz ve hepsini siler`() {
        for (aciklamasiz in listOf(false, true)) for (boy in listOf(10, 50, 100, Int.MAX_VALUE)) {
            val ig = SahteInstagram(toplam = 137, secimGecikmesi = 3, kutuAciklamasiz = aciklamasiz)
            val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = boy, rastgele = Random(16))
            val ad = "parti $boy, açıklamasız=$aciklamasiz"
            assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden, ad)
            assertEquals(137, ig.silinen, ad)
            assertEquals(137, m.silinen, ad)
            assertEquals(137, ig.kareDokunusu, "$ad: her kareye bir kez dokunulmalı")
        }
    }

    @Test
    fun `gunluk sinirda durur`() {
        val ig = SahteInstagram(toplam = 100)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 25, rastgele = Random(6))
        assertEquals(DurmaNedeni.GUNLUK_SINIR, calistir(ig, m).neden)
        assertEquals(25, ig.silinen)
    }

    @Test
    fun `islem engeli gorunce durur ve engeli saymaz`() {
        val ig = SahteInstagram(toplam = 100, engelSonrasi = 30)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = 10, rastgele = Random(7))
        assertEquals(DurmaNedeni.ENGEL, calistir(ig, m).neden)
        assertEquals(30, ig.silinen)
        assertEquals(30, m.silinen)
    }

    @Test
    fun `yanlis ekranda baslamaz`() {
        val ig = SahteInstagram(toplam = 10, tur = Tur.YORUM)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000)
        assertEquals(DurmaNedeni.YANLIS_EKRAN, calistir(ig, m).neden)
        assertEquals(0, ig.silinen)
    }

    @Test
    fun `sec calismazsa ogelere dokunmadan durur`() {
        val ig = SahteInstagram(toplam = 10, secCalismaz = true)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000)
        assertEquals(DurmaNedeni.ARAYUZ_TANINMADI, calistir(ig, m).neden)
        assertFalse(ig.acilanGonderi)
        assertEquals(0, ig.silinen)
    }

    @Test
    fun `yasak bolgedeki karelere dokunmaz`() {
        val ig = SahteInstagram(toplam = 6)
        // Sol üst kareyi kaplayan yüzen düğme.
        val yasak = Dikdortgen(0, 400, 360, 760)
        val m = Motor(Tur.BEGENI, deneme = true, hiz = hizliTest, gunlukKalan = 1000)
        val e = ig.goruntu(yasak)
        assertEquals(5, e.ogeler().size)
        calistir(ig, m, yasak = yasak)
    }

    @Test
    fun `hiz ayarlari varsayilan temkinli`() {
        assertEquals(HizAyari.TEMKINLI, HizAyari.adla(null))
        assertEquals(HizAyari.NORMAL, HizAyari.adla("normal"))
        val r = Random(9)
        repeat(100) { assertTrue(HizAyari.TEMKINLI.partiArasi(r) in 15_000..25_000) }
    }
}

class EtiketTest {
    @Test
    fun `sayili ve turkce harfli dugmeleri tanir`() {
        assertTrue(Etiketler.eslesir("Beğenmekten Vazgeç (12)", Etiketler.BEGENI_KALDIR, ekIzin = true))
        assertTrue(Etiketler.eslesir("BEĞENMEKTEN VAZGEÇ", Etiketler.BEGENI_KALDIR, ekIzin = true))
        assertTrue(Etiketler.eslesir("Unlike (3)", Etiketler.BEGENI_KALDIR, ekIzin = true))
        assertTrue(Etiketler.eslesir("SİL", Etiketler.SIL))
        assertTrue(Etiketler.eslesir("Delete 4 comments", Etiketler.SIL, ekIzin = true))
        assertTrue(Etiketler.eslesir("İptal", Etiketler.IPTAL))
        assertFalse(Etiketler.eslesir("Vazgeç", Etiketler.BEGENI_KALDIR, ekIzin = true))
        assertFalse(Etiketler.eslesir("Silvia'nın gönderisi çok güzel olmuş bence harika", Etiketler.SIL, ekIzin = true))
        assertEquals(12, Metin.sayi("Beğenmekten Vazgeç (12)"))
    }

    @Test
    fun `engel uyarisini tanir`() {
        assertTrue(Etiketler.icerir("Daha Sonra Tekrar Dene", Etiketler.ENGEL))
        assertTrue(Etiketler.icerir("We restrict certain activity to protect our community.", Etiketler.ENGEL))
        assertFalse(Etiketler.icerir("Tekrar görüşürüz", Etiketler.ENGEL))
    }

    @Test
    fun `ilerleme gun degisince sifirlanir`() {
        var i = Ilerleme().ekle(Tur.BEGENI, 10, "2026-12-15").ekle(Tur.YORUM, 5, "2026-12-15")
        assertEquals(15, i.gunSayi)
        assertEquals(285, i.gunlukKalan(HizAyari.TEMKINLI, "2026-12-15"))
        i = i.ekle(Tur.BEGENI, 1, "2026-12-16")
        assertEquals(1, i.gunSayi)
        assertEquals(11, i.begeniToplam)
        assertEquals(5, i.yorumToplam)
    }

    @Test
    fun `tani raporu kisisel yazilari maskeler`() {
        val ig = SahteInstagram(toplam = 3)
        val dokum = Tani.dokum(ig.ekran())
        assertTrue(dokum.contains("\"Seç\""))
        assertFalse(dokum.contains("kullanici"), dokum)
        assertTrue(Tani.ozet(ig.goruntu()).contains("Öğe: 3"))
    }
}

/** Ekrem'in S25+'tan gönderdiği gerçek Instagram 459 ekranı (Beğeniler, seçim modu, maskelenmiş). */
class GercekEkranTest {
    private val ham = TaniOkuyucu.kaynak("ig459-begeniler-secim.txt")

    /** Kareleri işaretleyen ve seçim olunca alt düğmeyi etkinleştiren ekran. */
    private fun ekran(isaretli: Set<Int> = emptySet()): UiDugum =
        TaniOkuyucu.oku(ham) { no, d ->
            when {
                no in isaretli && d.isaretlenebilir -> d.kopya(isaretli = true)
                !d.etkin && isaretli.isNotEmpty() -> d.kopya(etkin = true)
                else -> d
            }
        }

    @Test
    fun dokumAyniKalir() {
        val kok = TaniOkuyucu.oku(ham)
        // Maskeli yazılar ("‹23›") yeniden maskelenince uzunluk değişir; yalnızca yapıyı karşılaştır.
        val maske = Regex("‹[^›]*›")
        fun sade(m: String) = TaniOkuyucu.agacSatirlari(m).map { it.replace(maske, "‹›") }
        assertEquals(sade(ham), sade(Tani.dokum(kok)))
    }

    @Test
    fun izgaraBulunur() {
        val e = EkranAnalizi(ekran())
        val l = assertNotNull(e.liste)
        assertEquals(Dikdortgen(0, 269, 720, 1470), l.sinir)
        assertEquals(Tur.BEGENI, e.turTahmini())
        val ogeler = e.ogeler()
        assertEquals(9, ogeler.size)
        assertTrue(ogeler.all { it.sinif == "CompoundButton" })
        // Hiçbir dokunuş alt çubuktaki "Beğenmekten Vazgeç" düğmesine ya da üst çubuğa düşmez.
        assertTrue(ogeler.all { e.dokunmaHedefi(it).sinir.ortaY in 269..1377 })
    }

    @Test
    fun secimModuVeDuzmeDurumu() {
        val e = EkranAnalizi(ekran())
        assertTrue(e.secimModu(Tur.BEGENI))
        val b = assertNotNull(e.eylemButonu(Tur.BEGENI))
        assertFalse(e.eylemEtkin(b), "Seçim yokken düğme pasif")
        val ilk = e.ogeler().first()
        val e2 = EkranAnalizi(ekran(setOf(ilk.no)))
        assertTrue(e2.seciliMi(e2.ogeler().first()))
        assertTrue(e2.eylemEtkin(assertNotNull(e2.eylemButonu(Tur.BEGENI))))
    }

    @Test
    fun ekranDisiAnaAkisYokSayilir() {
        val e = EkranAnalizi(ekran())
        assertTrue(e.tum.none { it.sinir.gen <= 0 })
        assertTrue(e.tum.none { it.kimlik == "reels_tray_container" })
    }

    @Test
    fun denemeGercekEkrandaGecer() {
        val isaretli = LinkedHashSet<Int>()
        var geriBasildi = false
        val motor = Motor(Tur.BEGENI, deneme = true, hiz = HizAyari.TEMKINLI, gunlukKalan = 300, rastgele = Random(1))
        var son: Adim? = null
        for (i in 0 until 40) {
            val e = EkranAnalizi(ekran(isaretli))
            val a = motor.adim(e)
            son = a
            when (a) {
                is Adim.Dur -> break
                is Adim.Coklu -> for (d in a.dokunuslar) {
                    assertTrue(d.y < 1378, "Alt çubuğa dokunulmamalı (deneme)")
                    val hedef = e.ogeler().firstOrNull { e.dokunmaHedefi(it).no == d.no }
                    assertNotNull(hedef, "Denemede yalnızca karelere dokunulur")
                    isaretli += hedef.no
                }
                is Adim.Geri -> geriBasildi = true
                else -> Unit
            }
        }
        val dur = assertIs<Adim.Dur>(son)
        assertEquals(DurmaNedeni.DENEME_TAMAM, dur.neden)
        // Gerçek ekran kaydırılamıyor: görünen 9 karenin hepsi tek geçişte seçilir.
        assertEquals(9, isaretli.size)
        assertTrue(geriBasildi)
        assertTrue(motor.rapor.basarili, motor.rapor.ozet(Tur.BEGENI))
    }

    @Test
    fun ucSeciliGercekEkran() {
        val e = EkranAnalizi(TaniOkuyucu.oku(TaniOkuyucu.kaynak("ig459-begeniler-3-secili.txt")))
        assertTrue(e.secimModu(Tur.BEGENI))
        assertTrue(e.secimVar(Tur.BEGENI))
        assertNotNull(e.iptalButonu)
        assertEquals(3, e.eylemSayisi(Tur.BEGENI))
        assertTrue(e.eylemEtkin(assertNotNull(e.eylemButonu(Tur.BEGENI))))
        assertEquals(9, e.ogeler().size)
        assertEquals(3, e.ogeler().count { e.seciliMi(it) })
    }

    @Test
    fun panelinAltindakiKareBaskaYerindenDokunulur() {
        // Deleter paneli solda, ekranın ortasında (0.1.3'te 2 kare bu yüzden sayılmadı).
        val panel = Dikdortgen(0, 560, 140, 960)
        val e = EkranAnalizi(ekran(), panel)
        val ogeler = e.ogeler()
        assertEquals(9, ogeler.size)
        for (o in ogeler) {
            val (x, y) = assertNotNull(e.dokunmaNoktasi(o))
            assertFalse(panel.icerir(x, y))
            assertTrue(o.sinir.icerir(x, y))
        }
    }

    @Test
    fun ekranGecGuncellenseDeDenemeGecer() {
        // Dokunulan kare ancak 3 okuma sonra işaretli görünür (0.1.3'teki erken "seçim olmadı" hatası).
        val isaretli = LinkedHashSet<Int>()
        val bekleyen = HashMap<Int, Int>()
        val motor = Motor(Tur.BEGENI, deneme = true, hiz = HizAyari.TEMKINLI, gunlukKalan = 300, rastgele = Random(1))
        var son: Adim? = null
        for (i in 0 until 80) {
            for (k in bekleyen.keys.toList()) {
                val kalan = bekleyen.getValue(k) - 1
                if (kalan <= 0) { bekleyen.remove(k); isaretli += k } else bekleyen[k] = kalan
            }
            val e = EkranAnalizi(ekran(isaretli))
            val a = motor.adim(e)
            son = a
            if (a is Adim.Dur) break
            if (a is Adim.Coklu) for (d in a.dokunuslar) {
                val hedef = e.ogeler().firstOrNull { e.dokunmaHedefi(it).no == d.no }
                if (hedef != null) bekleyen[hedef.no] = 4
            }
        }
        val dur = assertIs<Adim.Dur>(son)
        assertEquals(DurmaNedeni.DENEME_TAMAM, dur.neden, dur.ayrinti)
        assertTrue(motor.rapor.basarili, motor.rapor.ozet(Tur.BEGENI))
    }

    @Test
    fun secimTutmazsaDenemeBasarisiz() {
        val motor = Motor(Tur.BEGENI, deneme = true, hiz = HizAyari.TEMKINLI, gunlukKalan = 300, rastgele = Random(1))
        var son: Adim? = null
        for (i in 0 until 40) {
            val a = motor.adim(EkranAnalizi(ekran()))
            son = a
            if (a is Adim.Dur) break
        }
        val dur = assertIs<Adim.Dur>(son)
        assertFalse(motor.rapor.basarili)
        assertTrue(dur.neden == DurmaNedeni.ARAYUZ_TANINMADI || dur.neden == DurmaNedeni.DENEME_TAMAM)
    }
}
