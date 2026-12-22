package deleter.motor

import kotlin.random.Random

/**
 * Hız ayarı. Instagram toplu silmeye resmî bir sınır yayımlamıyor; çok hızlı silmek geçici
 * "işlem engeli"ne yol açabiliyor. Bu yüzden varsayılan "Temkinli"dir (bkz. docs/KARARLAR.md).
 */
data class HizAyari(
    val ad: String,
    val baslik: String,
    val dokunusMinMs: Long,
    val dokunusMaxMs: Long,
    val partiArasiMinMs: Long,
    val partiArasiMaxMs: Long,
    /** Kaç partide bir uzun mola verilir. */
    val molaHerParti: Int,
    val molaMs: Long,
    /** Bir günde silinecek en fazla öğe (beğeni + yorum toplamı). */
    val gunlukSinir: Int,
    /** Takipten çıkma: her hesap arasında bekleme ve ayrı, düşük günlük sınır. */
    val takipArasiMinMs: Long = 6_000,
    val takipArasiMaxMs: Long = 12_000,
    val takipGunluk: Int = 50,
) {
    fun takipArasi(r: Random): Long = r.nextLong(takipArasiMinMs, takipArasiMaxMs + 1)

    fun dokunusArasi(r: Random): Long = r.nextLong(dokunusMinMs, dokunusMaxMs + 1)
    fun partiArasi(r: Random): Long = r.nextLong(partiArasiMinMs, partiArasiMaxMs + 1)

    companion object {
        /** Parti boyu seçenekleri; [Int.MAX_VALUE] = Instagram'ın izin verdiği kadar. */
        val PARTI_SECENEKLERI = listOf(10, 50, 100, Int.MAX_VALUE)
        const val VARSAYILAN_PARTI = 100

        fun partiAdi(n: Int): String = if (n == Int.MAX_VALUE) "Instagram'ın izin verdiği kadar" else "$n"

        // Seçim dokunuşları yalnızca telefondaki ekranı değiştirir, Instagram'a istek gitmez;
        // bu yüzden her hızda aynı ve hızlıdır (parmak dokunuşları arası 12–16 ms; her dokunuş 10 ms).
        // Bekleme, gerçek silmenin olduğu partiler arasındadır.
        val TEMKINLI = HizAyari("temkinli", "Temkinli", 12, 16, 15_000, 25_000, 8, 180_000, 300, 6_000, 12_000, 50)
        val NORMAL = HizAyari("normal", "Normal", 12, 16, 8_000, 15_000, 10, 120_000, 600, 4_000, 8_000, 100)
        val HIZLI = HizAyari("hizli", "Hızlı (riskli)", 12, 16, 4_000, 8_000, 12, 90_000, 1500, 2_500, 5_000, 150)

        val HEPSI = listOf(TEMKINLI, NORMAL, HIZLI)

        fun adla(ad: String?): HizAyari = HEPSI.firstOrNull { it.ad == ad } ?: TEMKINLI
    }
}
