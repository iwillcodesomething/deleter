package deleter.motor

import kotlin.random.Random

/** Motorun telefona yaptırdığı tek bir iş. Her adımdan sonra [sonraBekle] ms beklenir. */
sealed class Adim {
    abstract val sonraBekle: Long

    /** Düğüme dokun. [tikla] true ise önce erişilebilirlik tıklaması denenir, olmazsa (x,y) noktasına dokunulur. */
    data class Dokun(val no: Int, val x: Int, val y: Int, val tikla: Boolean, override val sonraBekle: Long) : Adim()

    /** Listeyi bir sayfa kaydır. Erişilebilirlik kaydırması olmazsa [sinir] içinde parmakla kaydırılır. */
    data class Kaydir(val no: Int, val sinir: Dikdortgen, override val sonraBekle: Long) : Adim()

    data class Geri(override val sonraBekle: Long) : Adim()

    data class Bekle(override val sonraBekle: Long) : Adim()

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
    fun ozet(tur: Tur): String = buildString {
        append(if (secButonuBulundu) "✓ Seç düğmesi" else "✗ Seç düğmesi yok")
        append(if (secimModuAcildi) "\n✓ Seçim modu açıldı" else "\n✗ Seçim modu açılmadı")
        append("\n• Ekranda $ekrandakiOge öğe, $dokunulan tanesi seçildi")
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

    val basarili: Boolean get() = secimModuAcildi && dokunulan > 0 && eylemButonuBulundu && eylemEtkin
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

    private var partiHedef = 0
    private val dokunulanlar = LinkedHashSet<String>()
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
    private var secimDogrulandi = false

    private fun dur(n: DurmaNedeni, ayrinti: String = "") = Adim.Dur(n, ayrinti)

    private fun dokun(analiz: EkranAnalizi, d: UiDugum, bekle: Long): Adim.Dokun {
        // Instagram'ın Bloks düğmeleri erişilebilirlik tıklamasını "kabul edip" bir şey yapmayabiliyor;
        // bu yüzden her zaman parmak dokunuşu (tikla = false).
        val h = analiz.tiklanabilirAta(d)
        return Adim.Dokun(h.no, d.sinir.ortaX, d.sinir.ortaY, tikla = false, sonraBekle = bekle)
    }

    fun adim(e: EkranAnalizi): Adim {
        if (e.engelVar) return dur(DurmaNedeni.ENGEL)
        if (e.hataVar && faz != Faz.SILINIYOR) {
            hataSayac++
            if (hataSayac >= 3) return dur(DurmaNedeni.HATA_TEKRAR)
            val ok = e.tamamButonu
            faz = Faz.BASLA
            return if (ok != null) dokun(e, ok, 5_000L * hataSayac) else Adim.Bekle(5_000L * hataSayac)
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

    private fun basla(e: EkranAnalizi): Adim {
        if (!deneme && kalan() <= 0) return dur(DurmaNedeni.GUNLUK_SINIR)
        if (!ilkKontrol) {
            val t = e.turTahmini()
            if (t != tur && !e.secimModu(tur)) return dur(DurmaNedeni.YANLIS_EKRAN)
            ilkKontrol = true
        }
        partiHedef = if (deneme) minOf(3, hiz.partiBoyutu) else minOf(hiz.partiBoyutu, kalan())
        dokunulanlar.clear()
        bekleme = 0
        kaydirma = 0
        if (e.secimModu(tur)) {
            rapor = rapor.copy(secimModuAcildi = true)
            faz = Faz.SECILIYOR
            return Adim.Bekle(300)
        }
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
        return dokun(e, sec, 1_200)
    }

    private fun secimBekle(e: EkranAnalizi): Adim {
        if (e.secimModu(tur)) {
            rapor = rapor.copy(secimModuAcildi = true)
            faz = Faz.SECILIYOR
            bekleme = 0
            return Adim.Bekle(300)
        }
        bekleme++
        if (bekleme < 3) return Adim.Bekle(700)
        secDenemesi++
        if (secDenemesi >= 3) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seç'e basınca seçim modu açılmadı.")
        faz = Faz.BASLA
        return Adim.Bekle(500)
    }

    private fun seciliyor(e: EkranAnalizi): Adim {
        if (!e.secimModu(tur)) {
            // Seçim modu kapandıysa bir öğeye dokunmak gönderiyi açabilir: dur.
            return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seçim modu beklenmedik şekilde kapandı.")
        }
        val ogeler = e.ogeler()
        if (rapor.ekrandakiOge == 0) rapor = rapor.copy(ekrandakiOge = ogeler.size)
        // İlk 3 dokunuştan sonra seçimin tuttuğunu doğrula. Instagram ekranı geç güncelleyebilir:
        // birkaç kez yeniden okumadan "seçim olmadı" deme.
        if (dokunulanlar.size >= 3 && !secimDogrulandi) {
            if (e.secimVar(tur)) {
                secimDogrulandi = true
                bekleme = 0
            } else {
                bekleme++
                if (bekleme < 5) return Adim.Bekle(800)
                return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Öğelere dokununca seçim olmadı.")
            }
        }
        if (dokunulanlar.size >= partiHedef) {
            faz = Faz.ONAYLA
            bekleme = 0
            return Adim.Bekle(500)
        }
        val aday = ogeler.firstOrNull { !e.seciliMi(it) && it.sinir.anahtar() !in dokunulanlar && e.dokunmaNoktasi(it) != null }
        if (aday == null) {
            if (dokunulanlar.isNotEmpty()) {
                faz = Faz.ONAYLA
                bekleme = 0
                return Adim.Bekle(500)
            }
            val l = e.liste
            if (l != null && kaydirma < 2 && ogeler.isNotEmpty()) {
                kaydirma++
                return Adim.Kaydir(l.no, l.sinir, 1_200)
            }
            if (ogeler.isEmpty()) {
                bekleme++
                if (bekleme < 4) return Adim.Bekle(1_500)
                return if (deneme) dur(DurmaNedeni.DENEME_TAMAM, rapor.ozet(tur)) else dur(DurmaNedeni.LISTE_BOS)
            }
            return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Seçilecek öğe bulunamadı.")
        }
        dokunulanlar += aday.sinir.anahtar()
        rapor = rapor.copy(dokunulan = dokunulanlar.size)
        val h = e.dokunmaHedefi(aday)
        val (x, y) = e.dokunmaNoktasi(aday)!!
        // Öğelere erişilebilirlik tıklaması yerine gerçek dokunuş: Instagram kareleri özel dokunuş işler.
        return Adim.Dokun(h.no, x, y, tikla = false, sonraBekle = hiz.dokunusArasi(rastgele))
    }

    private fun onayla(e: EkranAnalizi): Adim {
        if (!e.secimModu(tur)) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Onaydan önce seçim modu kapandı.")
        val b = e.eylemButonu(tur)
        if (b == null || !e.eylemEtkin(b)) {
            bekleme++
            if (bekleme < 4) return Adim.Bekle(600)
            if (deneme && b != null) {
                rapor = rapor.copy(eylemButonuBulundu = true, eylemEtkin = false)
                faz = Faz.DENEME_CIKIS
                val iptal = e.iptalButonu
                return if (iptal != null) dokun(e, iptal, 800) else Adim.Geri(800)
            }
            return dur(DurmaNedeni.ARAYUZ_TANINMADI, if (b == null) "Silme düğmesi bulunamadı." else "Silme düğmesi pasif kaldı; seçim tutmadı.")
        }
        val n = e.eylemSayisi(tur) ?: dokunulanlar.size
        if (deneme) {
            rapor = rapor.copy(eylemButonuBulundu = true, eylemEtkin = true, eylemSayisi = e.eylemSayisi(tur))
            faz = Faz.DENEME_CIKIS
            val iptal = e.iptalButonu
            return if (iptal != null) dokun(e, iptal, 800) else Adim.Geri(800)
        }
        sonSayi = minOf(n, dokunulanlar.size).coerceAtLeast(1)
        eylemSinir = b.sinir
        eylemHedefSinir = e.tiklanabilirAta(b).sinir
        eylemOnceSayi = e.eylemButonlari(tur).size
        faz = Faz.ONAY_BEKLE
        bekleme = 0
        return dokun(e, b, 1_000)
    }

    private fun onayBekle(e: EkranAnalizi): Adim {
        val hepsi = e.eylemButonlari(tur)
        val es = eylemSinir
        val hs = eylemHedefSinir
        // İlk bastığımız alt çubuk düğmesi olmayanlar: onay penceresindeki düğme.
        val adaylar = hepsi.filter { c ->
            (es == null || !c.sinir.icerir(es.ortaX, es.ortaY)) && (hs == null || !hs.icerir(c.sinir.ortaX, c.sinir.ortaY))
        }
        val secilen = adaylar.lastOrNull() ?: if (hepsi.size > eylemOnceSayi) hepsi.last() else null
        if (secilen != null) {
            faz = Faz.SILINIYOR
            bekleme = 0
            return dokun(e, secilen, 1_500)
        }
        bekleme++
        if (!e.secimModu(tur)) {
            // Onay penceresi çıkmadan silindi.
            faz = Faz.SILINIYOR
            return Adim.Bekle(500)
        }
        if (bekleme >= 5) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Onay penceresi bulunamadı.")
        return Adim.Bekle(600)
    }

    private fun siliniyor(e: EkranAnalizi): Adim {
        if (e.hataVar) {
            // Silme sonrası hata: sayma, baştan dene.
            hataSayac++
            faz = Faz.BASLA
            if (hataSayac >= 3) return dur(DurmaNedeni.HATA_TEKRAR)
            val ok = e.tamamButonu
            return if (ok != null) dokun(e, ok, 5_000L * hataSayac) else Adim.Bekle(5_000L * hataSayac)
        }
        val b = e.eylemButonu(tur)
        // Instagram 459: silmeden sonra seçim modu açık kalabilir; düğme yazısında sayı yok, seçim boşalınca pasifleşir.
        val bitti = !e.secimModu(tur) || b == null || e.eylemSayisi(tur) == 0 || !e.eylemEtkin(b)
        if (!bitti) {
            bekleme++
            if (bekleme >= 12) return dur(DurmaNedeni.ARAYUZ_TANINMADI, "Silmeden sonra liste yenilenmedi.")
            return Adim.Bekle(700)
        }
        silinen += sonSayi
        partiSayisi++
        hataSayac = 0
        partiSilindi(sonSayi)
        faz = Faz.BASLA
        if (kalan() <= 0) return dur(DurmaNedeni.GUNLUK_SINIR)
        val ara = if (partiSayisi % hiz.molaHerParti == 0) hiz.molaMs else hiz.partiArasi(rastgele)
        return Adim.Bekle(ara)
    }
}
