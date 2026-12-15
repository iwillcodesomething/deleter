package deleter.motor

import kotlin.math.abs

/** Temizlenecek etkinlik türü. */
enum class Tur(val ad: String) {
    BEGENI("beğeni"),
    YORUM("yorum"),
}

/**
 * Bir anlık ekran görüntüsünün (erişilebilirlik ağacı) yorumu.
 *
 * [yasakBolge]: Deleter'ın kendi yüzen düğmesinin yeri. Oraya düşen öğelere dokunulmaz,
 * çünkü dokunuş Instagram'a değil düğmeye gider.
 */
class EkranAnalizi(
    val kok: UiDugum,
    private val yasakBolge: Dikdortgen? = null,
) {
    val tum: List<UiDugum> = kok.hepsi().filter { it.gorunur && it.no >= 0 }.toList()

    private val ebeveyn: Map<Int, UiDugum> = HashMap<Int, UiDugum>().also { m ->
        for (d in kok.hepsi()) for (c in d.cocuklar) m[c.no] = d
    }

    /** Ana liste: en büyük kaydırılabilir görünüm (beğeni ızgarası ya da yorum listesi). */
    val liste: UiDugum? = tum.filter { it.kaydirilabilir && it.sinir.alan > 0 }.maxByOrNull { it.sinir.alan }

    private val listeIci: Set<Int> = liste?.hepsi()?.map { it.no }?.toSet() ?: emptySet()

    private fun listeDisi(d: UiDugum) = d.no !in listeIci

    /** Yazısı kümeyle eşleşen düğümler. [sadeceListeDisi]: kullanıcı içeriği (yorum metni vb.) dışarıda kalsın. */
    fun bul(kume: Set<String>, ekIzin: Boolean = false, sadeceListeDisi: Boolean = true): List<UiDugum> =
        tum.filter { d ->
            (!sadeceListeDisi || listeDisi(d)) &&
                (Etiketler.eslesir(d.metin, kume, ekIzin) || Etiketler.eslesir(d.aciklama, kume, ekIzin))
        }

    /** Uyarı yazıları yalnızca listenin dışında aranır; kullanıcının kendi yorumları yanlış alarm vermesin. */
    val engelVar: Boolean = tum.any { listeDisi(it) && (Etiketler.icerir(it.metin, Etiketler.ENGEL) || Etiketler.icerir(it.aciklama, Etiketler.ENGEL)) }
    val hataVar: Boolean = tum.any { listeDisi(it) && (Etiketler.icerir(it.metin, Etiketler.HATA) || Etiketler.icerir(it.aciklama, Etiketler.HATA)) }

    val secButonu: UiDugum? get() = bul(Etiketler.SEC).firstOrNull()
    val iptalButonu: UiDugum? get() = bul(Etiketler.IPTAL).firstOrNull()
    val tamamButonu: UiDugum? get() = bul(Etiketler.TAMAM).firstOrNull()

    fun eylemEtiketleri(tur: Tur): Set<String> = if (tur == Tur.BEGENI) Etiketler.BEGENI_KALDIR else Etiketler.SIL

    /** "Beğenmekten Vazgeç (3)" / "Sil (3)" düğmeleri; ekranda en alttaki en sona. */
    fun eylemButonlari(tur: Tur): List<UiDugum> =
        bul(eylemEtiketleri(tur), ekIzin = true).filter { d -> d.etiket?.trim()?.endsWith("?") != true }

    fun eylemButonu(tur: Tur): UiDugum? = eylemButonlari(tur).firstOrNull()

    /** Ekran başlığına bakarak hangi etkinlik ekranında olduğumuzu tahmin eder. */
    fun turTahmini(): Tur? {
        val begeni = bul(Etiketler.BEGENI_BASLIK).isNotEmpty()
        val yorum = bul(Etiketler.YORUM_BASLIK).isNotEmpty()
        return when {
            begeni && !yorum -> Tur.BEGENI
            yorum && !begeni -> Tur.YORUM
            else -> null
        }
    }

    private fun isaretKutusu(d: UiDugum): Boolean =
        d.isaretlenebilir || (d.sinif?.contains("CheckBox", ignoreCase = true) == true)

    /** Seçim modu açık mı? Seç düğmesi kaybolduysa ve yerine eylem/iptal/işaret kutuları çıktıysa evet. */
    fun secimModu(tur: Tur): Boolean {
        if (eylemButonu(tur) != null) return true
        if (secButonu != null) return false
        return iptalButonu != null || (liste?.hepsi()?.any { isaretKutusu(it) } == true)
    }

    /**
     * Listede seçilebilecek öğeler (beğenilen gönderi kareleri ya da yorum satırları).
     * Izgarada satırlar tek düğümse içindeki kareler ayrı öğe sayılır.
     */
    fun ogeler(): List<UiDugum> {
        val l = liste ?: return emptyList()
        var kap = l
        var derinlik = 0
        while (kap.cocuklar.size == 1 && kap.cocuklar[0].cocuklar.isNotEmpty() && derinlik < 4) {
            kap = kap.cocuklar[0]
            derinlik++
        }
        val sonuc = ArrayList<UiDugum>()
        for (c in kap.cocuklar) {
            val kareler = satirKareleri(c)
            if (kareler != null) sonuc.addAll(kareler.filter { uygunOge(it, l) }) else if (uygunOge(c, l)) sonuc.add(c)
        }
        return sonuc
    }

    private fun uygunOge(c: UiDugum, l: UiDugum): Boolean {
        if (!c.gorunur || c.sinir.yuk < 40 || c.sinir.gen < 40) return false
        if (!l.sinir.icerir(c.sinir.ortaX, c.sinir.ortaY)) return false
        if (c.hepsi().any { Etiketler.eslesir(it.etiket, Etiketler.SIRALA) || Etiketler.eslesir(it.etiket, Etiketler.SEC) }) return false
        val hedef = dokunmaHedefi(c)
        if (yasakBolge?.icerir(hedef.sinir.ortaX, hedef.sinir.ortaY) == true) return false
        return true
    }

    /** Bir satır yan yana 2-6 benzer kareden oluşuyorsa onları döndürür. */
    private fun satirKareleri(c: UiDugum): List<UiDugum>? {
        val k = c.cocuklar.filter { it.gorunur && it.sinir.alan > 0 }
        if (k.size !in 2..6) return null
        val ilk = k[0].sinir
        val ayniSira = k.all { abs(it.sinir.ust - ilk.ust) <= 12 && abs(it.sinir.yuk - ilk.yuk) <= 12 }
        val dar = k.all { it.sinir.gen < c.sinir.gen * 0.6 }
        val kareGibi = k.all { it.sinir.yuk > 0 && it.sinir.gen.toDouble() / it.sinir.yuk in 0.5..2.0 }
        return if (ayniSira && dar && kareGibi) k else null
    }

    /** Öğe seçili görünüyor mu? */
    fun seciliMi(o: UiDugum): Boolean =
        o.hepsi().any { d -> d.secili || (isaretKutusu(d) && d.isaretli) || seciliAciklama(d.aciklama) }

    private fun seciliAciklama(a: String?): Boolean {
        val n = Metin.normal(a)
        if (n.isEmpty()) return false
        if (n.contains("not selected") || n.contains("unselected") || n.contains("seçili değil") || n.contains("seçilmedi")) return false
        return n.contains("seçili") || n.contains("selected")
    }

    /** Öğede işaret kutusu varsa ona, yoksa öğenin kendisine dokunulur. */
    fun dokunmaHedefi(o: UiDugum): UiDugum = o.hepsi().firstOrNull { isaretKutusu(it) && it.sinir.alan > 0 } ?: o

    /** Düğüm tıklanamıyorsa tıklanabilen en yakın atası (yoksa kendisi). */
    fun tiklanabilirAta(d: UiDugum): UiDugum {
        var x: UiDugum? = d
        var adim = 0
        while (x != null && adim < 8) {
            if (x.tiklanabilir && x.no >= 0) return x
            x = ebeveyn[x.no]
            adim++
        }
        return d
    }
}
