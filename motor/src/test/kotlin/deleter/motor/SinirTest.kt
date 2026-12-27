package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Günlük sınır, 24 saatlik engel beklemesi ve partiler arası dinlenme hiçbir yoldan atlanamamalı.
 * (0.1.38 öncesinde "Sayaçları sıfırla" bugünkü sayıyı ve son engeli siliyordu; bu testler o tür
 * hataların geri gelmesini yakalar.)
 */
class SinirTest {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)
    private val gun = "2026-12-25"

    private fun calistir(ig: SahteInstagram, m: Motor, enFazla: Int = 60_000): Adim.Dur {
        repeat(enFazla) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) return a
            ig.uygula(a)
        }
        fail("durmadı")
    }

    @Test
    fun `engel beklemesi tam 24 saat, gun degismesi ve toplamlari sifirlamak kaldirmaz`() {
        val engel = 1_700_000_000_000L
        val saat = 3_600_000L
        var i = Ilerleme(gun = gun, gunSayi = 12, sonEngel = engel)
        assertTrue(i.engelBekleniyor(engel + 24 * saat - 1))
        assertFalse(i.engelBekleniyor(engel + 24 * saat))
        i = i.gunuGuncelle("2026-12-26")
        assertEquals(engel, i.sonEngel, "gün değişince engel kalmalı")
        assertTrue(i.engelBekleniyor(engel + 10 * saat))
        i = i.toplamlariSifirla()
        assertEquals(engel, i.sonEngel, "toplamları sıfırlamak engeli silmemeli")
        assertFalse(Ilerleme().engelBekleniyor(engel), "hiç engel yoksa bekleme yok")
    }

    @Test
    fun `gunluk kalan hic eksiye dusmez, sifirlama ve ekleme sirasi fark etmez`() {
        val h = HizAyari.TEMKINLI
        var i = Ilerleme()
        repeat(7) { i = i.ekle(Tur.BEGENI, 50, gun) }
        assertEquals(350, i.gunSayi)
        assertEquals(0, i.gunlukKalan(h, gun))
        i = i.toplamlariSifirla()
        assertEquals(0, i.gunlukKalan(h, gun), "toplamları sıfırladıktan sonra bugün yine dolu")
        i = i.ekle(Tur.YORUM, 1, gun)
        assertEquals(0, i.gunlukKalan(h, gun))
        assertEquals(h.gunlukSinir, i.gunlukKalan(h, "2026-12-26"), "ertesi gün sınır yenilenir")
    }

    @Test
    fun `gunluk kalan sifirsa hicbir seye dokunmadan durur`() {
        for (tur in listOf(Tur.BEGENI, Tur.YORUM)) {
            val ig = SahteInstagram(toplam = 40, tur = tur)
            val d = calistir(ig, Motor(tur, deneme = false, hiz = hizli, gunlukKalan = 0))
            assertEquals(DurmaNedeni.GUNLUK_SINIR, d.neden)
            assertEquals(0, ig.silinen)
            assertEquals(0, ig.kareDokunusu)
            assertFalse(ig.secimModu, "Seç'e bile basılmamalı")
        }
    }

    @Test
    fun `instagramin sildigi hicbir kosulda gunluk kalani asmaz`() {
        for (kalan in listOf(1, 7, 10, 49, 50, 99, 100, 101, 150, 250))
            for (parti in HizAyari.PARTI_SECENEKLERI) {
                val ig = SahteInstagram(toplam = 400)
                val m = Motor(Tur.BEGENI, deneme = false, hiz = hizli, gunlukKalan = kalan, partiBoyutu = parti, rastgele = Random(kalan + parti))
                val d = calistir(ig, m)
                assertEquals(DurmaNedeni.GUNLUK_SINIR, d.neden, "kalan $kalan, parti $parti: ${d.ayrinti}")
                assertTrue(ig.silinen <= kalan, "kalan $kalan, parti $parti: Instagram ${ig.silinen} sildi")
                assertEquals(kalan, m.silinen, "kalan $kalan, parti $parti")
            }
    }

    @Test
    fun `temkinli hizda her dinlenme ayardan kisa degil, molalar yerinde`() {
        val h = HizAyari.TEMKINLI
        val ig = SahteInstagram(toplam = 600, silmeGecikmesi = 3, kacanHer = 9)
        val m = Motor(Tur.BEGENI, deneme = false, hiz = h, gunlukKalan = h.gunlukSinir, partiBoyutu = 10, rastgele = Random(7))
        val dinlenmeler = ArrayList<Long>()
        // Dinlenme 1 sn'lik okuma parçalarına bölünür (27 Aralık); art arda parçalar tek dinlenme sayılır.
        var suren = 0L
        while (true) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) { assertEquals(DurmaNedeni.GUNLUK_SINIR, a.neden, a.ayrinti); break }
            if (m.sonAsama == Asama.DINLENME) suren += a.sonraBekle else if (suren > 0) { dinlenmeler += suren; suren = 0 }
            ig.uygula(a)
        }
        // Son partiden sonraki kısa bekleme dinlenme değil, engel için yalnızca okuyarak izlemedir (27 Aralık).
        assertTrue(suren in 1..Motor.SON_IZLEME_MS, "son partiden sonra yalnızca kısa izleme: $suren")
        assertEquals(h.gunlukSinir / 10 - 1, dinlenmeler.size, "son partiden sonra sınırda durulur, dinlenilmez")
        assertTrue(dinlenmeler.all { it >= h.partiArasiMinMs }, "dinlenme ayardan kısa: ${dinlenmeler.min()}")
        val molalar = dinlenmeler.count { it >= h.molaMs }
        assertTrue(molalar >= dinlenmeler.size / h.molaHerParti, "uzun molalar eksik: $molalar")
    }

    @Test
    fun `engel gorulunce hemen durur, sonrasinda tek oge bile silinmez`() {
        for (sinir in listOf(0, 5, 100, 137)) {
            val ig = SahteInstagram(toplam = 400, engelSonrasi = sinir)
            val m = Motor(Tur.BEGENI, deneme = false, hiz = hizli, gunlukKalan = 1_000, rastgele = Random(sinir.toLong()))
            val d = calistir(ig, m)
            assertEquals(DurmaNedeni.ENGEL, d.neden, "engel $sinir")
            assertTrue(ig.silinen <= sinir, "engel $sinir: ${ig.silinen} silindi")
            assertTrue(m.silinen >= ig.silinen, "Instagram'ın sildiği sayılmalı")
        }
    }

    /** Rastgele koşullarda (gecikme, kaçan dokunuş, seçim sınırı, engel, günlük sınır, deneme) kurallar. */
    @Test
    fun `rastgele kosullarda kurallar bozulmaz`() {
        for (tohum in 0 until 200) {
            val r = Random(tohum)
            val tur = if (r.nextBoolean()) Tur.BEGENI else Tur.YORUM
            val kalan = r.nextInt(0, 500)
            val deneme = r.nextInt(5) == 0
            val engelSonrasi = if (r.nextInt(4) == 0) r.nextInt(0, 300) else Int.MAX_VALUE
            val ig = SahteInstagram(
                toplam = r.nextInt(0, 400), tur = tur, ingilizce = r.nextBoolean(), satirlar = r.nextInt(4) == 0,
                onayAyniYerde = r.nextInt(4) == 0, engelSonrasi = engelSonrasi,
                secimSiniri = if (r.nextInt(3) == 0) r.nextInt(5, 150) else Int.MAX_VALUE,
                secimGecikmesi = r.nextInt(0, 3), kutuAciklamasiz = r.nextInt(5) == 0,
                silmeGecikmesi = r.nextInt(0, 14), kacanHer = listOf(0, 0, 0, 5, 7, 11).random(r),
            )
            val m = Motor(tur, deneme = deneme, hiz = hizli, gunlukKalan = kalan, partiBoyutu = HizAyari.PARTI_SECENEKLERI.random(r),
                tiklamaIlk = r.nextBoolean(), rastgele = Random(tohum + 10_000))
            var engelGoruldu = false
            var d: Adim.Dur? = null
            for (adim in 0 until 60_000) {
                val e = ig.goruntu()
                if (e.engelVar) engelGoruldu = true
                val a = m.adim(e)
                if (a is Adim.Dur) { d = a; break }
                ig.uygula(a)
            }
            val dur = d ?: fail("tohum $tohum durmadı")
            val bilgi = "tohum $tohum: ${dur.neden} ${dur.ayrinti}, motor ${m.silinen}, instagram ${ig.silinen}, kalan $kalan"
            assertFalse(ig.acilanGonderi, "seçim modu dışında kareye dokunuldu: $bilgi")
            if (deneme) assertEquals(0, ig.silinen, "denemede silindi: $bilgi")
            assertTrue(ig.silinen <= kalan, "günlük sınır aşıldı: $bilgi")
            // Parti onaya basıldığı anda sayılır: motor hiçbir zaman eksik saymaz; fazla sayım ancak
            // durulan son partide (engel, hata) olur ve günlük sınırı da aşmaz.
            assertTrue(m.silinen >= ig.silinen, "motor eksik saydı: $bilgi")
            if (!deneme) assertTrue(m.silinen <= kalan, "motor sınırın üstünde saydı: $bilgi")
            if (dur.neden == DurmaNedeni.LISTE_BOS || dur.neden == DurmaNedeni.GUNLUK_SINIR) assertEquals(ig.silinen, m.silinen, bilgi)
            if (engelGoruldu) assertEquals(DurmaNedeni.ENGEL, dur.neden, bilgi)
            assertFalse(dur.neden == DurmaNedeni.ARAYUZ_TANINMADI, "yanlış alarm: $bilgi")
        }
    }
}
