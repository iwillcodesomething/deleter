package deleter.motor

import kotlin.math.max

/** Ekrandaki bir dikdörtgen (piksel, ekran koordinatı). */
data class Dikdortgen(val sol: Int, val ust: Int, val sag: Int, val alt: Int) {
    val gen: Int get() = sag - sol
    val yuk: Int get() = alt - ust
    val alan: Long get() = max(0, gen).toLong() * max(0, yuk).toLong()
    val ortaX: Int get() = (sol + sag) / 2
    val ortaY: Int get() = (ust + alt) / 2

    fun icerir(x: Int, y: Int): Boolean = x in sol..sag && y in ust..alt

    fun anahtar(): String = "$sol,$ust,$sag,$alt"
}

/**
 * Android'in AccessibilityNodeInfo ağacının sade bir kopyası.
 * Motor yalnızca bunu görür; böylece telefon olmadan test edilebilir.
 *
 * [no], Android tarafındaki gerçek düğüm listesindeki sıradır (-1: yapay kök).
 */
class UiDugum(
    val no: Int,
    val sinif: String? = null,
    val metin: String? = null,
    val aciklama: String? = null,
    val kimlik: String? = null,
    val tiklanabilir: Boolean = false,
    val kaydirilabilir: Boolean = false,
    val secili: Boolean = false,
    val isaretlenebilir: Boolean = false,
    val isaretli: Boolean = false,
    val etkin: Boolean = true,
    val gorunur: Boolean = true,
    val sinir: Dikdortgen = Dikdortgen(0, 0, 0, 0),
    val cocuklar: List<UiDugum> = emptyList(),
) {
    fun hepsi(): Sequence<UiDugum> = sequence {
        yield(this@UiDugum)
        for (c in cocuklar) yieldAll(c.hepsi())
    }

    /** Ekranda görünen yazı: önce metin, yoksa erişilebilirlik açıklaması. */
    val etiket: String? get() = metin?.takeIf { it.isNotBlank() } ?: aciklama?.takeIf { it.isNotBlank() }
}
