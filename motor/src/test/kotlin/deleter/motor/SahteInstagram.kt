package deleter.motor

/**
 * Testler için sahte bir Instagram "Hareketlerin > Beğeniler / Yorumlar" ekranı.
 * Gerçek arayüz telefonda doğrulanmadı; bu model docs/INSTAGRAM-ARAYUZ.md'deki varsayımları izler.
 * Motorun adımlarını uygular: Seç'e basılınca seçim modu açılır, karelere dokununca seçilir,
 * eylem düğmesi onay penceresi açar, onay seçilenleri siler.
 */
class SahteInstagram(
    var toplam: Int,
    val tur: Tur = Tur.BEGENI,
    val ingilizce: Boolean = false,
    /** Izgara satırları tek düğüm mü (içinde 3 kare)? */
    val satirlar: Boolean = false,
    /** Onay penceresi alt çubuktaki düğmeyle aynı yerde mi çıkar? */
    val onayAyniYerde: Boolean = false,
    /** Bu kadar silmeden sonra işlem engeli göster. */
    val engelSonrasi: Int = Int.MAX_VALUE,
    /** Seç'e basmak seçim modunu açmasın (bozuk arayüz). */
    val secCalismaz: Boolean = false,
    /** Erişilebilirlik tıklaması "kabul edilip" hiçbir şey yapmasın (Bloks'ta görülebiliyor). */
    val tiklamaCalismaz: Boolean = false,
    /** Instagram'ın tek seferde seçtirdiği en fazla öğe. */
    val secimSiniri: Int = Int.MAX_VALUE,
    /** Karelere dokunuş ancak bu kadar okuma sonra ekranda (☑ ve sayaçta) görünür. */
    val secimGecikmesi: Int = 0,
    /** Seçim kutularında açıklama olmasın (kareler yalnızca yerinden tanınır). */
    val kutuAciklamasiz: Boolean = false,
    /** Onaydan sonra silme ancak bu kadar okuma sonra biter (Instagram'ın sunucu yanıtı). */
    val silmeGecikmesi: Int = 0,
    /** Her bu kadar kare dokunuşundan biri kaybolsun (0: hiçbiri). */
    val kacanHer: Int = 0,
    /** Onay "başarılı" görünür ama öğeler listede kalır (Instagram silmeyi yapmadı). */
    val silmeYansimaz: Boolean = false,
) {
    /** Listedeki öğelerin kalıcı kimlikleri: silinince kayar, açıklamalar değişmez. */
    private val idler: MutableList<Int> = MutableList(toplam) { it }
    private fun kimlik(i: Int): Int = idler.getOrElse(i) { 100_000 + i }
    private var bekleyenSilme = -1
    var secimModu = false
    /** Başlığı değiştirir (kullanıcı dinlenme sırasında başka bir ekrana geçmiş gibi). */
    var baslikYerine: String? = null
    val secili = LinkedHashSet<Int>() // sıradaki öğe indeksleri
    var onayAcik = false
    var engel = false
    /** Eylem düğmesindeki sayının yazımı (ör. binlik ayraçlı "1.234"). */
    var sayiYazimi: (Int) -> String = { it.toString() }
    /** Bir kaydırmada kaç kare ilerlenir (gerçek telefonda 12'den farklı olabilir). */
    var kaydirmaAdimi = 12
    var silinen = 0
    var acilanGonderi = false
    private var ilkOge = 0 // kaydırma
    private var sayac = 0
    private val dugumler = HashMap<Int, String>() // no -> rol

    private val ekranGen = 1080
    private val kare = 360
    private val listeUst = 300
    private val listeAlt = 2100

    private fun yeniNo(rol: String): Int { val n = sayac++; dugumler[n] = rol; return n }

    fun ekran(): UiDugum {
        sayac = 0
        dugumler.clear()
        val ustCubuk = mutableListOf<UiDugum>()
        val baslik = baslikYerine ?: if (ingilizce) tur.enBaslik else tur.trBaslik
        if (!secimModu) {
            ustCubuk += UiDugum(yeniNo("baslik"), "android.widget.TextView", metin = baslik, sinir = Dikdortgen(150, 100, 600, 200))
            ustCubuk += UiDugum(yeniNo("sec"), "android.widget.Button", metin = if (ingilizce) "Select" else "Seç", tiklanabilir = true, sinir = Dikdortgen(880, 100, 1060, 200))
        } else {
            ustCubuk += UiDugum(yeniNo("baslik"), "android.widget.TextView", metin = "${secili.size}", sinir = Dikdortgen(150, 100, 600, 200))
            ustCubuk += UiDugum(yeniNo("iptal"), "android.widget.Button", metin = if (ingilizce) "Cancel" else "İptal", tiklanabilir = true, sinir = Dikdortgen(880, 100, 1060, 200))
        }
        val gorunenAdet = minOf(15, toplam - ilkOge).coerceAtLeast(0)
        val ogeDugumleri = ArrayList<UiDugum>()
        val cip = UiDugum(yeniNo("cip"), "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, listeUst, ekranGen, listeUst + 100),
            cocuklar = listOf(UiDugum(yeniNo("cip-yazi"), "android.widget.TextView", metin = if (ingilizce) "Sort & filter" else "Sırala ve filtrele", sinir = Dikdortgen(20, listeUst + 10, 400, listeUst + 90))))
        ogeDugumleri += cip
        val satirSayisi = (gorunenAdet + 2) / 3
        for (r in 0 until satirSayisi) {
            val ust = listeUst + 100 + r * kare
            val kareler = ArrayList<UiDugum>()
            for (c in 0 until 3) {
                val i = ilkOge + r * 3 + c
                if (i >= toplam || r * 3 + c >= gorunenAdet) break
                val s = Dikdortgen(c * kare, ust, (c + 1) * kare, ust + kare)
                val sec = secili.contains(i)
                val kutu = if (secimModu) listOf(UiDugum(yeniNo("kutu:$i"), "android.widget.CheckBox", aciklama = if (kutuAciklamasiz) null else "Photo by kullanici${kimlik(i)}", isaretlenebilir = true, isaretli = sec, sinir = Dikdortgen(s.sag - 80, s.ust + 10, s.sag - 10, s.ust + 80))) else emptyList()
                kareler += UiDugum(yeniNo("oge:$i"), "android.widget.ImageView", aciklama = "Photo by kullanici${kimlik(i)}", tiklanabilir = true, sinir = s, cocuklar = kutu)
            }
            if (satirlar) ogeDugumleri += UiDugum(yeniNo("satir"), "android.widget.LinearLayout", sinir = Dikdortgen(0, ust, ekranGen, ust + kare), cocuklar = kareler)
            else ogeDugumleri += kareler
        }
        val liste = UiDugum(yeniNo("liste"), "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, listeUst, ekranGen, listeAlt), cocuklar = ogeDugumleri)
        val altCubuk = mutableListOf<UiDugum>()
        val eylemAdi = if (ingilizce) tur.enEylem else tur.trEylem
        if (secimModu) {
            altCubuk += UiDugum(yeniNo("eylem"), "android.widget.Button", metin = "$eylemAdi (${sayiYazimi(secili.size)})", tiklanabilir = true, etkin = secili.isNotEmpty(), sinir = Dikdortgen(0, 2150, ekranGen, 2300))
        }
        val pencereler = mutableListOf(UiDugum(yeniNo("pencere"), "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, ekranGen, 2340), cocuklar = ustCubuk + liste + altCubuk))
        if (onayAcik) {
            val s = if (onayAyniYerde) Dikdortgen(0, 2150, ekranGen, 2300) else Dikdortgen(100, 1200, 980, 1350)
            val soru = if (ingilizce) "Unlike ${secili.size} posts?" else "${secili.size} gönderiyi beğenmekten vazgeçilsin mi?"
            pencereler += UiDugum(yeniNo("diyalog"), "android.widget.FrameLayout", sinir = if (onayAyniYerde) Dikdortgen(0, 900, ekranGen, 2340) else Dikdortgen(100, 900, 980, 1700), cocuklar = listOf(
                UiDugum(yeniNo("soru"), "android.widget.TextView", metin = soru, sinir = Dikdortgen(120, 950, 960, 1100)),
                UiDugum(yeniNo("onay"), "android.widget.Button", metin = eylemAdi, tiklanabilir = true, sinir = s),
                UiDugum(yeniNo("onay-iptal"), "android.widget.Button", metin = if (ingilizce) "Cancel" else "İptal", tiklanabilir = true, sinir = Dikdortgen(100, 1400, 980, 1550)),
            ))
        }
        if (engel) {
            pencereler += UiDugum(yeniNo("engel"), "android.widget.FrameLayout", sinir = Dikdortgen(100, 900, 980, 1700), cocuklar = listOf(
                UiDugum(yeniNo("engel-yazi"), "android.widget.TextView", metin = if (ingilizce) "Try Again Later" else "Daha Sonra Tekrar Dene", sinir = Dikdortgen(120, 950, 960, 1100)),
                UiDugum(yeniNo("tamam"), "android.widget.Button", metin = if (ingilizce) "OK" else "Tamam", tiklanabilir = true, sinir = Dikdortgen(100, 1400, 980, 1550)),
            ))
        }
        return UiDugum(-1, cocuklar = pencereler)
    }

    private var sonEkran: UiDugum? = null

    private val bekleyenSecim = ArrayList<IntArray>() // [öğe, kalan okuma]
    var okumaSayisi = 0

    fun goruntu(yasak: Dikdortgen? = null): EkranAnalizi {
        okumaSayisi++
        if (bekleyenSilme > 0) {
            bekleyenSilme--
            if (bekleyenSilme == 0) { bekleyenSilme = -1; silmeyiBitir() }
        }
        val it = bekleyenSecim.iterator()
        while (it.hasNext()) {
            val b = it.next()
            b[1]--
            if (b[1] <= 0) { it.remove(); sec(b[0]) }
        }
        val k = ekran()
        sonEkran = k
        return EkranAnalizi(k, yasak)
    }

    private fun rolAt(x: Int, y: Int): String? {
        val k = sonEkran ?: return null
        // En üstteki pencereden başlayarak noktayı içeren en derin düğüm.
        for (p in k.cocuklar.reversed()) {
            val d = p.hepsi().filter { it.sinir.icerir(x, y) }.lastOrNull() ?: continue
            if (p.sinir.icerir(x, y)) return dugumler[d.no]
        }
        return null
    }

    /** Motorun adımını uygular. */
    fun uygula(a: Adim) {
        when (a) {
            is Adim.Dokun -> dokun(a)
            is Adim.Coklu -> { a.dokunuslar.forEach { dokun(it) }; a.kaydir?.let { uygula(it) } }
            is Adim.Kaydir -> ilkOge = minOf(ilkOge + kaydirmaAdimi, maxOf(0, (toplam - 15 + 2) / 3 * 3))
            is Adim.Geri -> { if (onayAcik) onayAcik = false else if (secimModu) { secimModu = false; secili.clear() } }
            else -> Unit
        }
    }

    private fun sec(i: Int) {
        if (!secimModu) return
        if (!secili.remove(i) && secili.size < secimSiniri) secili += i
    }

    var kareDokunusu = 0 // tutan dokunuşlar (Seç vb. hariç)
    var tiklamaSayisi = 0
    var parmakSayisi = 0

    private fun dokun(a: Adim.Dokun) {
        if (a.tikla) {
            tiklamaSayisi++
            if (!tiklamaCalismaz) bas(dugumler[a.no])
        } else {
            parmakSayisi++
            bas(rolAt(a.x, a.y))
        }
    }

    private fun bas(rol: String?) {
        if (rol == null) return
        when {
            rol == "sec" -> if (!secCalismaz) secimModu = true
            rol == "iptal" || rol == "onay-iptal" -> { onayAcik = false; secimModu = false; secili.clear() }
            rol == "eylem" -> if (secili.isNotEmpty()) onayAcik = true
            rol == "onay" -> {
                if (!onayAcik) return
                onayAcik = false
                val adet = secili.size
                if (silinen + adet > engelSonrasi) { engel = true; secimModu = false; secili.clear(); return }
                if (silmeGecikmesi > 0) bekleyenSilme = silmeGecikmesi else silmeyiBitir()
            }
            rol == "tamam" -> engel = false
            rol.startsWith("oge:") || rol.startsWith("kutu:") -> {
                kareDokunusu++
                val i = rol.substringAfter(':').toInt()
                if (!secimModu) { acilanGonderi = true; return }
                if (kacanHer > 0 && kareDokunusu % kacanHer == 0) return
                if (secimGecikmesi > 0) bekleyenSecim += intArrayOf(i, secimGecikmesi) else sec(i)
            }
        }
    }

    private fun silmeyiBitir() {
        val adet = secili.size
        silinen += adet
        if (!silmeYansimaz) {
            for (i in secili.sortedDescending()) if (i < idler.size) idler.removeAt(i)
            toplam -= adet
        }
        secili.clear()
        secimModu = false
        ilkOge = 0
    }
}
