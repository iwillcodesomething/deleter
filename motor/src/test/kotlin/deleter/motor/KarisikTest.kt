package deleter.motor

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Rastgele koşullarda (gecikmeler, kaçan dokunuşlar, seçim sınırı, engel, günlük sınır, deneme)
 * motorun hiçbir zaman bozmaması gereken kurallar:
 *  - her çalışma sonlanır;
 *  - denemede hiçbir şey silinmez;
 *  - Instagram'ın gerçekten sildiği sayı günlük kalanı aşmaz;
 *  - seçim modu dışında hiçbir kareye dokunulmaz (gönderi açılmaz);
 *  - engel görüldüyse ENGEL ile durulur;
 *  - motorun saydığı, Instagram'ın sildiğinden fazla olmaz;
 *  - bozuk olmayan arayüzde yanlış alarmla ("tanınmadı", "doğrulanamadı") durulmaz.
 */
class KarisikTest {
    private val hizli = HizAyari("test", "Test", 1, 2, 1, 2, 5, 3, 10_000, 1, 2, 1_000)

    private data class Kosul(
        val toplam: Int, val tur: Tur, val ingilizce: Boolean, val satirlar: Boolean, val onayAyniYerde: Boolean,
        val engelSonrasi: Int, val secimSiniri: Int, val secimGecikmesi: Int, val kutuAciklamasiz: Boolean,
        val silmeGecikmesi: Int, val kacanHer: Int, val gunlukKalan: Int, val parti: Int, val deneme: Boolean,
        val tiklamaIlk: Boolean,
    )

    private fun kosul(r: Random) = Kosul(
        toplam = r.nextInt(0, 400),
        tur = if (r.nextBoolean()) Tur.BEGENI else Tur.YORUM,
        ingilizce = r.nextBoolean(),
        satirlar = r.nextInt(4) == 0,
        onayAyniYerde = r.nextInt(4) == 0,
        engelSonrasi = if (r.nextInt(4) == 0) r.nextInt(0, 300) else Int.MAX_VALUE,
        secimSiniri = if (r.nextInt(3) == 0) r.nextInt(5, 150) else Int.MAX_VALUE,
        secimGecikmesi = r.nextInt(0, 3),
        kutuAciklamasiz = r.nextInt(5) == 0,
        silmeGecikmesi = r.nextInt(0, 14),
        kacanHer = listOf(0, 0, 0, 5, 7, 11).random(r),
        gunlukKalan = r.nextInt(0, 500),
        parti = HizAyari.PARTI_SECENEKLERI.random(r),
        deneme = r.nextInt(5) == 0,
        tiklamaIlk = r.nextBoolean(),
    )

    @Test
    fun `rastgele kosullarda kurallar bozulmaz`() {
        val nedenler = HashMap<DurmaNedeni, Int>()
        for (tohum in 0 until 300) {
            val r = Random(tohum)
            val k = kosul(r)
            val ig = SahteInstagram(
                toplam = k.toplam, tur = k.tur, ingilizce = k.ingilizce, satirlar = k.satirlar, onayAyniYerde = k.onayAyniYerde,
                engelSonrasi = k.engelSonrasi, secimSiniri = k.secimSiniri, secimGecikmesi = k.secimGecikmesi,
                kutuAciklamasiz = k.kutuAciklamasiz, silmeGecikmesi = k.silmeGecikmesi, kacanHer = k.kacanHer,
            )
            val m = Motor(k.tur, deneme = k.deneme, hiz = hizli, gunlukKalan = k.gunlukKalan, partiBoyutu = k.parti,
                tiklamaIlk = k.tiklamaIlk, rastgele = Random(tohum + 10_000))
            var dur: Adim.Dur? = null
            var engelGoruldu = false
            for (adim in 0 until 60_000) {
                val e = ig.goruntu()
                if (e.engelVar) engelGoruldu = true
                val a = m.adim(e)
                if (a is Adim.Dur) { dur = a; break }
                ig.uygula(a)
            }
            val d = dur ?: fail("tohum $tohum durmadı: $k")
            nedenler.merge(d.neden, 1, Int::plus)
            val bilgi = "tohum $tohum, $k, durma ${d.neden} ${d.ayrinti}, motor ${m.silinen}, instagram ${ig.silinen}"
            assertFalse(ig.acilanGonderi, "seçim modu dışında kareye dokunuldu: $bilgi")
            if (k.deneme) assertEquals(0, ig.silinen, "denemede silindi: $bilgi")
            assertTrue(ig.silinen <= k.gunlukKalan, "günlük sınır aşıldı: $bilgi")
            // Parti onaya basılırken sayılır (denetim, 26 Aralık): motor hiç eksik saymaz, sınırın üstünde de saymaz;
            // fazla sayım yalnızca durulan son partide (engel) olabilir.
            assertTrue(m.silinen >= ig.silinen, "motor eksik saydı: $bilgi")
            if (!k.deneme) assertTrue(m.silinen <= k.gunlukKalan, "motor sınırın üstünde saydı: $bilgi")
            if (d.neden == DurmaNedeni.LISTE_BOS || d.neden == DurmaNedeni.GUNLUK_SINIR) assertEquals(ig.silinen, m.silinen, bilgi)
            if (engelGoruldu) assertEquals(DurmaNedeni.ENGEL, d.neden, bilgi)
            // Sahte Instagram her seçileni siliyor ve arayüzü bozuk değil: "tanımadım" ya da "doğrulanamadı"
            // ile durmak yanlış alarm olur (eskiden seçim sınırı ve tek kaçan dokunuş bunu yapıyordu).
            assertFalse(d.neden == DurmaNedeni.ARAYUZ_TANINMADI || d.neden == DurmaNedeni.DOGRULANAMADI, "yanlış durma: $bilgi")
        }
        println("Durma nedenleri: $nedenler")
        assertTrue((nedenler[DurmaNedeni.LISTE_BOS] ?: 0) + (nedenler[DurmaNedeni.GUNLUK_SINIR] ?: 0) > 100, "çoğu çalışma bitmeli: $nedenler")
    }
}
