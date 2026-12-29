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
 *
 * Belirsizlikte dokunulmaz: pencereler okunamazsa, Instagram penceresi bulunamazsa ya da içeriği okunamayan
 * bir pencere dokunuş noktasını veya kaydırma yolunu örterse kısa süre sonra yeniden okunur; bu
 * [BEKLEME_SINIRI] okumadan uzun sürerse durulur. Başka bir uygulamanın ya da sistemin okunabilen penceresi
 * örtüyorsa hemen durulur (Coklu'da yalnız örtülü kareler çıkarılır). Deleter'ın kendi paneli,
 * erişilebilirlik katmanları, Instagram'ın kendi pencereleri (onay penceresi) ve dokunuş noktasını örtmeyen
 * pencereler (durum ve gezinme çubuğu) çalışmayı durdurmaz. Mesajlarda paket adı yerine pencere türü yazılır.
 */
class PencereBekcisi(private val instagram: String, private val kendi: String) {
    private var ardArda = 0

    private enum class Ortu { ACIK, OKUNAMADI, YABANCI }
    private class Durum(val ortu: Ortu, val tur: PencereTuru? = null)

    fun denetle(pencereler: List<PencereBilgisi>?, adim: Adim): PencereSonucu {
        val noktalar: List<Pair<Int, Int>> = when (adim) {
            is Adim.Dokun -> listOf(adim.x to adim.y)
            is Adim.Kaydir -> kaydirmaYolu(adim.sinir)
            is Adim.Coklu -> adim.dokunuslar.map { it.x to it.y } + (adim.kaydir?.let { kaydirmaYolu(it.sinir) } ?: emptyList())
            else -> emptyList()
        }
        if (noktalar.isEmpty()) return uygula(adim)
        val ws = pencereler ?: return bekle("Pencereler okunamadı.")
        val taban = ws.filter { it.tur == PencereTuru.UYGULAMA && it.paket == instagram }.minOfOrNull { it.katman }
            ?: return bekle("Instagram penceresi bulunamadı.")
        val ustte = ws.filter { w ->
            w.katman > taban && w.tur != PencereTuru.ERISILEBILIRLIK && w.paket != instagram && w.paket != kendi
        }
        fun durum(x: Int, y: Int): Durum {
            val ortenler = ustte.filter { it.alan.icerir(x, y) }
            ortenler.firstOrNull { it.paket != null }?.let { return Durum(Ortu.YABANCI, it.tur) }
            return if (ortenler.isNotEmpty()) Durum(Ortu.OKUNAMADI) else Durum(Ortu.ACIK)
        }
        return when (adim) {
            is Adim.Coklu -> {
                val kaydirma = adim.kaydir?.let { k -> kaydirmaYolu(k.sinir).map { durum(it.first, it.second) } } ?: emptyList()
                kaydirma.firstOrNull { it.ortu == Ortu.YABANCI }?.let { return dur(it.tur) }
                val kareler = adim.dokunuslar.map { durum(it.x, it.y) }
                if (kaydirma.any { it.ortu == Ortu.OKUNAMADI } || kareler.any { it.ortu == Ortu.OKUNAMADI })
                    return bekle("İçeriği okunamayan bir pencere dokunulacak yeri örtüyor.")
                // Üstü başka uygulamanın penceresiyle örtülü karelere dokunma; motor onları kaçan dokunuş sayıp yeniden dener.
                val acik = adim.dokunuslar.filterIndexed { i, _ -> kareler[i].ortu == Ortu.ACIK }
                if (acik.isEmpty() && adim.dokunuslar.isNotEmpty()) return dur(kareler.first().tur)
                uygula(adim.copy(dokunuslar = acik))
            }
            else -> {
                val d = noktalar.map { durum(it.first, it.second) }
                d.firstOrNull { it.ortu == Ortu.YABANCI }?.let { return dur(it.tur) }
                if (d.any { it.ortu == Ortu.OKUNAMADI }) return bekle("İçeriği okunamayan bir pencere dokunulacak yeri örtüyor.")
                uygula(adim)
            }
        }
    }

    private fun uygula(a: Adim): PencereSonucu { ardArda = 0; return PencereSonucu.Uygula(a) }

    private fun bekle(neden: String): PencereSonucu {
        ardArda++
        if (ardArda > BEKLEME_SINIRI) {
            ardArda = 0
            return PencereSonucu.Dur("$neden Birkaç kez yeniden okudum, değişmedi; dokunmadan durdum.")
        }
        return PencereSonucu.Bekle(BEKLEME_MS, neden)
    }

    private fun dur(t: PencereTuru?): PencereSonucu {
        ardArda = 0
        return PencereSonucu.Dur("Instagram'ın üstünde ${(t ?: PencereTuru.DIGER).ad} vardı; dokunmadan durdum.")
    }

    companion object {
        /** Belirsizlikte en fazla bu kadar yeniden okunur (yaklaşık 2 sn). */
        const val BEKLEME_SINIRI = 8
        const val BEKLEME_MS = 250L

        /** Parmakla kaydırmanın geçtiği noktalar (uygulamadaki parmakKaydir ile aynı yol). */
        fun kaydirmaYolu(s: Dikdortgen): List<Pair<Int, Int>> {
            val x = s.sol + (s.gen * 0.7f).toInt()
            val y1 = s.ust + (s.yuk * 0.9f).toInt()
            val y2 = s.ust + (s.yuk * 0.08f).toInt()
            return (0..10).map { i -> x to (y1 + (y2 - y1) * i / 10) }
        }
    }
}

/**
 * Pencereler yüzünden bekletilmiş bir adımın, beklemeden sonra hâlâ uygulanabilir olup olmadığı.
 * Motor yeniden çağrılmaz (durumu kaymasın); Instagram ekranı taze okunur ve adımın üretildiği ekranla
 * karşılaştırılır. Ekranın bütün düğümleri (yazı, açıklama, işaret, alan; onay penceresi ve seçim sayacı
 * dahil) aynıysa adım taze düğüm numaralarıyla döner. En küçük fark varsa null: dokunulmaz. Onay
 * adımında parti zaten sayılmış olduğundan durmak ne çifte sayım ne ikinci onay doğurur.
 */
object BekleyenAdim {
    private fun imza(d: UiDugum): String = listOf(
        d.sinif, d.metin, d.aciklama, d.kimlik, d.tiklanabilir, d.kaydirilabilir, d.secili, d.isaretlenebilir,
        d.isaretli, d.etkin, d.gorunur, d.sinir,
    ).joinToString("\u0001")

    fun yenile(eski: UiDugum, yeni: UiDugum, adim: Adim): Adim? {
        val e = eski.hepsi().toList()
        val y = yeni.hepsi().toList()
        if (e.size != y.size || e.indices.any { imza(e[it]) != imza(y[it]) }) return null
        val yer = HashMap<Int, Int>()
        e.forEachIndexed { i, d -> yer.putIfAbsent(d.no, y[i].no) }
        fun no(n: Int): Int? = yer[n]
        return when (adim) {
            is Adim.Dokun -> no(adim.no)?.let { adim.copy(no = it) }
            is Adim.Kaydir -> no(adim.no)?.let { adim.copy(no = it) }
            is Adim.Coklu -> {
                val d = adim.dokunuslar.map { k -> no(k.no)?.let { k.copy(no = it) } ?: return null }
                val k = adim.kaydir?.let { kk -> no(kk.no)?.let { kk.copy(no = it) } ?: return null }
                adim.copy(dokunuslar = d, kaydir = k)
            }
            else -> adim
        }
    }
}

/**
 * Bir adım kaynağı (ör. [Gezgin]) ile dokunuş arasındaki kapı: her adım [PencereBekcisi]'nden geçer.
 * Belirsizlikte adım bekletilir ve [Adim.Bekle] döner (uygulanacak bir şey yok); sonraki çağrıda yeni adım
 * üretilmez, bekletilen adım taze okunan ekranla [BekleyenAdim.yenile]'den geçer, ekran değiştiyse durulur.
 * Dönen [Adim.Dur] çalışmayı bitirir; öteki adımlar olduğu gibi uygulanır.
 */
class AdimKapisi(instagram: String, kendi: String) {
    private val bekci = PencereBekcisi(instagram, kendi)
    private var bekleyen: Adim? = null
    private var bekleyenKok: UiDugum? = null

    fun adim(kok: UiDugum, pencereler: List<PencereBilgisi>?, uret: () -> Adim): Adim {
        val b = bekleyen
        val eski = bekleyenKok
        bekleyen = null
        bekleyenKok = null
        val adim = if (b != null && eski != null) {
            BekleyenAdim.yenile(eski, kok, b) ?: return DurmaKarari.son(
                Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI, "Beklerken Instagram ekranı değişti; dokunmadan durdum."), EkranAnalizi(kok))
        } else {
            uret()
        }
        if (adim is Adim.Dur) return adim
        return when (val k = bekci.denetle(pencereler, adim)) {
            is PencereSonucu.Uygula -> k.adim
            is PencereSonucu.Dur -> Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI, k.ayrinti)
            is PencereSonucu.Bekle -> {
                bekleyen = adim
                bekleyenKok = kok
                Adim.Bekle(k.ms, tazeOku = true)
            }
        }
    }
}
