package deleter.motor

import kotlin.math.abs

/**
 * Temizlenecek etkinlik türü.
 * [dogrulandi]: ekran telefonda doğrulandı mı. Doğrulanmamış (deneysel) türlerde Dene her zaman
 * çalışır; Sil yalnızca kullanıcı "Deneysel türler"i açtıysa.
 * [tumunuTemizle]: liste seçimle değil, tek "Tümünü temizle" düğmesiyle silinir (Son aramalar).
 */
enum class Tur(
    val ad: String,
    val trBaslik: String,
    val enBaslik: String,
    val trEylem: String,
    val enEylem: String,
    val dogrulandi: Boolean,
    val tumunuTemizle: Boolean = false,
    /** Seçim yok: her satırdaki düğmeye tek tek basılır (takipten çıkma). Ayrı ve düşük günlük sınır. */
    val satirEylemi: Boolean = false,
    /** Geri alınamaz silme (gönderiler). Motor yalnızca açık onayla çalışır. */
    val kalici: Boolean = false,
) {
    BEGENI("beğeni", "Beğeniler", "Likes", "Beğenmekten Vazgeç", "Unlike", true),
    YORUM("yorum", "Yorumlar", "Comments", "Sil", "Delete", true),
    HIKAYE_YANITI("hikâye yanıtı", "Hikaye yanıtları", "Story replies", "Sil", "Delete", false),
    DEGERLENDIRME("değerlendirme", "Değerlendirmeler", "Reviews", "Sil", "Delete", false),
    ETIKET("etiket", "Etiketler", "Tags", "Etiketleri kaldır", "Remove tags", false),
    CIKARTMA("çıkartma yanıtı", "Çıkartma yanıtları", "Sticker responses", "Sil", "Delete", false),
    ARAMA("son arama", "Son aramalar", "Recent searches", "Tümünü temizle", "Clear all", false, tumunuTemizle = true),
    KAYDEDILEN("kaydedilen", "Kaydedilenler", "Saved", "Kaydedilenlerden kaldır", "Remove from saved", false),
    /** Gönderi, reels: önce arşive (geri alınabilir). */
    GONDERI_ARSIV("gönderi (arşiv)", "Gönderiler", "Posts", "Arşivle", "Archive", false),
    /** Gönderileri kalıcı silme: varsayılan kapalı, iki adımlı onay (bkz. Motor.kaliciOnay). */
    GONDERI_SIL("gönderi (kalıcı)", "Gönderiler", "Posts", "Sil", "Delete", false, kalici = true),
    TAKIP("takip", "Takip edilenler", "Following", "Takiptesin", "Following", false, satirEylemi = true),
    ;

    /** Ekran tanımada hangi türün ekranı: kalıcı silme, arşivle aynı ekranda yapılır. */
    val ekran: Tur get() = if (this == GONDERI_SIL) GONDERI_ARSIV else this

    /** Ekran başlığı yazıları. */
    val baslik: Set<String>
        get() = when (this) {
            BEGENI -> Etiketler.BEGENI_BASLIK
            YORUM -> Etiketler.YORUM_BASLIK
            HIKAYE_YANITI -> EkranTuru.HIKAYE_YANITLARI.etiketler
            DEGERLENDIRME -> EkranTuru.DEGERLENDIRMELER.etiketler
            ETIKET -> EkranTuru.ETIKETLER.etiketler
            CIKARTMA -> EkranTuru.CIKARTMA_YANITLARI.etiketler
            ARAMA -> EkranTuru.SON_ARAMALAR.etiketler
            KAYDEDILEN -> EkranTuru.KAYDEDILENLER.etiketler + Etiketler.KAYDEDILEN_EK_BASLIK
            TAKIP -> EkranTuru.TAKIP.etiketler
            GONDERI_ARSIV -> EkranTuru.GONDERILER.etiketler + EkranTuru.REELS.etiketler
            // Aynı ekran arşivle tanınır; ayrı başlık yok (tür tahmininde çakışmasın).
            GONDERI_SIL -> emptySet()
        }

    /** Seçilenlere uygulanan eylem düğmesinin yazıları. */
    val eylem: Set<String>
        get() = when (this) {
            BEGENI -> Etiketler.BEGENI_KALDIR
            ETIKET -> Etiketler.ETIKET_KALDIR
            ARAMA -> Etiketler.TUMUNU_TEMIZLE
            KAYDEDILEN -> Etiketler.KAYDEDILENDEN_KALDIR
            TAKIP -> Etiketler.TAKIPTESIN
            GONDERI_ARSIV -> Etiketler.ARSIVLE
            else -> Etiketler.SIL
        }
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
    /** Ekranda gerçekten görünen düğümler. Ekran dışındaki (ör. arkadaki ana akış, eksi genişlikli) düğümler atılır. */
    val tum: List<UiDugum> = kok.hepsi().filter { it.gorunur && it.no >= 0 && it.sinir.gen > 0 && it.sinir.yuk > 0 }.toList()

    private val ebeveyn: Map<Int, UiDugum> = HashMap<Int, UiDugum>().also { m ->
        for (d in kok.hepsi()) for (c in d.cocuklar) m[c.no] = d
    }

    private fun isaretKutusu(d: UiDugum): Boolean =
        d.isaretlenebilir || (d.sinif?.contains("CheckBox", ignoreCase = true) == true)

    private fun listeSinifi(d: UiDugum): Boolean {
        val s = d.sinif ?: return false
        return listOf("RecyclerView", "ListView", "GridView", "ScrollView").any { s.contains(it) }
    }

    /** Liste değil, ekranın iskeleti olduğunu gösteren yazılar (alt çubuktaki eylem düğmesi, Seç, başlık). */
    private val iskeletEtiketleri: Set<String> =
        // Satır eylemli türlerin yazıları ("Takiptesin") listenin içinde de durur; iskelet sayılmaz.
        Etiketler.SEC + Tur.values().filter { !it.satirEylemi }.flatMap { it.baslik + it.eylem }

    /** Kullanıcının kendi yorum yazıları yanlış alarm vermesin diye yalnızca düğme/tıklanabilir düğümlere bakılır. */
    private fun iskeletDugumu(d: UiDugum): Boolean =
        (d.tiklanabilir || d.sinif?.contains("Button") == true) && Etiketler.eslesir(d.etiket, iskeletEtiketleri, ekIzin = true)

    private val gorunurNo: Set<Int> = tum.map { it.no }.toSet()

    private fun gorunenler(d: UiDugum): Sequence<UiDugum> = d.hepsi().filter { it.no in gorunurNo }

    /** İşaret kutusu sayılacak kadar büyük (öğenin kendisi olan) işaretlenebilir düğümler. */
    private fun buyukKutular(d: UiDugum): List<UiDugum> =
        gorunenler(d).filter { isaretKutusu(it) && it.sinir.gen >= 40 && it.sinir.yuk >= 40 }.toList()

    /**
     * Ana liste (beğeni ızgarası ya da yorum listesi).
     * Instagram 459'da ızgara kendisi "kaydırılabilir" değil, onu saran sayfa kaydırıcısı öyle; bu yüzden
     * en büyük kaydırılabilir görünüm yanlış seçiliyordu. Şimdi: işaret kutularını en çok içeren en küçük liste;
     * kutu yoksa iskelet yazısı (Seç, Beğenmekten Vazgeç, başlık) içermeyen en büyük liste.
     */
    val liste: UiDugum? = run {
        val adaylar = tum.filter { it.kaydirilabilir || listeSinifi(it) }
        val temiz = adaylar.filter { a -> gorunenler(a).none { iskeletDugumu(it) } }
        val kutulu = temiz.map { it to buyukKutular(it).size }.filter { it.second > 0 }
        when {
            kutulu.isNotEmpty() -> {
                val enCok = kutulu.maxOf { it.second }
                kutulu.filter { it.second == enCok }.minByOrNull { it.first.sinir.alan }?.first
            }
            temiz.isNotEmpty() -> temiz.maxByOrNull { it.sinir.alan }
            else -> adaylar.filter { it.kaydirilabilir }.maxByOrNull { it.sinir.alan }
        }
    }

    private val listeIci: Set<Int> = liste?.hepsi()?.map { it.no }?.toSet() ?: emptySet()

    private val listeAtalari: Set<Int> = buildSet {
        var x = liste?.let { ebeveyn[it.no] }
        while (x != null) { add(x.no); x = ebeveyn[x.no] }
    }

    private fun listeDisi(d: UiDugum) = d.no !in listeIci

    /**
     * Listenin üstüne binen düğmeler/yazılar (alt çubuk, başlık çubuğu, filtre çipleri).
     * Bunların altına düşen bir öğeye dokunmak o düğmeye basmak olur; böyle öğeler atlanır.
     */
    private val ortuler: List<Dikdortgen> = tum.filter { d ->
        listeDisi(d) && d.no !in listeAtalari &&
            (d.tiklanabilir || d.isaretlenebilir || d.etiket != null) &&
            (liste == null || d.sinir.alan < liste.sinir.alan / 2)
    }.map { it.sinir }

    /** Yazısı kümeyle eşleşen düğümler. [sadeceListeDisi]: kullanıcı içeriği (yorum metni vb.) dışarıda kalsın. */
    fun bul(kume: Set<String>, ekIzin: Boolean = false, sadeceListeDisi: Boolean = true): List<UiDugum> =
        tum.filter { d ->
            (!sadeceListeDisi || listeDisi(d)) &&
                (Etiketler.eslesir(d.metin, kume, ekIzin) || Etiketler.eslesir(d.aciklama, kume, ekIzin))
        }

    private fun uyariYazisi(d: UiDugum, ifadeler: List<String>): Boolean =
        Etiketler.icerir(d.metin, ifadeler) || Etiketler.icerir(d.aciklama, ifadeler)

    /**
     * "Liste" aslında bir uyarı penceresinin kaydırılabilir gövdesi mi? Arkadaki ekran ağaçta yokken
     * pencerenin ScrollView'u liste seçilir. Gövdede dokunulabilir hiçbir şey yoksa (yorum satırları
     * dokunulabilir) ve ekranda Tamam/OK düğmesi varsa öyle sayılır.
     */
    private val listeUyariGovdesi: Boolean = liste != null &&
        gorunenler(liste).none { it.tiklanabilir } &&
        tum.any { d -> (d.tiklanabilir || d.sinif?.contains("Button") == true) && Etiketler.eslesir(d.etiket, Etiketler.TAMAM, ekIzin = true) }

    /**
     * Uyarı yazıları listenin dışında aranır; kullanıcının kendi yorumları yanlış alarm vermesin.
     * Liste bir uyarı penceresinin gövdesiyse içine de bakılır.
     */
    val engelVar: Boolean = tum.any { (listeDisi(it) || listeUyariGovdesi) && uyariYazisi(it, Etiketler.ENGEL) }
    val hataVar: Boolean = tum.any { (listeDisi(it) || listeUyariGovdesi) && uyariYazisi(it, Etiketler.HATA) }

    /** Listenin içindeki, yazısı kümeyle eşleşen düğümler (ör. satırlardaki "Takiptesin" düğmeleri). */
    fun listedeBul(kume: Set<String>): List<UiDugum> =
        tum.filter { d -> d.no in listeIci && (Etiketler.eslesir(d.metin, kume) || Etiketler.eslesir(d.aciklama, kume)) }

    val secButonu: UiDugum? get() = bul(Etiketler.SEC).firstOrNull()
    val iptalButonu: UiDugum? get() = bul(Etiketler.IPTAL).firstOrNull()
    val tamamButonu: UiDugum? get() = bul(Etiketler.TAMAM).firstOrNull()

    fun eylemEtiketleri(tur: Tur): Set<String> = tur.eylem

    /** "Beğenmekten Vazgeç (3)" / "Sil (3)" düğmeleri; ekranda en alttaki en sona. */
    fun eylemButonlari(tur: Tur): List<UiDugum> =
        bul(eylemEtiketleri(tur), ekIzin = true).filter { d -> d.etiket?.trim()?.endsWith("?") != true }

    fun eylemButonu(tur: Tur): UiDugum? = eylemButonlari(tur).firstOrNull()

    /** Onay penceresinin sorusundaki sayı ("312 gönderiyi beğenmekten vazgeçilsin mi?"), varsa. */
    fun onaySorusuSayisi(): Int? = tum.filter { listeDisi(it) && (it.metin?.trim()?.endsWith("?") == true) }
        .mapNotNull { Metin.sayi(it.metin) }.maxOrNull()

    /** Eylem düğmesindeki sayı ("Beğenmekten Vazgeç (3)" -> 3); iç içe düğümlerden hangisinde yazıyorsa. */
    fun eylemSayisi(tur: Tur): Int? = eylemButonlari(tur).firstNotNullOfOrNull { Metin.sayi(it.etiket) }

    /** Ekran başlığına bakarak hangi etkinlik ekranında olduğumuzu tahmin eder. */
    /** Ekranın üst kısmı (yüksekliğin %30'u): başlıklar burada; alttaki gezinme çubuğu sayılmaz. */
    private val baslikSiniri: Int by lazy {
        val y = tum.maxOfOrNull { it.sinir.alt } ?: 0
        if (y > 0) y * 3 / 10 else Int.MAX_VALUE
    }

    /** Liste dışında, ekranın üst kısmında bu yazılardan biri var mı? */
    fun baslikta(kume: Set<String>): Boolean = bul(kume).any { it.gorunur && it.sinir.ust < baslikSiniri }

    fun turTahmini(): Tur? {
        // Tek bir türün başlığı görünüyorsa o; birden çoksa (ör. Etkileşimler menüsü) tür yok. Yalnızca ekranın
        // üst kısmına bakılır: alt çubuktaki "Reels" sekmesi Beğeniler ekranını belirsiz yapmasın.
        val bulunan = Tur.values().filter { baslikta(it.baslik) }
            // Gönderiler / Reels arşiv ekranında "Seç" düğmesi (ya da seçim modu) vardır; Reels akışında yoktur.
            .filter { it.ekran != Tur.GONDERI_ARSIV || secButonu != null || eylemButonu(it) != null }
        return bulunan.singleOrNull()
    }

    /**
     * Seçim modu açık mı?
     * Instagram 459'da seçim modunda üstteki "Seç" düğmesi yerinde kalıyor; alttaki "Beğenmekten Vazgeç"
     * çubuğu ve karelerdeki işaret kutuları çıkıyor. Bu yüzden önce eylem düğmesine bakılır.
     */
    fun secimModu(tur: Tur): Boolean {
        if (eylemButonu(tur) != null) return true
        if (secButonu != null) return false
        // Yalnızca seçimi iptal eden düğme sayılır: "Kapat", "Done" gibi düğmeler (ör. bir gönderinin yorum
        // sayfası) seçim modu değildir.
        return bul(Etiketler.SECIM_IPTAL).isNotEmpty() || (liste?.let { buyukKutular(it).isNotEmpty() || gorunenler(it).any { d -> isaretKutusu(d) } } == true)
    }

    /** Eylem düğmesi basılabilir mi? İçindeki ya da üstündeki düğümlerden biri pasifse (seçim yokken) hayır. */
    fun eylemEtkin(b: UiDugum): Boolean {
        if (!tiklanabilirAta(b).etkin) return false
        return gorunenler(b).none { !it.etkin }
    }

    /**
     * Listede seçilebilecek öğeler (beğenilen gönderi kareleri ya da yorum satırları).
     * Listede işaret kutusu varsa (Instagram 459 ızgarası: her kare bir CompoundButton) öğeler onlardır.
     * Yoksa satırlar tek tek, ızgara satırı ise içindeki kareler ayrı öğe sayılır.
     */
    fun ogeler(): List<UiDugum> {
        val l = liste ?: return emptyList()
        val kutular = buyukKutular(l)
        if (kutular.isNotEmpty()) {
            // İç içe kutular varsa en dıştakini al.
            val kutuNo = kutular.map { it.no }.toSet()
            return kutular.filter { k -> atalar(k).none { it in kutuNo } }.filter { uygunOge(it, l) }
        }
        var kap = l
        var derinlik = 0
        while (kap.cocuklar.size == 1 && kap.cocuklar[0].cocuklar.isNotEmpty() && derinlik < 4) {
            kap = kap.cocuklar[0]
            derinlik++
        }
        val sonuc = ArrayList<UiDugum>()
        for (satir in kap.cocuklar) {
            var c = satir
            var d = 0
            while (c.cocuklar.size == 1 && c.cocuklar[0].sinir.alan * 10 >= c.sinir.alan * 9 && d < 4) {
                c = c.cocuklar[0]
                d++
            }
            val kareler = satirKareleri(c)
            if (kareler != null) sonuc.addAll(kareler.filter { uygunOge(it, l) }) else if (uygunOge(c, l)) sonuc.add(c)
        }
        return sonuc
    }

    private fun atalar(d: UiDugum): Sequence<Int> = sequence {
        var x = ebeveyn[d.no]
        while (x != null) { yield(x.no); x = ebeveyn[x.no] }
    }

    private fun uygunOge(c: UiDugum, l: UiDugum): Boolean {
        if (c.no !in gorunurNo || c.sinir.yuk < 40 || c.sinir.gen < 40) return false
        if (!l.sinir.icerir(c.sinir.ortaX, c.sinir.ortaY)) return false
        // Boş ara boşluklar öğe değildir: içinde dokunulabilir ya da yazılı bir şey olmalı.
        if (gorunenler(c).none { it.tiklanabilir || it.isaretlenebilir || it.etiket != null }) return false
        if (c.hepsi().any { Etiketler.eslesir(it.etiket, Etiketler.SIRALA) || Etiketler.eslesir(it.etiket, Etiketler.SEC) }) return false
        return dokunmaNoktasi(c) != null
    }

    private fun serbest(x: Int, y: Int, l: UiDugum?): Boolean =
        (l == null || l.sinir.icerir(x, y)) && yasakBolge?.icerir(x, y) != true && ortuler.none { it.icerir(x, y) }

    /**
     * Öğeye dokunulacak nokta. Önce ortası; orası Deleter panelinin ya da bir çubuğun altındaysa
     * karenin başka bir yeri denenir. Hiçbir yeri boşta değilse null (öğe atlanır).
     */
    fun dokunmaNoktasi(o: UiDugum): Pair<Int, Int>? {
        val s = dokunmaHedefi(o).sinir
        val adaylar = listOf(
            s.ortaX to s.ortaY,
            s.sol + s.gen * 3 / 4 to s.ortaY,
            s.sol + s.gen / 4 to s.ortaY,
            s.ortaX to s.ust + s.yuk / 4,
            s.ortaX to s.ust + s.yuk * 3 / 4,
            s.sol + s.gen * 3 / 4 to s.ust + s.yuk / 4,
            s.sol + s.gen * 3 / 4 to s.ust + s.yuk * 3 / 4,
        )
        return adaylar.firstOrNull { (x, y) -> serbest(x, y, liste) }
    }

    /** Seçim yapıldığını gösteren işaret: seçili öğe, sayılı/etkin eylem düğmesi ya da İptal. */
    fun secimVar(tur: Tur): Boolean {
        if (ogeler().any { seciliMi(it) }) return true
        val b = eylemButonu(tur) ?: return false
        return eylemEtkin(b) && (eylemButonlari(tur).any { (Metin.sayi(it.etiket) ?: 0) > 0 } || iptalButonu != null)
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
