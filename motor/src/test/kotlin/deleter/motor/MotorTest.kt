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
    fun `yorumlar hizli secimle, ekran gecikse de hepsi silinir`() {
        for (boy in listOf(10, 100, Int.MAX_VALUE)) {
            val ig = SahteInstagram(toplam = 73, tur = Tur.YORUM, secimGecikmesi = 2, silmeGecikmesi = 3, kutuAciklamasiz = true)
            val m = Motor(Tur.YORUM, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = boy, rastgele = Random(31))
            assertEquals(DurmaNedeni.LISTE_BOS, calistir(ig, m).neden, "parti $boy")
            assertEquals(73, ig.silinen, "parti $boy")
            assertEquals(73, ig.kareDokunusu, "parti $boy: her yoruma bir kez dokunulmalı")
        }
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
    /**
     * 100 beğeninin benzetimli süresi, aşama aşama. Varsayımlar: ekran okuma 100 ms, erişilebilirlik
     * tıklaması 3 ms, parmak dokunuşları arasında motorun verdiği aralık, kaydırma 280 ms (220 ms
     * sürükleme + 60 ms tutma), Instagram'ın silmeyi bitirmesi [silmeOkuma] okuma. Dinlenme hariç.
     */
    private fun yuzBegeniProfili(
        hiz: HizAyari,
        tiklamaCalismaz: Boolean,
        gecikme: Int = 0,
        silmeOkuma: Int = 0,
    ): Pair<Long, ZamanProfili> {
        val okuma = 100L
        val ig = SahteInstagram(toplam = 100, tiklamaCalismaz = tiklamaCalismaz, secimGecikmesi = gecikme, silmeGecikmesi = silmeOkuma)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hiz, gunlukKalan = 1000, partiBoyutu = 100, rastgele = Random(15))
        val p = ZamanProfili()
        var secim = 0L
        var secimBitti = false
        var adim = 0
        while (ig.silinen < 100) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) error("Durmamalıydı: ${a.ayrinti}")
            check(adim++ < 500)
            p.ekle(Asama.OKUMA, okuma)
            when (a) {
                is Adim.Coklu -> {
                    val dokun = if (a.dokunuslar.all { it.tikla } && !tiklamaCalismaz) 3L * a.dokunuslar.size
                    else a.dokunuslar.sumOf { it.sonraBekle } + 10
                    p.ekle(Asama.DOKUNUS, dokun)
                    if (a.kaydir != null) p.ekle(Asama.KAYDIRMA, 280)
                    p.ekle(m.sonAsama, a.sonraBekle)
                }
                is Adim.Kaydir -> {
                    p.ekle(Asama.KAYDIRMA, 280)
                    p.ekle(m.sonAsama, a.sonraBekle)
                }
                else -> p.ekle(m.sonAsama, maxOf(30L, a.sonraBekle))
            }
            if (!secimBitti && m.faz != Motor.Faz.SECILIYOR && m.faz != Motor.Faz.BASLA && m.faz != Motor.Faz.SECIM_BEKLE) {
                secimBitti = true
                secim = p.calismaSuresi()
            }
            ig.uygula(a)
        }
        assertEquals(100, ig.silinen)
        p.partiBitti(100, p.calismaSuresi())
        return secim to p
    }

    @Test
    fun `yuz begeni suresi olculur`() {
        val (tSecim, t) = yuzBegeniProfili(HizAyari.TEMKINLI, tiklamaCalismaz = false)
        val (pSecim, p) = yuzBegeniProfili(HizAyari.TEMKINLI, tiklamaCalismaz = true)
        val (gSecim, g) = yuzBegeniProfili(HizAyari.TEMKINLI, tiklamaCalismaz = true, gecikme = 2)
        // Instagram'ın silmeyi ~2 sn'de bitirdiği (6 okuma) kötü durum.
        val (_, s) = yuzBegeniProfili(HizAyari.TEMKINLI, tiklamaCalismaz = true, gecikme = 2, silmeOkuma = 6)
        for ((ad, sec, pr) in listOf(
            Triple("Tıklama ile", tSecim, t),
            Triple("Parmakla", pSecim, p),
            Triple("Parmakla, ekran 2 okuma geç", gSecim, g),
            Triple("Parmakla, ekran geç, Instagram silmeyi 6 okumada bitiriyor", -1L, s),
        )) {
            println("== $ad: seçim ${if (sec >= 0) ZamanProfili.sn(sec) else "?"} sn, toplam ${ZamanProfili.sn(pr.calismaSuresi())} sn")
            println(pr.rapor())
        }
        assertTrue(tSecim < 6_000, "tıklama: $tSecim ms")
        assertTrue(pSecim < 10_000, "parmak: $pSecim ms")
        assertTrue(gSecim < 13_000, "gecikmeli: $gSecim ms")
        // Hedef: onay ve Instagram'ın silmesi dahil 100 beğeni 15 sn'nin altında.
        for (pr in listOf(t, p, g, s)) assertTrue(pr.calismaSuresi() < 15_000, pr.rapor())
    }

    @Test
    fun `kacan dokunuslarda ekran beklemesi uzar, temiz partide kisalir`() {
        val ig = SahteInstagram(toplam = 300, kacanHer = 7)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = 100, rastgele = Random(21))
        var enYuksek = 1.0
        var n = 0
        while (ig.silinen < 100) {
            val a = m.adim(ig.goruntu())
            check(a !is Adim.Dur) { (a as Adim.Dur).ayrinti }
            enYuksek = maxOf(enYuksek, m.uyum.ekran)
            ig.uygula(a)
            check(n++ < 2000)
        }
        assertTrue(enYuksek > 1.0, "kaçan dokunuşta ekran beklemesi uzamalı")
        assertEquals(100, ig.silinen, "kaçan dokunuşlar yeniden denenmeli")
        val temiz = Uyum().apply { repeat(5) { temizParti() } }
        assertEquals(Uyum.EKRAN_MIN, temiz.ekran)
        assertEquals(1.0, temiz.dinlenme, "dinlenme ayardakinden hiç kısalmaz")
    }

    @Test
    fun `instagram yavas silerse dinlenme uzar ama ayardakinden hic kisalmaz`() {
        val ig = SahteInstagram(toplam = 60, silmeGecikmesi = 14)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = 10, rastgele = Random(22))
        val dinlenmeler = ArrayList<Long>()
        var n = 0
        while (true) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) break
            if (m.sonAsama == Asama.DINLENME) dinlenmeler += a.sonraBekle
            ig.uygula(a)
            check(n++ < 5000)
        }
        assertEquals(60, ig.silinen)
        assertTrue(dinlenmeler.isNotEmpty())
        assertTrue(dinlenmeler.all { it >= hizliTest.partiArasiMinMs }, "dinlenme ayarın altına inmemeli: $dinlenmeler")
        assertTrue(m.uyum.dinlenme > 1.0, "yavaş silmede dinlenme uzamalı")
        assertTrue(m.uyum.dinlenme <= Uyum.DINLENME_MAX)
    }

    @Test
    fun `islem engeli uyarlanir beklemeden bagimsiz hemen durdurur`() {
        val ig = SahteInstagram(toplam = 100, engelSonrasi = 20, kacanHer = 5, silmeGecikmesi = 3)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = 10, rastgele = Random(23))
        assertEquals(DurmaNedeni.ENGEL, calistir(ig, m).neden)
        assertEquals(20, ig.silinen)
        assertEquals(30, m.silinen, "engelin geldiği parti onayda sayılır")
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
    fun `islem engeli gorunce durur, engelin geldigi parti de sayilir`() {
        val ig = SahteInstagram(toplam = 100, engelSonrasi = 30)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, partiBoyutu = 10, rastgele = Random(7))
        assertEquals(DurmaNedeni.ENGEL, calistir(ig, m).neden)
        assertEquals(30, ig.silinen)
        assertEquals(40, m.silinen, "engelin geldiği parti onayda sayılır (fazla sayım güvenli yön)")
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
    fun `sayaclari sifirlamak gunluk siniri ve engel beklemesini atlatmaz`() {
        val engel = 1_000_000L
        val i = Ilerleme().ekle(Tur.BEGENI, 290, "2026-12-15").copy(sonEngel = engel).toplamlariSifirla()
        assertEquals(0, i.begeniToplam)
        assertEquals(10, i.gunlukKalan(HizAyari.TEMKINLI, "2026-12-15"))
        assertTrue(i.engelBekleniyor(engel + 60_000))
    }

    @Test
    fun `tani raporu uyari ifadesi gecen yorumu acik etmez`() {
        val m = Tani.maskele("Ayşe'ye söyle daha sonra tekrar dene, bugün evde değilim")!!
        assertFalse(m.contains("Ayşe"), m)
        assertTrue(m.contains("daha sonra tekrar dene"), m)
        assertEquals("Daha Sonra Tekrar Dene", Tani.maskele("Daha Sonra Tekrar Dene"))
    }

    @Test
    fun `listede son kalan karenin dokunusu kacarsa durmaz, yeniden dener`() {
        // 7 öğe, her 4. dokunuş kaçıyor: son partide tek kalan karenin ilk dokunuşu kaçıyor.
        val ig = SahteInstagram(toplam = 7, kacanHer = 4)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000), gunlukKalan = 283,
            partiBoyutu = 100, tiklamaIlk = false, rastgele = Random(1))
        var son: Adim.Dur? = null
        for (i in 0 until 20_000) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) { son = a; break }
            ig.uygula(a)
        }
        assertEquals(DurmaNedeni.LISTE_BOS, son?.neden, son?.ayrinti)
        assertEquals(7, ig.silinen)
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
