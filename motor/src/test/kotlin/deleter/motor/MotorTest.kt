package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MotorTest {
    private val hizliTest = HizAyari("test", "Test", 10, 1, 2, 1, 2, 5, 3, 10_000)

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
        assertEquals(3, m.rapor.dokunulan)
        assertEquals(3, m.rapor.eylemSayisi)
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
        val m = Motor(Tur.BEGENI, deneme = false, hiz = hizliTest, gunlukKalan = 1000, rastgele = Random(7))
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
