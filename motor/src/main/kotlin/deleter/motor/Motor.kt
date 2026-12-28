package deleter.motor

import kotlin.random.Random

/** Motorun telefona yaptırdığı tek bir iş. Her adımdan sonra [sonraBekle] ms beklenir. */
sealed class Adim {
    abstract val sonraBekle: Long

    /** Düğüme dokun. [tikla] true ise önce erişilebilirlik tıklaması denenir, olmazsa (x,y) noktasına dokunulur. */
    data class Dokun(val no: Int, val x: Int, val y: Int, val tikla: Boolean, override val sonraBekle: Long) : Adim()

    /**
     * Ekrandaki birden çok kareye tek seferde dokun: erişilebilirlik tıklamaları beklemeden art arda,
     * parmak dokunuşları tek bir çok-dokunuşlu harekette [Dokun.sonraBekle] ms arayla.
     * [kaydir] verilmişse dokunuşlar biter bitmez liste kaydırılır. En sonda [sonraBekle] beklenir.
     */
    data class Coklu(val dokunuslar: List<Dokun>, override val sonraBekle: Long, val kaydir: Kaydir? = null) : Adim()

    /** Listeyi bir sayfa kaydır. Erişilebilirlik kaydırması olmazsa [sinir] içinde parmakla kaydırılır. */
    data class Kaydir(val no: Int, val sinir: Dikdortgen, override val sonraBekle: Long) : Adim()

    data class Geri(override val sonraBekle: Long) : Adim()

    /** [tazeOku]: bir sonraki okumada erişilebilirlik önbelleği boşaltılsın (ekran geç güncelleniyor olabilir). */
    data class Bekle(override val sonraBekle: Long, val tazeOku: Boolean = false) : Adim()

    data class Dur(val neden: DurmaNedeni, val ayrinti: String = "") : Adim() {
        override val sonraBekle: Long get() = 0
    }
}

enum class DurmaNedeni(val mesaj: String) {
    LISTE_BOS("Listede silinecek bir şey kalmadı."),
    DENEME_TAMAM("Deneme bitti, hiçbir şey silinmedi."),
    GUNLUK_SINIR("Bugünkü sınıra ulaşıldı. Yarın devam edebilirsin."),
    ENGEL("Instagram işlem engeli gösterdi. Durdum; en az 24 saat beklemen önerilir."),
    HATA_TEKRAR("Instagram üst üste hata verdi. Durdum."),
    YANLIS_EKRAN("Önce Instagram'da Hareketlerin > Beğeniler ya da Yorumlar ekranını aç."),
    ARAYUZ_TANINMADI("Instagram ekranını tanıyamadım. \"Tanı\" ile rapor gönderirsen düzeltirim."),
    EKRANDAN_CIKILDI("Instagram ekranından çıkıldı. Durdum."),
    KULLANICI("Durduruldu."),
    DOGRULANAMADI("Silme doğrulanamadı: seçilenler listede duruyor. Durdum; Instagram'da kontrol et."),
    HEDEFTE("Hedef ekran açık. Şimdi Dene'ye basabilirsin."),
    YOL_BULUNAMADI("Ekrana kendiliğinden gidemedim. Elle açabilirsin."),
    KALICI_KAPALI("Gönderileri kalıcı silme kapalı. Önce arşivle; kalıcı silmek için Deleter'da ayrıca onay vermen gerekir."),
}

/** Deneme modunun ne bulduğu: gerçek silme öncesi her adımın telefonda çalıştığını gösterir. */
data class DenemeRaporu(
    val secButonuBulundu: Boolean = false,
    val secimModuAcildi: Boolean = false,
    val ekrandakiOge: Int = 0,
    val dokunulan: Int = 0,
    val eylemButonuBulundu: Boolean = false,
    val eylemEtkin: Boolean = false,
    val eylemSayisi: Int? = null,
) {
    fun ozet(tur: Tur): String = if (tur.tumunuTemizle || tur.satirEylemi) temizleOzeti(tur) else buildString {
        append(if (secButonuBulundu) "✓ Seç düğmesi" else "✗ Seç düğmesi yok")
        append(if (secimModuAcildi) "\n✓ Seçim modu açıldı" else "\n✗ Seçim modu açılmadı")
        append("\n• İlk ekranda $ekrandakiOge öğe vardı, $dokunulan öğe seçildi")
        if (eylemButonuBulundu) {
            if (eylemEtkin) {
                append("\n✓ Silme düğmesi bulundu")
                if (eylemSayisi != null) append(" (\"$eylemSayisi\" yazıyor)")
                append("\nGerçek modda bu partide $dokunulan ${tur.ad} silinirdi.")
            } else {
                append("\n✗ Silme düğmesi var ama pasif kaldı (seçim tutmadı)")
            }
        } else {
            append("\n✗ Silme düğmesi bulunamadı")
        }
    }

    private fun satirOzeti(tur: Tur): String = buildString {
        append("• Ekranda $ekrandakiOge \"${tur.trEylem}\" düğmesi görünüyor")
        if (eylemButonuBulundu) append("\nGerçek modda hesaplardan tek tek, aralarında bekleyerek takipten çıkılırdı.")
        else append("\n✗ \"${tur.trEylem}\" düğmesi bulunamadı")
    }

    private fun temizleOzeti(tur: Tur): String = if (tur.satirEylemi) satirOzeti(tur) else buildString {
        append("• Listede $ekrandakiOge öğe görünüyor")
        if (eylemButonuBulundu) {
            append(if (eylemEtkin) "\n✓ \"${tur.trEylem}\" düğmesi bulundu" else "\n✗ \"${tur.trEylem}\" düğmesi pasif")
            if (eylemEtkin) append("\nGerçek modda bu listenin tamamı tek dokunuşla temizlenirdi.")
        } else {
            append("\n✗ \"${tur.trEylem}\" düğmesi bulunamadı")
        }
    }

    val basarili: Boolean
        get() = if (secButonuBulundu || secimModuAcildi) secimModuAcildi && dokunulan > 0 && eylemButonuBulundu && eylemEtkin
        else eylemButonuBulundu && eylemEtkin
}

/**
 * Instagram'ın "Hareketlerin" ekranında seç > sil > onayla döngüsünü yürüten durum makinesi.
 * Telefondan bağımsızdır: her çağrıda ekranın son hâlini alır, bir sonraki adımı döndürür.
 *
 * Güvenlik kuralları:
 *  - Seçim modu doğrulanmadan hiçbir öğeye dokunulmaz (yanlışlıkla gönderi açıp beğenmemek için).
 *  - Her adımda işlem engeli aranır; görülürse hemen durulur.
 *  - Silme yalnızca onay penceresinde aynı eylem yazısı görülünce onaylanır.
 */
class Motor(
    val tur: Tur,
    val deneme: Boolean,
    private val hiz: HizAyari,
    /** Bugün daha silinebilecek öğe sayısı. */
    private val gunlukKalan: Int,
    /** Bir partide seçilecek en fazla öğe. [Int.MAX_VALUE]: Instagram'ın izin verdiği kadar. */
    val partiBoyutu: Int = 100,
    /** Önceki çalışmada erişilebilirlik tıklaması işe yaramadıysa false: doğrudan parmakla başlanır. */
    tiklamaIlk: Boolean = true,
    /**
     * Kalıcı silme (gönderiler) için kullanıcının ayrıca verdiği onay. Yoksa kalıcı türde hiçbir şeye
     * dokunulmadan durulur (deneme hariç).
     */
    private val kaliciOnay: Boolean = false,
    private val rastgele: Random = Random.Default,
    /** Bir parti silindiğinde (adet) çağrılır; kayıt için. */
    private val partiSilindi: (Int) -> Unit = {},
) {
    enum class Faz { BASLA, SECIM_BEKLE, SECILIYOR, ONAYLA, ONAY_BEKLE, SILINIYOR, DENEME_CIKIS }

    var faz: Faz = Faz.BASLA
        private set
    var silinen: Int = 0
        private set
    var partiSayisi: Int = 0
        private set
    var rapor: DenemeRaporu = DenemeRaporu()
        private set
    /** Uyarlanır bekleme (bkz. [Uyum]). */
    val uyum = Uyum()
    /** Son döndürülen adımın beklemesi hangi aşamaya sayılır (süre dökümü için). */
    var sonAsama: Asama = Asama.DIGER
        private set
    private var dinlenmeAdimi = false
    private var hataAdimi = false
    /** Bu partide kaçan dokunuş ya da başka sorun oldu mu. */
    private var partiSorunu = false

    private var partiHedef = 0
    /** Bu partide seçili olan öğe sayısı (düğmedeki "(n)" ya da ☑ sayımı). */
    var secilen: Int = 0
        private set
    /** Instagram daha fazla seçtirmedi mi (seçim sınırı)? */
    var secimSiniriGoruldu: Boolean = false
        private set
    /** İlk geçişte dokunulan karelerin yerleri; seçimin tuttuğu doğrulanınca null olur. */
    private var gecis: List<Dikdortgen>? = null
    private var gecisOncesiSayi: Int? = null
    /** Parmakla ilk geçişte art arda hiç seçim olmayan deneme sayısı. */
    private var bosGecis = 0
    /** Seçimin bu partide tuttuğu görüldü mü? Görüldükten sonra her ekranda beklemeden devam edilir. */
    private var dogrulandi = false
    /** Bu partide dokunulan (tutması beklenen) öğe sayısı. Sayaç geriden gelebilir. */
    private var istenen = 0
    /** Son uzlaşmada sayacın gösterdiği sayı; değişmediyse Instagram daha fazla seçtirmiyor demektir. */
    private var sonUzlasma = -1
    /**
     * Bu partide dokunulan kareler. Ekran geç güncellenirse dokunulmuş kare bir süre ☐ görünebilir;
     * ona yeniden dokunmak seçimi geri alır. Anahtar, ekranda tekse karenin açıklaması (kaydırınca da
     * tanınır), değilse yeri (kaydırınca silinir).
     */
    private val dokunulanlar = HashSet<String>()
    /** Önce erişilebilirlik tıklaması denenir; seçim olmazsa parmak dokunuşuna geçilir. */
    var tiklamaModu: Boolean = tiklamaIlk
        private set
    private var bosKaydirma = 0
    private var bekleme = 0
    private var secDenemesi = 0
    private var bosSayac = 0
    private var kaydirma = 0
    private var hataSayac = 0
    private var sonSayi = 0
    private var eylemSinir: Dikdortgen? = null
    private var eylemHedefSinir: Dikdortgen? = null
    private var eylemOnceSayi = 0
    private var ilkKontrol = false
    /** Başlarken açık bulunan eski seçimi temizleme denemesi. */
    private var temizlemeDenemesi = 0
    /** Parti başında ekran türü bilinmeden yapılan yeniden okuma. */
    private var bilinmeyenOkuma = 0
    /** Seçilen sayının parti hedefini aştığı deneme sayısı. */
    private var asimDenemesi = 0
    /** Bu partide düğme sayacında görülen en büyük sayı; sayaç küçülürse okuma yanlıştır. */
    private var enBuyukSayac = 0
    /** Süren uzun beklemenin (dinlenme ya da hata sonrası) kalanı. Parça parça beklenir, ekran her parçada okunur. */
    private var beklemeKalan = 0L
    private var beklemeHata = false
    /** Paneldeki bekleme yazısı için: bu adımdan sonra daha ne kadar beklenecek. */
    val beklemeKalanMs: Long get() = beklemeKalan

    /**
     * Uzun beklemeyi en çok [BEKLEME_PARCASI] ms'lik parçalara böler. Her parçadan sonra ekran yalnızca okunur
     * (dokunulmaz), böylece bekleme sırasında çıkıp kapanan bir engel uyarısı da görülür. Toplam süre değişmez.
     */
    private fun uzunBekle(ms: Long, hata: Boolean): Adim {
        beklemeKalan = ms
        beklemeHata = hata
        return beklemeParcasi()
    }

    private fun beklemeParcasi(): Adim {
        val p = minOf(BEKLEME_PARCASI, beklemeKalan)
        beklemeKalan -= p
        if (beklemeHata) hataAdimi = true else dinlenmeAdimi = true
        return Adim.Bekle(p, tazeOku = true)
    }

    /** Hata uyarısında Tamam'a bas, sonra uzun beklemeyi parça parça sürdür. */
    private fun tamamVeBekle(e: EkranAnalizi, ok: UiDugum?, ms: Long): Adim {
        if (ok == null) return uzunBekle(ms, hata = true)
        val ilk = minOf(BEKLEME_PARCASI, ms)
        beklemeKalan = ms - ilk
        beklemeHata = true
        hataAdimi = true
        return dokun(e, ok, ilk)
    }

    private fun dur(n: DurmaNedeni, ayrinti: String = "") = Adim.Dur(n, ayrinti)

    private fun dokun(analiz: EkranAnalizi, d: UiDugum, bekle: Long): Adim.Dokun {
        // Instagram'ın Bloks düğmeleri erişilebilirlik tıklamasını "kabul edip" bir şey yapmayabiliyor;
        // bu yüzden her zaman parmak dokunuşu (tikla = false).
        val h = analiz.tiklanabilirAta(d)
        return Adim.Dokun(h.no, d.sinir.ortaX, d.sinir.ortaY, tikla = false, sonraBekle = bekle)
    }

    fun adim(e: EkranAnalizi): Adim {
        dinlenmeAdimi = false
        hataAdimi = false
        val a = adimIc(e)
        sonAsama = when {
            a is Adim.Dur -> Asama.DIGER
            dinlenmeAdimi -> Asama.DINLENME
            hataAdimi -> Asama.HATA
            else -> when (faz) {
                Faz.BASLA, Faz.SECIM_BEKLE -> Asama.SEC_MODU
                Faz.SECILIYOR -> Asama.SECIM_BEKLEME
                Faz.ONAYLA, Faz.ONAY_BEKLE -> Asama.ONAY
                Faz.SILINIYOR -> Asama.SILME
                Faz.DENEME_CIKIS -> Asama.DIGER
            }
        }
        return a
    }

    private fun u(ms: Long): Long = uyum.ekranMs(ms)

    private fun adimIc(e: EkranAnalizi): Adim {
        if (tur.kalici && !deneme && !kaliciOnay) return dur(DurmaNedeni.KALICI_KAPALI)
        if (e.engelVar) { beklemeKalan = 0; return dur(DurmaNedeni.ENGEL) }
        // Dinlenme ya da hata sonrası bekleme sürüyor: yalnızca oku (engel yukarıda denetlendi), hiçbir şeye dokunma.
        if (beklemeKalan > 0) return beklemeParcasi()
        if (tur.tumunuTemizle) return temizle(e)
        if (tur.satirEylemi) return satir(e)
        if (e.hataVar && faz != Faz.SILINIYOR) {
            hataSayac++
            if (hataSayac >= 3) return dur(DurmaNedeni.HATA_TEKRAR)
            uyum.instagramYavas()
            hataAdimi = true
            val ok = e.tamamButonu
            faz = Faz.BASLA
            val b = uyum.dinlenmeMs(5_000L * hataSayac)
            return tamamVeBekle(e, ok, b)
        }
        return when (faz) {
            Faz.BASLA -> basla(e)
            Faz.SECIM_BEKLE -> secimBekle(e)
            Faz.SECILIYOR -> seciliyor(e)
            Faz.ONAYLA -> onayla(e)
            Faz.ONAY_BEKLE -> onayBekle(e)
            Faz.SILINIYOR -> siliniyor(e)
            Faz.DENEME_CIKIS -> dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur))
        }
    }

    private fun kalan(): Int = gunlukKalan - silinen

    /** Bu türün çalışabileceği ekranlar. */
    private val kabulEdilen: Set<EkranTuru> = when (tur) {
        Tur.BEGENI -> setOf(EkranTuru.BEGENILER)
        Tur.YORUM -> setOf(EkranTuru.YORUMLAR)
        Tur.HIKAYE_YANITI -> setOf(EkranTuru.HIKAYE_YANITLARI)
        Tur.DEGERLENDIRME -> setOf(EkranTuru.DEGERLENDIRMELER)
        Tur.ETIKET -> setOf(EkranTuru.ETIKETLER)
        Tur.CIKARTMA -> setOf(EkranTuru.CIKARTMA_YANITLARI)
        Tur.ARAMA -> setOf(EkranTuru.SON_ARAMALAR)
        Tur.KAYDEDILEN -> setOf(EkranTuru.KAYDEDILENLER)
        // Reels yalnız arşivlenir; kalıcı silme yalnız Gönderiler ekranında.
        Tur.GONDERI_ARSIV -> setOf(EkranTuru.GONDERILER, EkranTuru.REELS)
        Tur.GONDERI_SIL -> setOf(EkranTuru.GONDERILER)
        Tur.TAKIP -> setOf(EkranTuru.TAKIP)
    }

    /** İlk partide kabul edilen ekran; sonraki her denetim aynı ekranı ister (iş başka ekrana geçince durur). */
    private var bizimEkran: EkranTuru? = null

    private fun bizim(t: EkranTuru): Boolean = bizimEkran?.let { it == t } ?: (t in kabulEdilen)

    private fun kilitle(t: EkranTuru) {
        if (bizimEkran == null && t in kabulEdilen) bizimEkran = t
    }

    /**
     * Seçimsiz akışlarda (Tümünü temizle, takipten çıkma) dokunmadan önce ekran denetimi: bizim ekransa
     * null; başka bir türse dur; bilinmiyorsa kısa süre yeniden oku, sonra dur.
     */
    private fun ekranDenetle(e: EkranAnalizi): Adim? {
        val t = EkranTanima.tur(e)
        if (bizim(t)) { kilitle(t); bilinmeyenOkuma = 0; return null }
        if (t != EkranTuru.BILINMIYOR) return yanlisEkran(t)
        if (++bilinmeyenOkuma < 5) return Adim.Bekle(u(300), tazeOku = true)
        return yanlisEkran(null)
    }

    /** Ekranda başka bir türün başlığı mı var? (Seçim modunda başlık sayıya dönebilir; o zaman bilinmez.) */
    private fun yabanciEkran(e: EkranAnalizi): EkranTuru? =
        EkranTanima.tur(e).takeIf { !bizim(it) && it != EkranTuru.BILINMIYOR }

    private fun yanlisEkran(t: EkranTuru?): Adim.Dur =
        dur(DurmaNedeni.YANLIS_EKRAN, if (t != null) "Açık ekran: ${t.ad}. Hiçbir şeye dokunmadım." else "Ekran tanınmadı. Hiçbir şeye dokunmadım.")

    private fun basla(e: EkranAnalizi): Adim {
        if (!deneme && kalan() <= 0) return dur(DurmaNedeni.GUNLUK_SINIR)
        // Her parti başında ekran türü denetlenir: dinlenme sırasında başka bir ekrana geçilmiş olabilir.
        val ekran = EkranTanima.tur(e)
        if (!bizim(ekran)) {
            if (ekran != EkranTuru.BILINMIYOR) return yanlisEkran(ekran)
            if (e.secimModu(tur) && e.iptalButonu != null) {
                // Seçim modunda başlık sayıya dönmüş olabilir: seçimi kapatıp başlığa bak (silmez).
                if (++temizlemeDenemesi > 3) return yanlisEkran(null)
                return dokun(e, e.iptalButonu!!, u(400))
            }
            // Başlık geç çizilmiş olabilir: kısa süre yeniden oku, sonra dur.
            if (++bilinmeyenOkuma < 5) return Adim.Bekle(u(300), tazeOku = true)
            return yanlisEkran(null)
        }
        kilitle(ekran)
        bilinmeyenOkuma = 0
        ilkKontrol = true
        partiHedef = if (deneme) minOf(DENEME_HEDEF, partiBoyutu) else minOf(partiBoyutu, kalan())
        secilen = 0
        gecis = null
        gecisOncesiSayi = null
        dogrulandi = false
        istenen = 0
        enBuyukSayac = 0
        sonUzlasma = -1
        dokunulanlar.clear()
        bekleme = 0
        kaydirma = 0
        bosKaydirma = 0
        partiSorunu = false
        if (e.secimModu(tur)) {
            if (e.secimVar(tur)) {
                // Önceki bir çalışmadan ya da yarıda kalan bir partiden seçim açık kalmış. Üstüne seçip
                // onaylamak eski seçimi de siler ve günlük sınırı aşar: önce İptal ile temizle.
                if (++temizlemeDenemesi > 3) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Önceden açık kalan seçim temizlenemedi; silmeden durdum.")
                val iptal = e.iptalButonu
                return if (iptal != null) dokun(e, iptal, u(400)) else Adim.Geri(u(400))
            }
            temizlemeDenemesi = 0
            rapor = rapor.copy(secimModuAcildi = true)
            faz = Faz.SECILIYOR
            return seciliyor(e)
        }
        temizlemeDenemesi = 0
        val sec = e.secButonu
        if (sec == null) {
            if (e.ogeler().isEmpty()) {
                bosSayac++
                return if (bosSayac >= 4) dur(DurmaNedeni.LISTE_BOS) else Adim.Bekle(1_500)
            }
            bosSayac++
            return if (bosSayac >= 5) dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seç düğmesi bulunamadı.") else Adim.Bekle(1_000)
        }
        bosSayac = 0
        rapor = rapor.copy(secButonuBulundu = true)
        faz = Faz.SECIM_BEKLE
        return dokun(e, sec, u(250))
    }

    private fun secimBekle(e: EkranAnalizi): Adim {
        if (e.secimModu(tur)) {
            rapor = rapor.copy(secimModuAcildi = true)
            faz = Faz.SECILIYOR
            bekleme = 0
            return seciliyor(e)
        }
        bekleme++
        if (bekleme < 12) return Adim.Bekle(u(150), tazeOku = bekleme >= 3)
        secDenemesi++
        if (secDenemesi >= 3) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seç'e basınca seçim modu açılmadı.")
        faz = Faz.BASLA
        return Adim.Bekle(500)
    }

    private fun aciklama(o: UiDugum): String = (o.aciklama ?: o.metin ?: "").trim()

    /** Ekrandaki öğelerin, ekranda tek olan açıklama anahtarları ("a:..."). */
    private fun gorunenAciklamalar(e: EkranAnalizi): Set<String> {
        val a = e.ogeler().map { aciklama(it) }.filter { it.isNotBlank() }
        val sayi = a.groupingBy { it }.eachCount()
        return a.filter { sayi[it] == 1 }.map { "a:$it" }.toSet()
    }

    private var silinecekler: Set<String> = emptySet()
    private var dogrulamaBekleme = 0

    /** Kaydırınca yer anahtarları geçersizleşir. */
    private fun kaydirildi() {
        dokunulanlar.removeAll { it.startsWith("b:") }
    }

    private fun onaylaGec(e: EkranAnalizi, sayac: Int?): Adim {
        secilen = sayac ?: istenen
        rapor = rapor.copy(dokunulan = secilen)
        faz = Faz.ONAYLA
        bekleme = 0
        return onayla(e)
    }

    /**
     * Seçim döngüsü. İlk geçişte seçimin tuttuğu bir kez doğrulanır (☑ ya da "(n)").
     * Sonra her okumada ekrandaki seçilmemiş karelere tek seferde dokunulur ve hemen kaydırılır;
     * ekran tek tek beklenmez. Düğmedeki "(n)" sayacı, dokunulan sayıdan çok geride kalınca ya da
     * hedefe varınca kısa süre beklenip uzlaşılır: kaçan dokunuşlar yeniden denenir, sayaç hiç
     * artmıyorsa Instagram'ın seçim sınırına gelinmiş sayılır.
     */
    private fun seciliyor(e: EkranAnalizi): Adim {
        if (!e.secimModu(tur)) {
            // Seçim modu kapandıysa bir öğeye dokunmak gönderiyi açabilir: dur.
            return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seçim modu beklenmedik şekilde kapandı.")
        }
        yabanciEkran(e)?.let { return yanlisEkran(it) }
        val ogeler = e.ogeler()
        if (rapor.ekrandakiOge == 0) rapor = rapor.copy(ekrandakiOge = ogeler.size)
        val sayac = e.eylemSayisi(tur)
        if (sayac != null && sayac > enBuyukSayac) enBuyukSayac = sayac

        // 1) İlk geçişin doğrulanması.
        val g = gecis
        if (g != null) {
            val tutan = g.count { s -> ogeler.any { it.sinir == s && e.seciliMi(it) } }
            val once = gecisOncesiSayi
            val artis = if (sayac != null && once != null) sayac - once else 0
            val ilerleme = maxOf(tutan, artis)
            if (ilerleme < g.size && bekleme < GECIS_OKUMA) {
                bekleme++
                return Adim.Bekle(u(120), tazeOku = bekleme >= 2)
            }
            gecis = null
            bekleme = 0
            if (ilerleme <= 0) {
                if (tiklamaModu) {
                    tiklamaModu = false // aynı karelere parmakla dokunulacak
                    istenen = sayac ?: 0
                    dokunulanlar.clear()
                } else if (++bosGecis < 2) {
                    // Tek bir kaçan dokunuş (ör. listede son kalan kare) yüzünden durma: bir kez daha dene.
                    istenen = sayac ?: 0
                    dokunulanlar.clear()
                    partiSorunu = true
                    uyum.kacanDokunus()
                } else {
                    return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Öğelere dokununca seçim olmadı.")
                }
            } else {
                bosGecis = 0
                dogrulandi = true
                istenen = if (sayac != null && once != null) sayac else ilerleme
                sonUzlasma = istenen
                rapor = rapor.copy(dokunulan = istenen)
            }
        }

        val bilinen = sayac ?: istenen
        if (dogrulandi) rapor = rapor.copy(dokunulan = bilinen)

        // 2) Hedefe varıldı ya da sayaç çok geride: uzlaş.
        val uzlas = dogrulandi && (istenen >= partiHedef || (sayac != null && istenen - sayac >= GERIDE_SINIR))
        if (uzlas) {
            if (sayac == null || sayac >= minOf(istenen, partiHedef)) return onaylaGec(e, sayac)
            if (bekleme < UZLASMA_OKUMA) {
                bekleme++
                return Adim.Bekle(u(120), tazeOku = bekleme >= 2)
            }
            bekleme = 0
            if (sayac == sonUzlasma) {
                // Dokunulduğu hâlde sayaç hiç artmadı: Instagram daha fazla seçtirmiyor.
                secimSiniriGoruldu = true
                return onaylaGec(e, sayac)
            }
            sonUzlasma = sayac
            istenen = sayac // kaçan dokunuşlar yeniden denenecek
            partiSorunu = true
            uyum.kacanDokunus()
        }

        // 3) Ekrandaki seçilmemiş, bu partide dokunulmamış karelere tek seferde dokun.
        val aciklamalar = ogeler.groupingBy { aciklama(it) }.eachCount()
        fun anahtar(o: UiDugum): String {
            val a = aciklama(o)
            return if (a.isNotBlank() && aciklamalar[a] == 1) "a:$a" else "b:${o.sinir.anahtar()}"
        }
        val adaylar = ogeler.filter { !e.seciliMi(it) && anahtar(it) !in dokunulanlar && e.dokunmaNoktasi(it) != null }
        val l = e.liste
        if (adaylar.isNotEmpty() && istenen < partiHedef) {
            val al = adaylar.take(partiHedef - istenen)
            istenen += al.size
            al.forEach { dokunulanlar += anahtar(it) }
            bosKaydirma = 0
            bekleme = 0
            val dokunuslar = al.map { o ->
                val h = e.dokunmaHedefi(o)
                val (x, y) = e.dokunmaNoktasi(o)!!
                Adim.Dokun(h.no, x, y, tikla = tiklamaModu, sonraBekle = (hiz.dokunusArasi(rastgele) * uyum.ekran).toLong().coerceAtLeast(12))
            }
            if (!dogrulandi) {
                gecis = al.map { it.sinir }
                gecisOncesiSayi = sayac
                return Adim.Coklu(dokunuslar, sonraBekle = u(120))
            }
            // Doğrulandıysa ve ekrandakilerin hepsi alındıysa beklemeden kaydır.
            val kaydirilabilir = al.all { anahtar(it).startsWith("a:") }
            val kaydir = if (kaydirilabilir && l != null && istenen < partiHedef && al.size == adaylar.size && kaydirma < KAYDIRMA_SINIRI) {
                kaydirma++
                kaydirildi()
                Adim.Kaydir(l.no, l.sinir, 0)
            } else null
            return Adim.Coklu(dokunuslar, sonraBekle = u(if (kaydir != null) KAYDIRMA_SONRASI else 80), kaydir = kaydir)
        }

        // 4) Ekranda seçilecek kare yok. Dokunulup henüz ☑ görünmeyen kare varsa kaydırmadan önce
        // kısa süre bekle: kaydırınca yer anahtarı silinir ve o kareye yeniden dokunulabilirdi.
        val bekleyenKare = ogeler.any { !e.seciliMi(it) && anahtar(it) in dokunulanlar && anahtar(it).startsWith("b:") }
        if (bekleyenKare && bekleme < UZLASMA_OKUMA) {
            bekleme++
            return Adim.Bekle(u(120), tazeOku = bekleme >= 2)
        }
        if (dogrulandi && sayac != null && sayac < istenen && bekleme < UZLASMA_OKUMA) {
            bekleme++
            return Adim.Bekle(u(120), tazeOku = bekleme >= 2)
        }
        if (dogrulandi && sayac != null && sayac < istenen) {
            istenen = sayac
            partiSorunu = true
            uyum.kacanDokunus()
        }
        if (l != null && ogeler.isNotEmpty() && bosKaydirma < 2 && kaydirma < KAYDIRMA_SINIRI) {
            kaydirma++
            bosKaydirma++
            bekleme = 0
            kaydirildi()
            return Adim.Kaydir(l.no, l.sinir, u(KAYDIRMA_SONRASI))
        }
        if (bilinen > 0 && dogrulandi) return onaylaGec(e, sayac)
        if (ogeler.isEmpty()) {
            bekleme++
            if (bekleme < 6) return Adim.Bekle(u(500), tazeOku = true)
            return if (deneme) dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur)) else dur(DurmaNedeni.LISTE_BOS)
        }
        return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seçilecek öğe bulunamadı.")
    }

    private fun onayla(e: EkranAnalizi): Adim {
        if (!e.secimModu(tur)) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Onaydan önce seçim modu kapandı.")
        yabanciEkran(e)?.let { return yanlisEkran(it) }
        val b = e.eylemButonu(tur)
        if (b == null || !e.eylemEtkin(b)) {
            bekleme++
            if (bekleme < 10) return Adim.Bekle(u(150), tazeOku = bekleme >= 2)
            if (deneme && b != null) {
                rapor = rapor.copy(eylemButonuBulundu = true, eylemEtkin = false)
                faz = Faz.DENEME_CIKIS
                val iptal = e.iptalButonu
                return if (iptal != null) dokun(e, iptal, 800) else Adim.Geri(800)
            }
            return dur(DurmaNedeni.ARAYUZ_TANINMADI, if (b == null) "Silme düğmesi bulunamadı." else "Silme düğmesi pasif kaldı; seçim tutmadı.")
        }
        val n = e.eylemSayisi(tur) ?: secilen
        if (deneme) {
            rapor = rapor.copy(eylemButonuBulundu = true, eylemEtkin = true, eylemSayisi = e.eylemSayisi(tur))
            faz = Faz.DENEME_CIKIS
            val iptal = e.iptalButonu
            return if (iptal != null) dokun(e, iptal, 800) else Adim.Geri(800)
        }
        val okunan = e.eylemSayisi(tur)
        if (okunan != null && okunan < enBuyukSayac) {
            // Sayaç küçüldü: yazı yanlış okunuyor olabilir (ör. binlik ayraç). Onaylama.
            return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seçim sayacı tutarsız ($okunan, önce $enBuyukSayac); silmeden durdum.")
        }
        if (n > partiHedef) {
            // Sayaç hedefin üstünde (ör. geç güncellenen sayaç yüzünden fazladan dokunuş): onaylama, partiyi baştan kur.
            if (++asimDenemesi >= 3) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seçilen sayı ($n) parti hedefini ($partiHedef) aştı; silmeden durdum.")
            faz = Faz.BASLA
            val iptal = e.iptalButonu
            return if (iptal != null) dokun(e, iptal, u(400)) else Adim.Geri(u(400))
        }
        sonSayi = n.coerceAtLeast(1)
        // V3: silinecekleri (ekranda tek olan açıklamalarıyla) not al; silmeden sonra listede kalmamalılar.
        // Yalnızca gerçekten seçili (☑) görünenler: dokunulup tutmayanlar (kaçan dokunuş, Instagram'ın seçim
        // sınırı) silinmeyecek ve listede kalacak; onları saymak doğrulamayı yanlış durdururdu.
        val gorunenAnahtarlar = gorunenAciklamalar(e)
        silinecekler = e.ogeler().filter { e.seciliMi(it) }.map { "a:${aciklama(it)}" }.filter { it in gorunenAnahtarlar }.toSet()
        dogrulamaBekleme = 0
        // Silmeyi başlatabilecek dokunuştan hemen önce say: Durdur, ekranın kapanması, servisin kapanması
        // ya da engel uyarısı silme bitmeden gelse de bugünkü sayı Instagram'ın sildiğinin gerisinde kalmaz.
        silinen += sonSayi
        partiSilindi(sonSayi)
        eylemSinir = b.sinir
        eylemHedefSinir = e.tiklanabilirAta(b).sinir
        eylemOnceSayi = e.eylemButonlari(tur).size
        faz = Faz.ONAY_BEKLE
        bekleme = 0
        return dokun(e, b, u(250))
    }

    private fun onayBekle(e: EkranAnalizi): Adim {
        val hepsi = e.eylemButonlari(tur)
        val es = eylemSinir
        val hs = eylemHedefSinir
        // İlk bastığımız alt çubuk düğmesi olmayanlar: onay penceresindeki düğme.
        val adaylar = hepsi.filter { c ->
            (es == null || !c.sinir.icerir(es.ortaX, es.ortaY)) && (hs == null || !hs.icerir(c.sinir.ortaX, c.sinir.ortaY))
        }
        val onay = adaylar.lastOrNull() ?: if (hepsi.size > eylemOnceSayi) hepsi.last() else null
        if (onay != null) {
            // Onaylamadan hemen önce sayıyı yeniden oku: seçim ekrana geç yansırsa sayaç (ya da pencerenin
            // sorusundaki sayı) sayılandan büyük olabilir. Öyleyse onaylama, partiyi baştan kur.
            val simdi = listOfNotNull(e.eylemSayisi(tur), e.onaySorusuSayisi()).maxOrNull()
            if (simdi != null && simdi > sonSayi) {
                if (++asimDenemesi >= 3) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Onay penceresindeki sayı ($simdi) seçilenden ($sonSayi) büyük; silmeden durdum.")
                faz = Faz.BASLA
                val iptal = e.bul(Etiketler.IPTAL).lastOrNull()
                return if (iptal != null) dokun(e, iptal, u(400)) else Adim.Geri(u(400))
            }
            faz = Faz.SILINIYOR
            bekleme = 0
            return dokun(e, onay, u(400))
        }
        bekleme++
        if (!e.secimModu(tur)) {
            // Onay penceresi çıkmadan silindi.
            faz = Faz.SILINIYOR
            return Adim.Bekle(u(500))
        }
        if (bekleme >= 16) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Onay penceresi bulunamadı.")
        return Adim.Bekle(u(200), tazeOku = bekleme >= 3)
    }

    private fun siliniyor(e: EkranAnalizi): Adim {
        if (e.hataVar) {
            // Silme sonrası hata: parti onayda sayıldı (fazla sayım güvenli yöndedir); baştan dene.
            hataSayac++
            faz = Faz.BASLA
            if (hataSayac >= 3) return dur(DurmaNedeni.HATA_TEKRAR)
            uyum.instagramYavas()
            hataAdimi = true
            val ok = e.tamamButonu
            val b = uyum.dinlenmeMs(5_000L * hataSayac)
            return tamamVeBekle(e, ok, b)
        }
        val b = e.eylemButonu(tur)
        // Instagram 459: silmeden sonra seçim modu açık kalabilir; düğme yazısında sayı yok, seçim boşalınca pasifleşir.
        val bitti = !e.secimModu(tur) || b == null || e.eylemSayisi(tur) == 0 || !e.eylemEtkin(b)
        if (!bitti) {
            bekleme++
            if (bekleme >= 40) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Silmeden sonra liste yenilenmedi.")
            return Adim.Bekle(u(250), tazeOku = bekleme >= 3)
        }
        // V3: seçilenler hâlâ listede mi? Liste geç yenilenebilir; biraz bekle, sonra dur.
        if (silinecekler.size >= DOGRULAMA_EN_AZ) {
            val kalan = silinecekler.intersect(gorunenAciklamalar(e))
            if (kalan.size * 2 > silinecekler.size) {
                dogrulamaBekleme++
                if (dogrulamaBekleme < DOGRULAMA_OKUMA) return Adim.Bekle(u(300), tazeOku = true)
                return dur(DurmaNedeni.DOGRULANAMADI, "${silinecekler.size} öğeden ${kalan.size} tanesi silmeden sonra hâlâ listede.")
            }
        }
        // Instagram silmeyi geç bitirdiyse sonraki dinlenmeyi uzat; sorunsuz partide eski hâline dön.
        if (bekleme >= YAVAS_SILME) uyum.instagramYavas() else if (!partiSorunu) uyum.temizParti()
        partiSayisi++
        hataSayac = 0
        asimDenemesi = 0
        faz = Faz.BASLA
        if (kalan() <= 0) {
            // Günlük sınır doldu, ama son partinin ardından gelen bir engel uyarısı da görülmeli (24 saat
            // beklemesi ancak öyle başlar): kısa süre yalnızca okuyarak izle; sonra basla GUNLUK_SINIR ile durur.
            return uzunBekle(SON_IZLEME_MS, hata = false)
        }
        val ara = if (partiSayisi % hiz.molaHerParti == 0) hiz.molaMs else hiz.partiArasi(rastgele)
        return uzunBekle(uyum.dinlenmeMs(ara), hata = false)
    }

    // ---- Satır eylemli ekranlar (takipten çıkma) ----

    private var satirAsama = 0
    private var satirHedef: Dikdortgen? = null
    /** Dokunulan satırın anahtarı (hesap adı); satır listede yer değiştirse de aynı hesabı tanır. */
    private var satirHedefAnahtar: String? = null
    private var ekranDisiOkuma = 0
    private val denenenSatirlar = HashSet<String>()
    private var ardArdaBasarisiz = 0

    private fun satirAnahtari(e: EkranAnalizi, b: UiDugum): String {
        val satir = e.ogeler().firstOrNull { it.sinir.icerir(b.sinir.ortaX, b.sinir.ortaY) }
        val ad = satir?.hepsi()?.mapNotNull { it.metin?.takeIf { m -> m.isNotBlank() && !Etiketler.eslesir(m, tur.eylem + Etiketler.TAKIP_ET) } }?.firstOrNull()
        return ad?.let { "a:$it" } ?: "b:${b.sinir.anahtar()}"
    }

    /**
     * Her satırdaki "Takiptesin" düğmesine tek tek basılır; onay penceresi çıkarsa "Takibi bırak" ile
     * onaylanır; düğme "Takip et"e dönünce sayılır. Her hesaptan sonra dinlenilir; günlük sınır ayrıdır.
     * Denemede yalnızca düğmeler sayılır, hiçbir şeye dokunulmaz.
     */
    /**
     * Takip listesi ekranında mıyız? Değilsek (ör. dokunuş hesap sayfasını açtıysa) birkaç kez yeniden
     * okunur, sonra orada hiçbir şeye dokunmadan durulur. Onay penceresi açıkken bakılmaz.
     */
    private fun satirEkranDisi(e: EkranAnalizi): Adim? {
        if (e.bul(Etiketler.TAKIBI_BIRAK).isNotEmpty() || e.turTahmini() == tur.ekran) {
            ekranDisiOkuma = 0
            return null
        }
        ekranDisiOkuma++
        if (ekranDisiOkuma < 4) return Adim.Bekle(u(300), tazeOku = true)
        return dur(DurmaNedeni.EKRANDAN_CIKILDI, "${tur.trBaslik} listesi kapandı (bir hesap sayfası açılmış olabilir). Listeye dönüp yeniden başlat.")
    }

    /** Bu satırın onay penceresine basıldı mı (geç gelen pencere bir kez onaylanır). */
    private var satirOnaylandi = false

    private fun satir(e: EkranAnalizi): Adim {
        if (e.hataVar) return dur(DurmaNedeni.HATA_TEKRAR)
        if (ilkKontrol) satirEkranDisi(e)?.let { return it }
        when (satirAsama) {
            0 -> {
                if (!ilkKontrol) {
                    if (e.turTahmini() != tur.ekran) return dur(DurmaNedeni.YANLIS_EKRAN)
                    ilkKontrol = true
                }
                val dugmeler = e.listedeBul(tur.eylem).filter { e.dokunmaNoktasi(it) != null }
                if (deneme) {
                    rapor = rapor.copy(ekrandakiOge = dugmeler.size, eylemButonuBulundu = dugmeler.isNotEmpty(), eylemEtkin = dugmeler.isNotEmpty())
                    return dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur))
                }
                if (kalan() <= 0) return dur(DurmaNedeni.GUNLUK_SINIR)
                // Her satırdan önce: dinlenme sırasında başka bir ekrana (ör. bir hesap sayfası) geçilmiş olabilir.
                ekranDenetle(e)?.let { return it }
                val hedef = dugmeler.firstOrNull { satirAnahtari(e, it) !in denenenSatirlar }
                val l = e.liste
                if (hedef == null) {
                    if (l != null && e.ogeler().isNotEmpty() && bosKaydirma < 3 && kaydirma < KAYDIRMA_SINIRI) {
                        kaydirma++
                        bosKaydirma++
                        return Adim.Kaydir(l.no, l.sinir, u(400))
                    }
                    return dur(DurmaNedeni.LISTE_BOS)
                }
                bosKaydirma = 0
                val anahtar = satirAnahtari(e, hedef)
                denenenSatirlar += anahtar
                satirHedefAnahtar = anahtar
                satirHedef = hedef.sinir
                satirAsama = 1
                satirOnaylandi = false
                bekleme = 0
                // Herkese açık hesapta bu dokunuş tek başına takipten çıkarır: doğrulamayı beklemeden say ki
                // Durdur ya da ekranın kapanması günlük takip sınırını eksik bırakmasın.
                silinen++
                partiSilindi(1)
                val (x, y) = e.dokunmaNoktasi(hedef)!!
                return Adim.Dokun(e.tiklanabilirAta(hedef).no, x, y, tikla = false, sonraBekle = u(400))
            }
            1 -> {
                yabanciEkran(e)?.let { return yanlisEkran(it) }
                // Onay penceresi (listenin dışında "Takibi bırak") varsa onayla.
                val onay = e.bul(Etiketler.TAKIBI_BIRAK).lastOrNull()
                if (onay != null) {
                    satirAsama = 2
                    satirOnaylandi = true
                    bekleme = 0
                    return dokun(e, onay, u(500))
                }
                satirAsama = 2
                return satirDogrula(e)
            }
            else -> return satirDogrula(e)
        }
    }

    private fun satirDogrula(e: EkranAnalizi): Adim {
        val s = satirHedef
        val anahtar = satirHedefAnahtar
        // Hesap adıyla tanınıyorsa ada bak (satır kalkıp alttaki yukarı kayabilir); yoksa yere.
        val hala = if (anahtar != null && anahtar.startsWith("a:")) e.listedeBul(tur.eylem).any { satirAnahtari(e, it) == anahtar }
        else s != null && e.listedeBul(tur.eylem).any { it.sinir == s }
        val onaylar = e.bul(Etiketler.TAKIBI_BIRAK)
        val onayAcik = onaylar.isNotEmpty()
        if (onayAcik && !satirOnaylandi) {
            // Gizli hesabın onay penceresi geç geldi: bu satır için bir kez onayla.
            satirOnaylandi = true
            bekleme = 0
            return dokun(e, onaylar.last(), u(500))
        }
        if (hala || onayAcik) {
            bekleme++
            if (bekleme < 10) return Adim.Bekle(u(250), tazeOku = bekleme >= 2)
            // Olmadı: bu satırı atla, art arda üç kez olursa dur.
            ardArdaBasarisiz++
            uyum.kacanDokunus()
            satirAsama = 0
            bekleme = 0
            if (ardArdaBasarisiz >= 3) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Takipten çıkma üç kez onaylanmadı.")
            // Açık kalan onay penceresini kapatmadan sonraki satıra dokunma.
            if (onayAcik) return e.iptalButonu?.let { dokun(e, it, u(500)) } ?: Adim.Geri(u(500))
            return Adim.Bekle(u(500))
        }
        ardArdaBasarisiz = 0
        partiSayisi++
        satirAsama = 0
        bekleme = 0
        // Sınır doldu: son takipten çıkmanın ardından gelen engeli görmek için kısa süre yalnızca okuyarak izle.
        if (kalan() <= 0) return uzunBekle(SON_IZLEME_MS, hata = false)
        val ara = if (partiSayisi % hiz.molaHerParti == 0) hiz.molaMs else hiz.takipArasi(rastgele)
        return uzunBekle(uyum.dinlenmeMs(ara), hata = false)
    }

    // ---- "Tümünü temizle" ekranları (Son aramalar) ----

    private var temizleAsama = 0
    /** "Tümünü temizle" öncesi sayılan kayıtlar (satır yazılarıyla). */
    /** "Tümünü temizle" öncesi sayım: bulunan kayıt, son okunan ekranın satırları, art arda değişmeyen okuma. */
    private var sayimToplam = 0
    private var sayimOnceki: List<String>? = null
    private var sayimAyni = 0
    private var sayimBitti = false

    private fun satirAnahtari(o: UiDugum): String =
        o.hepsi().mapNotNull { (it.metin ?: it.aciklama)?.trim()?.takeIf { t -> t.isNotEmpty() } }.joinToString("|")
            .ifEmpty { "b:${o.sinir.anahtar()}" }

    private fun sayimDur(neden: String): Adim.Dur =
        dur(DurmaNedeni.ARAYUZ_TANINMADI, "$neden Kayıtları kesin sayamadığım için \"${tur.trEylem}\" düğmesine basmadım.")

    /**
     * Liste sonuna kadar yalnızca okuyarak kaydırılır ve kayıtlar sayılır. Kaydırılabilir görünmese de
     * kaydırılır (uygulama gerekirse parmakla kaydırır). Ekran art arda iki kez değişmeden okununca listenin
     * sonuna varılmış sayılır. Ardışık ekranlar örtüşen satırlarıyla birleştirilir; satırlar birbirinden
     * ayırt edilemiyorsa ya da örtüşme tek türlü bulunamıyorsa durulur. Bitince null döner.
     */
    private fun sayimAdimi(e: EkranAnalizi): Adim? {
        val ekran = e.ogeler().map { satirAnahtari(it) }
        if (ekran.any { it.startsWith("b:") } || ekran.toSet().size != ekran.size)
            return sayimDur("Listedeki satırlar birbirinden ayırt edilemiyor.")
        val onceki = sayimOnceki
        when {
            onceki == null -> sayimToplam = ekran.size
            ekran == onceki -> sayimAyni++
            else -> {
                sayimAyni = 0
                val ortak = (1..minOf(onceki.size, ekran.size)).filter { k -> onceki.takeLast(k) == ekran.take(k) }
                if (ortak.size != 1) return sayimDur("Kaydırınca liste kesintisiz okunamadı.")
                sayimToplam += ekran.size - ortak.single()
            }
        }
        sayimOnceki = ekran
        if (sayimToplam > kalan()) return dur(DurmaNedeni.GUNLUK_SINIR,
            "Listede en az $sayimToplam kayıt var, bugün ${kalan()} kaldı. \"${tur.trEylem}\" hepsini birden siler; bu yüzden başlamadım.")
        if (sayimAyni >= 2) { sayimBitti = true; return null }
        val l = e.liste ?: return sayimDur("Liste bulunamadı, sonuna kadar kaydırılamadı.")
        if (kaydirma >= KAYDIRMA_SINIRI) return sayimDur("Liste $KAYDIRMA_SINIRI kaydırmada bitmedi (en az $sayimToplam kayıt).")
        kaydirma++
        return Adim.Kaydir(l.no, l.sinir, u(KAYDIRMA_SONRASI))
    }

    /**
     * Seçim yok: tek "Tümünü temizle" düğmesine basılır, aynı yazılı onay düğmesi görülünce onaylanır,
     * liste boşalınca biter. Denemede yalnızca düğme aranır, hiçbir şeye dokunulmaz.
     */
    private fun temizle(e: EkranAnalizi): Adim {
        if (e.hataVar) return dur(DurmaNedeni.HATA_TEKRAR)
        when (temizleAsama) {
            0 -> {
                if (!ilkKontrol) {
                    if (e.turTahmini() != tur.ekran) return dur(DurmaNedeni.YANLIS_EKRAN)
                    ilkKontrol = true
                }
                val ogeSayisi = e.ogeler().size
                val b = e.eylemButonu(tur)
                if (b == null) {
                    if (ogeSayisi == 0) return if (deneme) dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur)) else dur(DurmaNedeni.LISTE_BOS)
                    bekleme++
                    if (bekleme < 6) return Adim.Bekle(u(300), tazeOku = bekleme >= 2)
                    rapor = rapor.copy(ekrandakiOge = ogeSayisi)
                    return if (deneme) dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur))
                    else dur(DurmaNedeni.ARAYUZ_TANINMADI, "\"${tur.trEylem}\" düğmesi bulunamadı.")
                }
                rapor = rapor.copy(ekrandakiOge = ogeSayisi, eylemButonuBulundu = true, eylemEtkin = e.eylemEtkin(b))
                if (deneme) return dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur))
                if (!e.eylemEtkin(b)) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "\"${tur.trEylem}\" düğmesi pasif.")
                if (kalan() <= 0) return dur(DurmaNedeni.GUNLUK_SINIR)
                ekranDenetle(e)?.let { return it }
                // "Tümünü temizle" ekrandakileri değil listenin hepsini siler: önce liste sonuna kadar
                // kaydırılıp (yalnızca okuyarak) kayıtlar sayılır; günlük sınıra sığmıyorsa hiç başlanmaz.
                // Sayım kesin değilse düğmeye hiç basılmaz.
                if (!sayimBitti) sayimAdimi(e)?.let { return it }
                val toplam = maxOf(sayimToplam, ogeSayisi, 1)
                if (toplam > kalan()) return dur(DurmaNedeni.GUNLUK_SINIR,
                    "Listede $toplam kayıt var, bugün ${kalan()} kaldı. \"${tur.trEylem}\" hepsini birden siler; bu yüzden başlamadım.")
                sonSayi = toplam
                eylemSinir = b.sinir
                eylemHedefSinir = e.tiklanabilirAta(b).sinir
                eylemOnceSayi = e.eylemButonlari(tur).size
                temizleAsama = 1
                bekleme = 0
                // Ana akıştaki gibi: silmeyi başlatabilecek dokunuştan önce say.
                silinen += sonSayi
                partiSilindi(sonSayi)
                return dokun(e, b, u(300))
            }
            1 -> {
                yabanciEkran(e)?.let { return yanlisEkran(it) }
                val es = eylemSinir
                val hs = eylemHedefSinir
                val hepsi = e.eylemButonlari(tur)
                val onay = hepsi.filter { c ->
                    (es == null || !c.sinir.icerir(es.ortaX, es.ortaY)) && (hs == null || !hs.icerir(c.sinir.ortaX, c.sinir.ortaY))
                }.lastOrNull() ?: if (hepsi.size > eylemOnceSayi) hepsi.last() else null
                if (onay != null) {
                    temizleAsama = 2
                    bekleme = 0
                    return dokun(e, onay, u(400))
                }
                if (e.ogeler().isEmpty()) {
                    temizleAsama = 2
                    return Adim.Bekle(u(200))
                }
                bekleme++
                if (bekleme >= 16) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Onay penceresi bulunamadı.")
                return Adim.Bekle(u(200), tazeOku = bekleme >= 3)
            }
            else -> {
                if (e.ogeler().isNotEmpty() && e.eylemButonu(tur) != null) {
                    bekleme++
                    if (bekleme >= 20) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Liste temizlenmedi.")
                    return Adim.Bekle(u(250), tazeOku = bekleme >= 3)
                }
                partiSayisi++
                return dur(DurmaNedeni.LISTE_BOS)
            }
        }
    }

    companion object {
        /** Denemede en fazla bu kadar öğe seçilip bırakılır (bir kaydırmayı da dener). */
        const val DENEME_HEDEF = 20
        /** İlk geçişten sonra seçimi doğrulamak için en fazla bu kadar yeniden okunur. */
        const val GECIS_OKUMA = 6
        /** Sayaç dokunulandan bu kadar geride kalınca kısa süre beklenip uzlaşılır. */
        const val GERIDE_SINIR = 30
        /** Uzlaşmada sayacın yetişmesi için en fazla bu kadar yeniden okunur. */
        const val UZLASMA_OKUMA = 8
        /** Kaydırma hareketi bittikten sonra liste otursun diye beklenen süre. */
        const val KAYDIRMA_SONRASI = 120L
        /** Bir partide en fazla bu kadar kaydırılır. */
        const val KAYDIRMA_SINIRI = 80
        /** Silme sonrası doğrulama: en az bu kadar izlenen öğe varsa yapılır. */
        const val DOGRULAMA_EN_AZ = 3
        /** Seçilenler listede durursa en fazla bu kadar yeniden okunur. */
        const val DOGRULAMA_OKUMA = 8
        /** Günlük sınırı dolduran partiden sonra engel uyarısı için yalnızca okuyarak izlenen süre. */
        const val SON_IZLEME_MS = 5_000L
        /** Uzun beklemeler bu kadarlık parçalara bölünür; aralarda ekran yalnızca okunur. */
        const val BEKLEME_PARCASI = 1_000L
        /** Silmenin bitmesi bu kadar okumadan (~3 sn) uzun sürerse Instagram yavaş sayılır. */
        const val YAVAS_SILME = 12
    }
}
