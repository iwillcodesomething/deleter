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

    /** Denetim rutini (26 Aralık akşam): ekran türü yalnızca ilk partide denetleniyordu. */
    @Test
    fun `partiler arasinda baska ekrana gecilirse hicbir seye dokunmadan durur`() {
        for (yeni in listOf("Gönderiler", "Hikâye yanıtları", "Beğeniler", "Reels", "Profil")) {
            val ig = SahteInstagram(toplam = 100, tur = Tur.YORUM)
            val m = Motor(Tur.YORUM, deneme = false, hiz = hizli, gunlukKalan = 1000, partiBoyutu = 20, rastgele = Random(8))
            var d: Adim.Dur? = null
            var dokunusDegisimSonrasi = 0
            for (i in 0 until 20_000) {
                if (m.partiSayisi == 1 && ig.baslikYerine == null) ig.baslikYerine = yeni
                val a = m.adim(ig.goruntu())
                if (a is Adim.Dur) { d = a; break }
                if (ig.baslikYerine != null && (a is Adim.Dokun || a is Adim.Coklu)) dokunusDegisimSonrasi++
                ig.uygula(a)
            }
            assertEquals(DurmaNedeni.YANLIS_EKRAN, d?.neden, "$yeni: ${d?.ayrinti}")
            assertEquals(20, ig.silinen, "$yeni ekranında silinmemeli")
            assertEquals(0, dokunusDegisimSonrasi, "$yeni ekranında hiçbir şeye dokunulmamalı")
        }
    }

    @Test
    fun `ekran ayni kaldikca cok partili akis bozulmaz`() {
        for (tur in listOf(Tur.BEGENI, Tur.YORUM)) for (boy in listOf(10, 20, 100)) {
            val ig = SahteInstagram(toplam = 95, tur = tur)
            val m = Motor(tur, deneme = false, hiz = hizli, gunlukKalan = 1000, partiBoyutu = boy, rastgele = Random(9))
            val d = calistir(ig, m)
            assertEquals(DurmaNedeni.LISTE_BOS, d.neden, "$tur $boy: ${d.ayrinti}")
            assertEquals(95, ig.silinen)
        }
    }

    @Test
    fun `tanida bilinen kelimeyle gelen uzun numara acik kalmaz`() {
        for (y in listOf("Tamam 0532 123 45 67", "OK 05321234567", "Sil 12345678901", "İptal 4455 6677", "Seç 12 34 56")) {
            assertTrue(Tani.maskele(y) != y, "açık kaldı: $y")
        }
        for (y in listOf("Beğenmekten Vazgeç (3)", "Unlike (12)", "Sil (100)")) assertEquals(y, Tani.maskele(y))
    }
}
