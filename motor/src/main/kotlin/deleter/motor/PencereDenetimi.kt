package deleter.motor

/** Erişilebilirlik penceresinin türü (Android'in AccessibilityWindowInfo türlerinin sade karşılığı). */
enum class PencereTuru(val ad: String) {
    UYGULAMA("başka bir uygulamanın penceresi"),
    SISTEM("bir sistem penceresi"),
    KLAVYE("klavye"),
    ERISILEBILIRLIK("bir erişilebilirlik katmanı"),
    BOLME("bölünmüş ekran çizgisi"),
    DIGER("başka bir pencere"),
}

/** Ekrandaki bir pencere. [paket] null: pencerenin içeriği okunamadı. */
data class PencereBilgisi(val tur: PencereTuru, val katman: Int, val paket: String?, val alan: Dikdortgen)

/** Bir adımı uygulamadan önce Instagram'ın üstündeki pencerelere bakmanın sonucu. */
sealed class PencereSonucu {
    /** Uygula (Coklu'da örtülü dokunuşlar çıkarılmış olabilir). */
    data class Uygula(val adim: Adim) : PencereSonucu()
    /** Dokunma; ekranı kısa süre sonra yeniden oku, aynı adımı yeniden dene. */
    data class Bekle(val ms: Long, val neden: String) : PencereSonucu()
    /** Dokunmadan dur. */
    data class Dur(val ayrinti: String) : PencereSonucu()
}

/**
 * Bir dokunuş ya da kaydırmanın Instagram'a gidip gitmeyeceğine karar verir. Android'den bağımsızdır.
 * (Şimdilik uygulamadaki eski davranışın kopyası.)
 */
class PencereBekcisi(private val instagram: String, private val kendi: String) {
    fun denetle(pencereler: List<PencereBilgisi>?, adim: Adim): PencereSonucu {
        val ws = pencereler ?: return PencereSonucu.Uygula(adim)
        val taban = ws.filter { it.tur == PencereTuru.UYGULAMA && it.paket == instagram }.minOfOrNull { it.katman }
            ?: return PencereSonucu.Uygula(adim)
        val ortu = ws.filter { w ->
            w.katman > taban && w.tur != PencereTuru.ERISILEBILIRLIK && w.paket != null && w.paket != instagram && w.paket != kendi
        }
        if (ortu.isEmpty()) return PencereSonucu.Uygula(adim)
        return when (adim) {
            is Adim.Dokun -> if (ortu.any { it.alan.icerir(adim.x, adim.y) })
                PencereSonucu.Dur("Instagram'ın üstünde başka bir pencere (${ortu.first().paket}) vardı; dokunmadan durdum.")
            else PencereSonucu.Uygula(adim)
            is Adim.Coklu -> {
                val acik = adim.dokunuslar.filter { d -> ortu.none { it.alan.icerir(d.x, d.y) } }
                if (acik.isEmpty() && adim.dokunuslar.isNotEmpty())
                    PencereSonucu.Dur("Instagram'ın üstünde başka bir pencere (${ortu.first().paket}) vardı; dokunmadan durdum.")
                else PencereSonucu.Uygula(adim.copy(dokunuslar = acik))
            }
            else -> PencereSonucu.Uygula(adim)
        }
    }

    companion object {
        /** Parmakla kaydırmanın geçtiği noktalar (uygulamadaki parmakKaydir ile aynı yol). */
        fun kaydirmaYolu(s: Dikdortgen): List<Pair<Int, Int>> {
            val x = s.sol + (s.gen * 0.7f).toInt()
            val y1 = s.ust + (s.yuk * 0.9f).toInt()
            val y2 = s.ust + (s.yuk * 0.08f).toInt()
            return (0..10).map { i -> x to (y1 + (y2 - y1) * i / 10) }
        }
    }
}
