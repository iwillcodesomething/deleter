package deleter.motor

import kotlin.random.Random

/**
 * Hız ayarı. Instagram toplu silmeye resmî bir sınır yayımlamıyor; çok hızlı silmek geçici
 * "işlem engeli"ne yol açabiliyor. Bu yüzden varsayılan "Temkinli"dir (bkz. docs/KARARLAR.md).
 */
data class HizAyari(
    val ad: String,
    val baslik: String,
    /** Bir partide seçilecek en fazla öğe. */
    val partiBoyutu: Int,
    val dokunusMinMs: Long,
    val dokunusMaxMs: Long,
    val partiArasiMinMs: Long,
    val partiArasiMaxMs: Long,
    /** Kaç partide bir uzun mola verilir. */
    val molaHerParti: Int,
    val molaMs: Long,
    /** Bir günde silinecek en fazla öğe (beğeni + yorum toplamı). */
    val gunlukSinir: Int,
) {
    fun dokunusArasi(r: Random): Long = r.nextLong(dokunusMinMs, dokunusMaxMs + 1)
    fun partiArasi(r: Random): Long = r.nextLong(partiArasiMinMs, partiArasiMaxMs + 1)

    companion object {
        val TEMKINLI = HizAyari("temkinli", "Temkinli", 10, 400, 900, 15_000, 25_000, 8, 180_000, 300)
        val NORMAL = HizAyari("normal", "Normal", 15, 300, 700, 8_000, 15_000, 10, 120_000, 600)
        val HIZLI = HizAyari("hizli", "Hızlı (riskli)", 25, 200, 450, 4_000, 8_000, 12, 90_000, 1500)

        val HEPSI = listOf(TEMKINLI, NORMAL, HIZLI)

        fun adla(ad: String?): HizAyari = HEPSI.firstOrNull { it.ad == ad } ?: TEMKINLI
    }
}
