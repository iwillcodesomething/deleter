package deleter.motor

/** Bir çalışmanın süresinin harcandığı aşamalar. */
enum class Asama(val baslik: String) {
    OKUMA("Ekranı okuma"),
    SEC_MODU("Seç'e basıp seçim modunu bekleme"),
    DOKUNUS("Karelere dokunma"),
    KAYDIRMA("Listeyi kaydırma"),
    SECIM_BEKLEME("Seçimin ekrana yansımasını bekleme"),
    ONAY("Beğenmekten Vazgeç'e basma ve onay penceresi"),
    SILME("Instagram'ın silmeyi bitirmesini bekleme"),
    HATA("Instagram hatasından sonra bekleme"),
    DINLENME("Partiler arası dinlenme"),
    DIGER("Diğer"),
}

/**
 * Aşama aşama süre ölçümü. Uygulama her adımın süresini buraya yazar; sonuç panelde ve tanı
 * raporunda gösterilir. Motor gibi saf Kotlin: aynı sınıf testlerde benzetimle de doldurulur.
 */
class ZamanProfili {
    private val sure = LongArray(Asama.values().size)
    private val adet = IntArray(Asama.values().size)
    /** Her silinen parti: (öğe sayısı, dinlenme hariç süre ms). */
    val partiler = ArrayList<Pair<Int, Long>>()

    fun ekle(a: Asama, ms: Long) {
        if (ms <= 0) return
        sure[a.ordinal] += ms
        adet[a.ordinal]++
    }

    fun sure(a: Asama): Long = sure[a.ordinal]

    fun partiBitti(oge: Int, ms: Long) {
        partiler += oge to ms
    }

    /** Dinlenme hariç toplam. */
    fun calismaSuresi(): Long = Asama.values().filter { it != Asama.DINLENME }.sumOf { sure(it) }

    fun bos(): Boolean = sure.all { it == 0L }

    fun rapor(): String = buildString {
        val toplam = calismaSuresi()
        append("Süre dökümü (dinlenme hariç ").append(sn(toplam)).append(" sn):")
        for (a in Asama.values()) {
            if (a == Asama.DINLENME || sure(a) == 0L) continue
            val yuzde = if (toplam > 0) sure(a) * 100 / toplam else 0
            append("\n- ").append(a.baslik).append(": ").append(sn(sure(a))).append(" sn (%").append(yuzde).append(", ").append(adet[a.ordinal]).append(" kez)")
        }
        if (sure(Asama.DINLENME) > 0) append("\n- ").append(Asama.DINLENME.baslik).append(": ").append(sn(sure(Asama.DINLENME))).append(" sn")
        partiler.forEachIndexed { i, (n, ms) ->
            append("\nParti ").append(i + 1).append(": ").append(n).append(" öğe ").append(sn(ms)).append(" sn")
        }
    }

    companion object {
        fun sn(ms: Long): String = String.format(java.util.Locale.US, "%.1f", ms / 1000.0)
    }
}

/**
 * Uyarlanır bekleme. Ekran beklemeleri (seçimin ve onay penceresinin görünmesi) sorunsuz partilerde
 * kısalır, kaçan dokunuşlarda uzar. Partiler arası dinlenme ise yalnızca uzayabilir: Instagram yavaş
 * silerse ya da hata verirse iki katına kadar çıkar, sorunsuz partilerde hız ayarındaki süreye döner;
 * hiçbir zaman ayardakinden kısa olmaz. İşlem engelinde durma bundan bağımsızdır.
 */
class Uyum {
    var ekran: Double = 1.0
        private set
    var dinlenme: Double = 1.0
        private set

    fun temizParti() {
        ekran = maxOf(EKRAN_MIN, ekran * 0.8)
        dinlenme = maxOf(1.0, dinlenme * 0.7)
    }

    fun kacanDokunus() {
        ekran = minOf(EKRAN_MAX, ekran * 1.5)
    }

    fun instagramYavas() {
        dinlenme = minOf(DINLENME_MAX, dinlenme * 2)
        ekran = minOf(EKRAN_MAX, ekran * 1.25)
    }

    fun ekranMs(ms: Long): Long = (ms * ekran).toLong().coerceAtLeast(30)
    fun dinlenmeMs(ms: Long): Long = (ms * dinlenme).toLong()

    override fun toString(): String = String.format(java.util.Locale.US, "ekran ×%.2f, dinlenme ×%.2f", ekran, dinlenme)

    companion object {
        const val EKRAN_MIN = 0.7
        const val EKRAN_MAX = 3.0
        const val DINLENME_MAX = 4.0
    }
}
