package deleter.motor

import java.util.Calendar
import java.util.TimeZone

/**
 * V3: kullanıcının açtığı hatırlatma. Deleter kendiliğinden silmeye BAŞLAMAZ; yalnızca uygun zamanda
 * "devam edebilirsin" bildirimi gösterir, kullanıcı panelden kendisi başlatır.
 */
object Hatirlatma {
    /** Saat kaçta (yerel) "yarın devam" hatırlatması. */
    const val SABAH_SAATI = 9

    /** Durma nedenine göre hatırlatma zamanı (ms), yoksa null. */
    fun zaman(neden: DurmaNedeni, simdi: Long, sonEngel: Long, saatDilimi: TimeZone = TimeZone.getDefault()): Long? = when (neden) {
        // Engelden 24 saat sonra; engel zamanı bilinmiyorsa şimdiden 24 saat sonra.
        DurmaNedeni.ENGEL -> (if (sonEngel > 0) sonEngel else simdi) + Ilerleme.ENGEL_BEKLEME_MS
        // Günlük sınır: ertesi sabah.
        DurmaNedeni.GUNLUK_SINIR -> Calendar.getInstance(saatDilimi).apply {
            timeInMillis = simdi
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, SABAH_SAATI)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        else -> null
    }

    enum class Acilis { YOK, YENIDEN_KUR, SIMDI_GOSTER }

    /**
     * Telefon yeniden başlayınca kurulu alarmlar silinir. Saklanan hatırlatma zamanına göre ne yapılacağı:
     * zamanı gelmediyse yeniden kurulur, kapalıyken geçtiyse bildirim hemen gösterilir.
     */
    fun acilista(acik: Boolean, saklanan: Long, simdi: Long): Acilis = when {
        !acik || saklanan <= 0 -> Acilis.YOK
        saklanan > simdi -> Acilis.YENIDEN_KUR
        else -> Acilis.SIMDI_GOSTER
    }

    fun metin(neden: DurmaNedeni): String = when (neden) {
        DurmaNedeni.ENGEL -> "İşlem engelinden bu yana 24 saat geçti. İstersen Deleter'ı Instagram'da yeniden başlatabilirsin."
        else -> "Bugünkü sınır yenilendi. İstersen Deleter'ı Instagram'da yeniden başlatabilirsin."
    }
}
