package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Bağımsız denetimde (26 Aralık) bulunan hatalar. Her test önce hatayı gösterdi, sonra düzeltildi.
 */
class DenetimTest {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000)

    private fun calistir(ig: SahteInstagram, m: Motor, enFazla: Int = 60_000): Adim.Dur {
        repeat(enFazla) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) return a
            ig.uygula(a)
        }
        fail("durmadı")
    }

    @Test
    fun `onceden acik kalan secim gunluk siniri asmaz`() {
        // Durdur'a seçim sırasında basılmış ya da hata sonrası seçim açık kalmış: 50 öğe ekran dışında seçili.
        val ig = SahteInstagram(toplam = 200)
        ig.secimModu = true
        for (i in 100 until 150) ig.secili += i
        var kayit = 0
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizli, gunlukKalan = 10, rastgele = Random(1)) { kayit += it }
        calistir(ig, m)
        assertTrue(ig.silinen <= 10, "Instagram ${ig.silinen} sildi, sınır 10")
        assertEquals(ig.silinen, kayit, "sayılan, silinenle aynı olmalı")
    }

    @Test
    fun `onceden acik kalan secim denemede de silinmez`() {
        val ig = SahteInstagram(toplam = 60)
        ig.secimModu = true
        for (i in 0 until 5) ig.secili += i
        val m = Motor(Tur.BEGENI, deneme = true, hiz = hizli, gunlukKalan = 300, rastgele = Random(1))
        calistir(ig, m)
        assertEquals(0, ig.silinen)
    }

    @Test
    fun `onaya basildigi anda parti sayilir, silme bitmeden durdurulsa bile`() {
        val ig = SahteInstagram(toplam = 200, silmeGecikmesi = 5)
        var kayit = 0
        val m = Motor(Tur.BEGENI, false, hizli, 100, rastgele = Random(2)) { kayit += it }
        var adim = 0
        while (m.faz != Motor.Faz.SILINIYOR) {
            val a = m.adim(ig.goruntu())
            if (a is Adim.Dur) fail("erken durdu: ${a.neden}")
            ig.uygula(a)
            if (++adim > 5_000) fail("silmeye varmadı")
        }
        // Kullanıcı burada Durdur'a basar ya da ekran kapanır: motor bir daha çağrılmaz.
        repeat(6) { ig.goruntu() }
        assertTrue(ig.silinen > 0)
        assertEquals(ig.silinen, kayit, "Instagram'ın sildiği her şey bugünkü sayıya yazılmalı")
    }

    @Test
    fun `engel silme sirasinda cikarsa o parti yine sayilir`() {
        val ig = SahteInstagram(toplam = 400, engelSonrasi = 150, silmeGecikmesi = 3)
        var kayit = 0
        val m = Motor(Tur.BEGENI, false, hizli, 300, rastgele = Random(3)) { kayit += it }
        val d = calistir(ig, m)
        assertEquals(DurmaNedeni.ENGEL, d.neden)
        assertTrue(kayit >= ig.silinen, "sayılan ($kayit) silinenden ($ig.silinen) az olmamalı")
    }

    @Test
    fun `tani raporunda bilinen kelimeyle baslayan ya da biten kisisel yazi acik kalmaz`() {
        val kisisel = listOf(
            "ok see you tomorrow Ayşe", "Sil bunu Mehmet", "Ahmet'e söyle tamam", "Kapat çeneni Zeynep",
            "Done with Ali at 5pm", "Cancel the trip Elif", "Seç beni Can", "İptal oldu mu Deniz",
        )
        val acik = kisisel.filter { Tani.maskele(it) == it }
        assertTrue(acik.isEmpty(), "açık kaldı: $acik")
        // Arayüz yazıları sayılarıyla birlikte açık kalmalı.
        for (y in listOf("Seç", "İptal", "Beğenmekten Vazgeç (3)", "Unlike (12)", "Select", "Cancel")) {
            assertEquals(y, Tani.maskele(y), "arayüz yazısı maskelenmemeli: $y")
        }
    }

    @Test
    fun `tumunu temizle gunluk sinirdan uzun listeyi silmez`() {
        val s = SahteAramalar(adet = 500)
        var kayit = 0
        val m = Motor(Tur.ARAMA, deneme = false, hiz = hizli, gunlukKalan = 5, rastgele = Random(4)) { kayit += it }
        var d: Adim.Dur? = null
        for (i in 0 until 5_000) { val a = m.adim(s.goruntu()); if (a is Adim.Dur) { d = a; break }; s.uygula(a) }
        assertEquals(DurmaNedeni.GUNLUK_SINIR, d?.neden, d?.ayrinti)
        assertEquals(500, s.adet, "sınırdan uzun liste temizlenmemeli")
        assertEquals(0, kayit)
    }

    @Test
    fun `tumunu temizle sinira sigan listeyi tam sayar`() {
        for (adet in listOf(4, 12, 30, 97)) {
            val s = SahteAramalar(adet = adet)
            var kayit = 0
            val m = Motor(Tur.ARAMA, deneme = false, hiz = hizli, gunlukKalan = 100, rastgele = Random(5)) { kayit += it }
            var d: Adim.Dur? = null
            for (i in 0 until 5_000) { val a = m.adim(s.goruntu()); if (a is Adim.Dur) { d = a; break }; s.uygula(a) }
            assertEquals(DurmaNedeni.LISTE_BOS, d?.neden, "$adet: ${d?.ayrinti}")
            assertEquals(0, s.adet)
            assertEquals(adet, kayit, "$adet aramanın hepsi sayılmalı")
        }
    }

    @Test
    fun `gec gelen takibi birak onayi da onaylanir`() {
        val s = SahteTakip(toplam = 6, gizliHer = 1, onayGecikmesi = 1)
        val m = Motor(Tur.TAKIP, deneme = false, hiz = hizli, gunlukKalan = 50, rastgele = Random(6))
        var d: Adim.Dur? = null
        for (i in 0 until 20_000) { val a = m.adim(s.goruntu()); if (a is Adim.Dur) { d = a; break }; s.uygula(a) }
        assertEquals(DurmaNedeni.LISTE_BOS, d?.neden, d?.ayrinti)
        assertEquals(6, s.cikilan)
        assertEquals(null, s.onayIcin, "onay penceresi açık bırakılmamalı")
    }

    @Test
    fun `takipten cikma dokunusu dogrulamadan once sayilir`() {
        val s = SahteTakip(toplam = 6, gizliHer = 0)
        var kayit = 0
        val m = Motor(Tur.TAKIP, deneme = false, hiz = hizli, gunlukKalan = 50, rastgele = Random(7)) { kayit += it }
        // İlk satırın düğmesine dokunulana kadar çalıştır, sonra Durdur.
        for (i in 0 until 1_000) {
            val a = m.adim(s.goruntu())
            if (a is Adim.Dur) fail("erken durdu: ${a.neden}")
            s.uygula(a)
            if (s.cikilan > 0) break
        }
        assertEquals(s.cikilan, kayit, "Instagram'da çıkılan takip bugünkü sayıya yazılmalı")
    }
}
