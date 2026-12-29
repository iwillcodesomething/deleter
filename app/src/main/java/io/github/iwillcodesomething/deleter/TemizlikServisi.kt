package io.github.iwillcodesomething.deleter

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.content.ClipData
import android.content.Intent
import android.graphics.Path
import android.graphics.Rect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityWindowInfo
import deleter.motor.Adim
import deleter.motor.AdimKapisi
import deleter.motor.Asama
import deleter.motor.BekleyenAdim
import deleter.motor.Dikdortgen
import deleter.motor.DurmaKarari
import deleter.motor.DurmaNedeni
import deleter.motor.EkranAnalizi
import deleter.motor.Gezgin
import deleter.motor.Hatirlatma
import deleter.motor.Motor
import deleter.motor.PencereBekcisi
import deleter.motor.PencereBilgisi
import deleter.motor.PencereSonucu
import deleter.motor.PencereTuru
import deleter.motor.Tani
import deleter.motor.TaniPaketi
import deleter.motor.Tur
import deleter.motor.UiDugum
import deleter.motor.Uygulama
import deleter.motor.ZamanProfili
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Instagram ekranını okuyup motorun istediği dokunuşları yapan erişilebilirlik servisi.
 * Yalnızca kullanıcı panelde Dene ya da Sil'e bastığında iş yapar.
 */
class TemizlikServisi : AccessibilityService() {

    companion object {
        const val INSTAGRAM = "com.instagram.android"
        private const val EN_FAZLA_DUGUM = 4000
        private const val DOKUNUS_MS = 10L
        private const val KAYDIRMA_MS = 220L
        private const val TUTMA_MS = 60L

        @Volatile
        var ornek: TemizlikServisi? = null
            private set
    }

    private val ana = Handler(Looper.getMainLooper())
    private lateinit var kayit: Kayit
    private lateinit var panel: Panel
    private var motor: Motor? = null
    private var dugumler: List<AccessibilityNodeInfo> = emptyList()

    var calisiyor: Boolean = false
        private set

    var durumMetni: String = "Instagram'da Profil > ☰ > Hareketlerin > Beğeniler (ya da Yorumlar) ekranını aç, sonra Dene'ye bas."
        private set

    private val dongu = Runnable { adimAt() }

    /** Her başlatmada artar; eski bir dokunuş zinciri yeni çalışmaya karışmasın. */
    private var calismaNo = 0

    /** Seçim süresini ölçmek için (panelde gösterilir). */
    private var secimBaslangic = 0L
    private var oncekiFaz: Motor.Faz? = null
    private var sonSecimOzeti = ""

    /** Ekran okuma ölçümü (tanı ve özet için). */
    private var okumaSayisi = 0
    private var okumaToplamMs = 0L
    private var sonTemizleme = 0L
    private var sonOkumaMs = 0L

    /** Aşama aşama süre dökümü (bkz. docs/PROFIL.md). */
    private var profil = ZamanProfili()
    /** Son adımın beklemesinin başladığı an ve sayılacağı aşama. */
    private var bekleBasi = 0L
    private var bekleAsama = Asama.DIGER
    private var partiBas = 0L
    private var oncekiParti = 0
    private var oncekiSilinen = 0

    /** V1.1: kullanıcının "Ekranı kaydet" ile topladığı maskeli ekranlar. */
    private val paket = TaniPaketi()
    val paketSayisi: Int get() = paket.kayitlar.size

    override fun onServiceConnected() {
        super.onServiceConnected()
        kayit = Kayit(this)
        panel = Panel(this)
        ornek = this
        ondekiUygulamayiKontrolEt()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!::panel.isInitialized) return
        // İçerik değişikliği olaylarına abone olmamızın tek nedeni, Android'in düğüm önbelleğini
        // tazelemesi (0.1.3'te seçilen kareler eski hâliyle okunuyordu). Burada iş yapılmaz.
        val t = event?.eventType ?: return
        if (t == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || t == AccessibilityEvent.TYPE_WINDOWS_CHANGED) {
            ondekiUygulamayiKontrolEt()
        }
    }

    override fun onInterrupt() {
        durdur()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        kapat()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        kapat()
        super.onDestroy()
    }

    private fun kapat() {
        if (::panel.isInitialized) {
            durdur(DurmaNedeni.KULLANICI)
            panel.gizle()
        }
        ana.removeCallbacks(dongu)
        if (ornek === this) ornek = null
    }

    /** Öndeki uygulama penceresinin paketi; bildirim paneli, klavye gibi sistem pencereleri sayılmaz. */
    private fun ondekiUygulama(): String? {
        val ws = try {
            windows
        } catch (e: Exception) {
            return null
        }
        val uygulamalar = ws.filter { it.type == AccessibilityWindowInfo.TYPE_APPLICATION }
        val aktif = uygulamalar.firstOrNull { it.isActive || it.isFocused } ?: uygulamalar.firstOrNull()
        return aktif?.root?.packageName?.toString()
    }

    /** Panelin açık olduğu uygulama (Instagram; V4: TikTok, X, Facebook yalnızca tanı paketi için). */
    var aktifUygulama: Uygulama = Uygulama.INSTAGRAM
        private set

    private fun ondekiUygulamayiKontrolEt() {
        val paket = ondekiUygulama() ?: return
        val u = Uygulama.paketten(paket)
        when {
            u != null -> {
                if (calisiyor && u != aktifUygulama) durdur(DurmaNedeni.EKRANDAN_CIKILDI)
                if (u != aktifUygulama) {
                    aktifUygulama = u
                    panel.yenile()
                }
                panel.goster()
            }
            paket == packageName -> Unit
            else -> {
                if (calisiyor) durdur(DurmaNedeni.EKRANDAN_CIKILDI)
                panel.gizle()
            }
        }
    }

    /** Silme ve gezinme yalnızca doğrulanmış uygulamada; ötekilerde önce tanı paketi. */
    private fun silmeKapaliysaUyar(): Boolean {
        if (aktifUygulama.silmeAcik) return false
        mesaj("${aktifUygulama.ad} için silme henüz kapalı. Önce ekranlarını \"Ekranı kaydet\" ile toplayıp Paket'i gönder; gerçek ekranlara göre açılacak.")
        return true
    }

    // ---- Ekranı okuma ----

    /**
     * Ekranı okur. Önbellek her okumada boşaltılmaz (0.1.7'de en büyük gecikme buydu): içerik
     * değişikliği olayları önbelleği zaten tazeler. Motor istediğinde ya da son boşaltmadan bu
     * yana 1 sn geçtiyse boşaltılır; böylece eski hâlin okunması (0.1.3 hatası) da önlenir.
     */
    private fun goruntu(taze: Boolean = true): UiDugum? {
        val bas = System.nanoTime()
        val simdi = System.currentTimeMillis()
        if (Build.VERSION.SDK_INT >= 33 && (taze || simdi - sonTemizleme > 1_000)) {
            try {
                clearCache()
                sonTemizleme = simdi
            } catch (e: Exception) {
                // eski hâliyle devam
            }
        }
        val ws = try {
            windows
        } catch (e: Exception) {
            emptyList()
        }
        val liste = ArrayList<AccessibilityNodeInfo>()
        val kokler = ArrayList<UiDugum>()
        // Alttaki pencere önce, üstteki (ör. onay penceresi) en sonda.
        for (w in ws.sortedBy { it.layer }) {
            val kok = w.root ?: continue
            if (Build.VERSION.SDK_INT < 33) kok.refresh()
            if (kok.packageName?.toString() !in aktifUygulama.paketler) continue
            cevir(kok, 0, liste)?.let { kokler.add(it) }
        }
        okumaSayisi++
        sonOkumaMs = (System.nanoTime() - bas) / 1_000_000
        okumaToplamMs += sonOkumaMs
        if (kokler.isEmpty()) return null
        dugumler = liste
        return UiDugum(no = -1, cocuklar = kokler)
    }

    private fun cevir(n: AccessibilityNodeInfo, derinlik: Int, liste: MutableList<AccessibilityNodeInfo>): UiDugum? {
        if (liste.size >= EN_FAZLA_DUGUM || derinlik > 80) return null
        val no = liste.size
        liste.add(n)
        val r = Rect()
        n.getBoundsInScreen(r)
        val cocuklar = ArrayList<UiDugum>()
        // Ekran dışına itilmiş sayfalar (ör. arkadaki ana akış) eksi genişlikle gelir; içine inmeyiz.
        val ekranDisi = derinlik > 0 && (r.right < r.left || r.bottom < r.top)
        if (!ekranDisi) for (i in 0 until n.childCount) {
            val c = n.getChild(i) ?: continue
            cevir(c, derinlik + 1, liste)?.let { cocuklar.add(it) }
        }
        return UiDugum(
            no = no,
            sinif = n.className?.toString(),
            metin = n.text?.toString(),
            aciklama = n.contentDescription?.toString(),
            kimlik = n.viewIdResourceName,
            tiklanabilir = n.isClickable,
            kaydirilabilir = n.isScrollable,
            secili = n.isSelected,
            isaretlenebilir = n.isCheckable,
            isaretli = n.isChecked,
            etkin = n.isEnabled,
            gorunur = n.isVisibleToUser,
            sinir = Dikdortgen(r.left, r.top, r.right, r.bottom),
            cocuklar = cocuklar,
        )
    }

    // ---- Çalıştırma ----

    fun baslat(deneme: Boolean) {
        if (calisiyor) return
        if (silmeKapaliysaUyar()) return
        val ilerleme = kayit.ilerleme()
        if (!deneme && ilerleme.engelBekleniyor(System.currentTimeMillis())) {
            val bitis = SimpleDateFormat("d MMM HH:mm", Locale("tr")).format(Date(ilerleme.sonEngel + 24 * 3_600_000L))
            mesaj("Son işlem engelinden bu yana 24 saat geçmedi. Silme $bitis'te yeniden açılır. Deneme yapabilirsin; hiçbir şey silmez.")
            return
        }
        val kok = goruntu()
        if (kok == null) {
            mesaj("Instagram ekranı okunamadı.")
            return
        }
        val ekran = EkranAnalizi(kok, panel.bolge())
        val bulunan = ekran.turTahmini()
        if (bulunan == null) {
            // Başlık görünmüyor olabilir çünkü önde Instagram'ın işlem engeli penceresi var: o zaman engeli kaydet.
            val d = DurmaKarari.son(Adim.Dur(DurmaNedeni.YANLIS_EKRAN), ekran)
            if (d.neden == DurmaNedeni.ENGEL) {
                kayit.yaz(ilerleme.copy(sonEngel = System.currentTimeMillis()))
                mesaj(d.neden.mesaj)
            } else {
                mesaj(DurmaNedeni.YANLIS_EKRAN.mesaj)
            }
            return
        }
        // Gönderiler ekranında varsayılan arşivlemek; kalıcı silme yalnızca kullanıcı ayrıca onayladıysa.
        val tur = if (bulunan == Tur.GONDERI_ARSIV && kayit.kaliciSilme) Tur.GONDERI_SIL else bulunan
        if (!deneme && !tur.dogrulandi && !kayit.deneysel) {
            mesaj("${tur.trBaslik} ekranı telefonda henüz doğrulanmadı. Dene güvenle çalışır; silmek için Deleter uygulamasında \"Deneysel türlerde silmeye izin ver\"i aç.")
            return
        }
        val hiz = kayit.hiz
        val kalan = ilerleme.gunlukKalan(hiz, Kayit.bugun(), tur)
        calismaNo++
        oncekiFaz = null
        sonSecimOzeti = ""
        okumaSayisi = 0
        okumaToplamMs = 0L
        tazeIstendi = true
        profil = ZamanProfili()
        bekleBasi = 0L
        partiBas = System.currentTimeMillis()
        oncekiParti = 0
        oncekiSilinen = 0
        bekci = PencereBekcisi(INSTAGRAM, packageName)
        bekleyenAdim = null
        bekleyenKok = null
        motor = Motor(tur, deneme, hiz, kalan, partiBoyutu = kayit.parti, tiklamaIlk = kayit.tiklama, kaliciOnay = kayit.kaliciSilme) { adet ->
            kayit.yaz(kayit.ilerleme().ekle(tur, adet, Kayit.bugun()))
        }
        calisiyor = true
        mesaj(if (deneme) "Deneme: en fazla ${Motor.DENEME_HEDEF} ${tur.ad} seçip bırakacağım, hiçbir şey silinmeyecek." else "${tur.ad.replaceFirstChar { it.uppercase() }} silme başladı. Durdurmak için kırmızı düğmeye bas.")
        panel.yenile()
        ana.postDelayed(dongu, 150)
    }

    fun durdur(neden: DurmaNedeni = DurmaNedeni.KULLANICI) {
        if (!calisiyor) return
        if (gezgin != null) {
            gezginBitir(Adim.Dur(neden))
            return
        }
        bitir(Adim.Dur(neden))
    }

    // ---- V2.3: hedef ekrana kendiliğinden gitme ----

    private var gezgin: Gezgin? = null
    /** Git'in dokunuşları da üstteki pencerelere bakılarak yapılır (belirsizlikte dokunulmaz). */
    private var gezginKapisi = AdimKapisi(INSTAGRAM, "")

    /** Ayarlardaki hedef ekrana gider; yalnızca gezinme yazılarına dokunur, hiçbir şey silmez. */
    fun git() {
        if (calisiyor) return
        if (silmeKapaliysaUyar()) return
        val g = Gezgin(kayit.hedef)
        if (!g.destekleniyor) {
            mesaj("${kayit.hedef.ad} ekranına kendiliğinden gidilemiyor; elle aç.")
            return
        }
        calismaNo++
        gezgin = g
        gezginKapisi = AdimKapisi(INSTAGRAM, packageName)
        calisiyor = true
        mesaj("${kayit.hedef.ad} ekranına gidiyorum. Durdurmak için kırmızı düğmeye bas.")
        panel.yenile()
        ana.postDelayed(dongu, 150)
    }

    private fun gezginAdimi(g: Gezgin) {
        val kok = goruntu(true)
        if (kok == null) {
            gezginBitir(Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI))
            return
        }
        val a = gezginKapisi.adim(kok, pencereBilgileri()) { g.adim(EkranAnalizi(kok, panel.bolge())) }
        when (a) {
            is Adim.Dur -> gezginBitir(a)
            else -> {
                uygula(a)
                ana.postDelayed(dongu, a.sonraBekle.coerceAtLeast(150))
            }
        }
    }

    private fun gezginBitir(d0: Adim.Dur) {
        // Durma anında ekranda işlem engeli varsa neden ENGEL olur (bkz. bitir).
        val d = DurmaKarari.son(d0, durmaEkrani())
        gezgin = null
        calisiyor = false
        ana.removeCallbacks(dongu)
        // Git sırasında işlem engeli görülürse de 24 saat beklemesi başlar (Sil o süre kapalı).
        if (d.neden == DurmaNedeni.ENGEL) kayit.yaz(kayit.ilerleme().durdu(d.neden, System.currentTimeMillis()))
        mesaj(buildString {
            append(d.neden.mesaj)
            if (d.ayrinti.isNotBlank()) append('\n').append(d.ayrinti)
        })
        panel.yenile()
    }

    /** Motorun son adımı ekranın baştan okunmasını istedi mi. */
    private var tazeIstendi = true
    /** Üstteki pencereler belirsiz olduğu için henüz uygulanmamış adım; yeniden okununca yeniden denenir. */
    private var bekleyenAdim: Adim? = null
    /** Bekletilen adımın üretildiği ekran; adım uygulanmadan önce taze okunan ekranla karşılaştırılır. */
    private var bekleyenKok: UiDugum? = null
    /** Motorun son okuduğu ekran. */
    private var sonKok: UiDugum? = null
    private var bekci = PencereBekcisi(INSTAGRAM, "")

    private fun adimAt() {
        gezgin?.let {
            if (calisiyor) gezginAdimi(it)
            return
        }
        val m = motor ?: return
        if (!calisiyor) return
        val basla = System.currentTimeMillis()
        if (bekleBasi > 0) {
            profil.ekle(bekleAsama, basla - bekleBasi)
            if (bekleAsama == Asama.DINLENME) partiBas = basla
            bekleBasi = 0L
        }
        val bekleyen = bekleyenAdim
        val eskiKok = bekleyenKok
        bekleyenAdim = null
        bekleyenKok = null
        val adim: Adim = if (bekleyen != null && eskiKok != null) {
            // Motor yeniden çağrılmaz; Instagram ekranı taze okunur, adım ancak ekran hiç değişmediyse uygulanır.
            val kok = goruntu(true)
            profil.ekle(Asama.OKUMA, sonOkumaMs)
            val taze = kok?.let { BekleyenAdim.yenile(eskiKok, it, bekleyen) }
            if (taze == null) {
                bitir(Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI, "Beklerken Instagram ekranı değişti; dokunmadan durdum."))
                return
            }
            sonKok = kok
            taze
        } else {
            val a = motorAdimi(m) ?: return
            if (a is Adim.Dur) {
                bitir(a)
                return
            }
            tazeIstendi = a is Adim.Bekle && a.tazeOku
            a
        }
        adimUygula(m, adim)
    }

    /** Ekranı okuyup motordan sıradaki adımı alır; ekran okunamazsa durur ve null döner. */
    private fun motorAdimi(m: Motor): Adim? {
        val kok = goruntu(tazeIstendi)
        profil.ekle(Asama.OKUMA, sonOkumaMs)
        if (kok == null) {
            bitir(Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI))
            return null
        }
        sonKok = kok
        val adim = try {
            m.adim(EkranAnalizi(kok, panel.bolge()))
        } catch (t: Throwable) {
            Adim.Dur(DurmaNedeni.ARAYUZ_TANINMADI, t.javaClass.simpleName + ": " + (t.message ?: ""))
        }
        secimSuresiniIzle(m)
        if (m.partiSayisi > oncekiParti) {
            profil.partiBitti(m.silinen - oncekiSilinen, System.currentTimeMillis() - partiBas)
            oncekiParti = m.partiSayisi
            oncekiSilinen = m.silinen
        }
        return adim
    }

    private fun adimUygula(m: Motor, adim: Adim) {
        val bekle = adim.sonraBekle.coerceAtLeast(30)
        val metin = buildString {
            if (m.deneme) append("Deneme sürüyor…") else append("Silinen: ${m.silinen} ${m.tur.ad}, parti ${m.partiSayisi}")
            if (m.faz == Motor.Faz.SECILIYOR) append("\nSeçili: ${m.secilen}")
            if (sonSecimOzeti.isNotEmpty()) append('\n').append(sonSecimOzeti)
            // Dinlenme 1 sn'lik okuma parçalarına bölünür; yazı kalan toplam süreyi gösterir.
            val toplamBekle = bekle + m.beklemeKalanMs
            if (toplamBekle >= 5_000) append("\nInstagram'ı yormamak için ${toplamBekle / 1000} sn bekliyorum.")
            if (toplamBekle >= 5_000 && m.uyum.dinlenme > 1.0) append(" Instagram yavaş yanıt verdiği için bekleme uzatıldı.")
        }
        mesaj(metin)
        val no = calismaNo
        val asama = m.sonAsama
        val devam: () -> Unit = {
            if (calisiyor && calismaNo == no) {
                bekleBasi = System.currentTimeMillis()
                bekleAsama = asama
                ana.postDelayed(dongu, bekle)
            }
        }
        // Gelen arama, bildirim ya da sohbet balonu Instagram'ın üstündeyse dokunuş ya da kaydırma ona gidebilir.
        // Emin olunamıyorsa dokunulmaz: aynı adım kısa süre sonra yeniden denenir, sürerse durulur.
        val adim2: Adim = when (val k = bekci.denetle(pencereBilgileri(), adim)) {
            is PencereSonucu.Uygula -> k.adim
            is PencereSonucu.Dur -> {
                bitir(Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI, k.ayrinti))
                return
            }
            is PencereSonucu.Bekle -> {
                bekleyenAdim = adim
                bekleyenKok = sonKok
                val no2 = calismaNo
                ana.postDelayed({ if (calisiyor && calismaNo == no2) adimAt() }, k.ms)
                return
            }
        }
        when (adim2) {
            is Adim.Coklu -> cokluUygula(adim2, no, devam)
            is Adim.Kaydir -> kaydirAdimi(adim2, no, devam)
            else -> {
                uygula(adim2)
                devam()
            }
        }
    }

    /**
     * Ekrandaki pencereler: türü, katmanı, paket adı (içeriği okunamıyorsa null) ve alanı.
     * Pencereler hiç okunamazsa null (bkz. [PencereBekcisi]).
     */
    private fun pencereBilgileri(): List<PencereBilgisi>? = try {
        windows.map { w ->
            val tur = when (w.type) {
                AccessibilityWindowInfo.TYPE_APPLICATION -> PencereTuru.UYGULAMA
                AccessibilityWindowInfo.TYPE_SYSTEM -> PencereTuru.SISTEM
                AccessibilityWindowInfo.TYPE_INPUT_METHOD -> PencereTuru.KLAVYE
                AccessibilityWindowInfo.TYPE_ACCESSIBILITY_OVERLAY -> PencereTuru.ERISILEBILIRLIK
                AccessibilityWindowInfo.TYPE_SPLIT_SCREEN_DIVIDER -> PencereTuru.BOLME
                else -> PencereTuru.DIGER
            }
            val paket = try { w.root?.packageName?.toString() } catch (e: Exception) { null }
            val r = Rect()
            w.getBoundsInScreen(r)
            PencereBilgisi(tur, w.layer, paket, Dikdortgen(r.left, r.top, r.right, r.bottom))
        }
    } catch (e: Exception) {
        null
    }

    private fun secimSuresiniIzle(m: Motor) {
        val faz = m.faz
        val simdi = System.currentTimeMillis()
        if (faz == Motor.Faz.SECILIYOR && oncekiFaz != Motor.Faz.SECILIYOR) secimBaslangic = simdi
        if (oncekiFaz == Motor.Faz.SECILIYOR && faz != Motor.Faz.SECILIYOR && m.secilen > 0) {
            val sn = (simdi - secimBaslangic) / 100 / 10.0
            sonSecimOzeti = "Son parti: ${m.secilen} öğe $sn sn'de seçildi" + if (m.secimSiniriGoruldu) " (Instagram'ın seçim sınırı)" else ""
        }
        oncekiFaz = faz
    }

    /**
     * Ekrandaki karelere aynı anda dokunur:
     * - tıklama modunda hepsine art arda ACTION_CLICK gönderilir, hiçbir olay beklenmez;
     * - tıklama işe yaramayanlar (ya da parmak modunda hepsi) tek bir çok-parmaklı harekette,
     *   aralarında birkaç ms olan dokunuşlar olarak gönderilir;
     * - ardından istenmişse liste aynı adımda kaydırılır.
     */
    private fun cokluUygula(c: Adim.Coklu, no: Int, bitince: () -> Unit) {
        val t0 = System.currentTimeMillis()
        val parmakla = ArrayList<Adim.Dokun>()
        for (d in c.dokunuslar) {
            val n = dugumler.getOrNull(d.no)
            val tiklandi = d.tikla && n != null && n.isClickable && try {
                n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            } catch (e: Exception) {
                false
            }
            if (!tiklandi) parmakla.add(d)
        }
        val sonra: () -> Unit = {
            profil.ekle(Asama.DOKUNUS, System.currentTimeMillis() - t0)
            val k = c.kaydir
            if (k != null && calisiyor && calismaNo == no) parmakKaydir(k.sinir, no, bitince) else bitince()
        }
        topluDokun(parmakla, 0, no, sonra)
    }

    /** Dokunuşları en fazla [GestureDescription.getMaxStrokeCount] parmaklık hareketler hâlinde gönderir. */
    private fun topluDokun(liste: List<Adim.Dokun>, bas: Int, no: Int, bitince: () -> Unit) {
        if (!calisiyor || calismaNo != no) return
        val bolge = panel.bolge()
        val enFazla = GestureDescription.getMaxStrokeCount().coerceIn(1, 20)
        val enUzun = GestureDescription.getMaxGestureDuration()
        val b = GestureDescription.Builder()
        var adet = 0
        var t = 0L
        var i = bas
        while (i < liste.size && adet < enFazla) {
            val d = liste[i]
            i++
            if (bolge != null && bolge.icerir(d.x, d.y)) continue
            if (t + DOKUNUS_MS > enUzun) {
                i--
                break
            }
            val yol = Path().apply { moveTo(d.x.toFloat(), d.y.toFloat()) }
            b.addStroke(GestureDescription.StrokeDescription(yol, t, DOKUNUS_MS))
            adet++
            t += maxOf(DOKUNUS_MS + 2, d.sonraBekle)
        }
        val sonraki: () -> Unit = { if (i < liste.size) topluDokun(liste, i, no, bitince) else bitince() }
        if (adet == 0) {
            sonraki()
            return
        }
        hareketGonder(b.build(), sonraki)
    }

    /** Hareketi gönderir; bitince (ya da iptal olunca) [bitince] ana iş parçacığında çalışır. */
    private fun hareketGonder(h: GestureDescription, bitince: () -> Unit) {
        var bitti = false
        val bir: () -> Unit = {
            if (!bitti) {
                bitti = true
                bitince()
            }
        }
        val geriBildirim = object : AccessibilityService.GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) = bir()
            override fun onCancelled(gestureDescription: GestureDescription?) = bir()
        }
        if (!dispatchGesture(h, geriBildirim, ana)) bir()
    }

    private fun kaydirAdimi(k: Adim.Kaydir, no: Int, bitince: () -> Unit) {
        val kaydi = try {
            dugumler.getOrNull(k.no)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true
        } catch (e: Exception) {
            false
        }
        if (kaydi) bitince() else parmakKaydir(k.sinir, no, bitince)
    }

    /**
     * Liste kendisi kaydırılamıyorsa (Instagram 459 ızgarası) parmakla hızlı ve uzun bir kaydırma.
     * Sonda parmak kısa süre bekletilir ki liste savrulmasın ve okunan kareler yerinde kalsın.
     */
    private fun parmakKaydir(s: Dikdortgen, no: Int, bitti: () -> Unit) {
        val t0 = System.currentTimeMillis()
        val bitince: () -> Unit = {
            profil.ekle(Asama.KAYDIRMA, System.currentTimeMillis() - t0)
            bitti()
        }
        if (s.gen <= 0 || s.yuk <= 0) {
            bitince()
            return
        }
        val x = s.sol + s.gen * 0.7f
        val y1 = s.ust + s.yuk * 0.9f
        val y2 = s.ust + s.yuk * 0.08f
        val yol = Path().apply {
            moveTo(x, y1)
            lineTo(x, y2)
        }
        val surukle = GestureDescription.StrokeDescription(yol, 0L, KAYDIRMA_MS, true)
        hareketGonder(GestureDescription.Builder().addStroke(surukle).build()) {
            if (!calisiyor || calismaNo != no) return@hareketGonder
            val bekle = try {
                surukle.continueStroke(Path().apply { moveTo(x, y2) }, 0L, TUTMA_MS, false)
            } catch (e: Exception) {
                null
            }
            if (bekle == null) bitince() else hareketGonder(GestureDescription.Builder().addStroke(bekle).build(), bitince)
        }
    }

    private fun uygula(a: Adim) {
        when (a) {
            is Adim.Dokun -> {
                val n = dugumler.getOrNull(a.no)
                val tiklandi = a.tikla && n != null && n.isClickable && try {
                    n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                } catch (e: Exception) {
                    false
                }
                if (!tiklandi) dokun(a.x, a.y)
            }
            is Adim.Geri -> performGlobalAction(GLOBAL_ACTION_BACK)
            is Adim.Coklu, is Adim.Kaydir, is Adim.Bekle, is Adim.Dur -> Unit
        }
    }

    private fun dokun(x: Int, y: Int) {
        val bolge = panel.bolge()
        if (bolge != null && bolge.icerir(x, y)) return
        val yol = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        dispatchGesture(
            GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(yol, 0L, 30L)).build(),
            null,
            null,
        )
    }

    /**
     * Durma anında Instagram ekranını yalnızca okur (dokunmaz). Okunamazsa ya da servis kapanırken bir hata
     * olursa null döner; o zaman durma nedeni değişmez.
     */
    private fun durmaEkrani(): EkranAnalizi? = try {
        goruntu(true)?.let { EkranAnalizi(it, if (::panel.isInitialized) panel.bolge() else null) }
    } catch (t: Throwable) {
        null
    }

    private fun bitir(d0: Adim.Dur) {
        // Durma anında ekranda işlem engeli varsa neden ENGEL olur ve 24 saat beklemesi başlar.
        val d = DurmaKarari.son(d0, durmaEkrani())
        val m = motor
        calisiyor = false
        bekleyenAdim = null
        bekleyenKok = null
        ana.removeCallbacks(dongu)
        if (bekleBasi > 0) profil.ekle(bekleAsama, System.currentTimeMillis() - bekleBasi)
        bekleBasi = 0L
        if (!profil.bos()) {
            kayit.sonProfil = profil.rapor() + (m?.let { "\nUyarlanır bekleme: ${it.uyum}" } ?: "")
        }
        val metin = buildString {
            append(d.neden.mesaj)
            if (d.ayrinti.isNotBlank() && d.neden != DurmaNedeni.DENEME_TAMAM) append('\n').append(d.ayrinti)
            if (m != null && m.deneme) append('\n').append(m.rapor.ozet(m.tur))
            if (sonSecimOzeti.isNotEmpty()) append('\n').append(sonSecimOzeti)
            if (m != null && !m.deneme) append("\nBu oturumda ${m.silinen} ${m.tur.ad} silindi.")
            for ((i, pr) in profil.partiler.withIndex().toList().takeLast(3)) {
                append("\nParti ${i + 1}: ${pr.first} öğe ${ZamanProfili.sn(pr.second)} sn (dinlenme hariç)")
            }
            if (okumaSayisi > 0) append("\nEkran okuma: $okumaSayisi kez, ortalama ${okumaToplamMs / okumaSayisi} ms")
            if (!profil.bos()) append("\nAyrıntılı süre dökümü Tanı raporunda.")
        }
        // Kareler tıklamayla seçilmiyorsa bir dahaki sefer doğrudan parmakla başla.
        if (m != null && (m.secilen > 0 || m.silinen > 0)) kayit.tiklama = m.tiklamaModu
        var i = kayit.ilerleme()
        i = i.durdu(d.neden, System.currentTimeMillis())
        if (kayit.hatirlat && m != null && !m.deneme) {
            Hatirlatma.zaman(d.neden, System.currentTimeMillis(), i.sonEngel)?.let { z ->
                HatirlatmaAlici.kur(this, z, Hatirlatma.metin(d.neden))
            }
        }
        kayit.yaz(i.copy(sonDurum = metin))
        if (m != null && m.deneme) kayit.sonDeneme = metin
        motor = null
        mesaj(metin)
        panel.yenile()
    }

    private fun mesaj(metin: String) {
        durumMetni = metin
        val sayac = motor?.let { if (it.deneme) "■\nD" else "■\n${it.silinen}" } ?: "■"
        if (::panel.isInitialized) panel.durumGuncelle(metin, sayac)
    }

    // ---- Tanı ----

    private fun surum(u: Uygulama): String? = u.paketler.firstNotNullOfOrNull { p ->
        try {
            packageManager.getPackageInfo(p, 0).versionName
        } catch (e: Exception) {
            null
        }
    }

    private fun simdi(): String = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())

    private fun raporBasi(baslik: String): String = buildString {
        append(baslik).append('\n')
        append("Deleter: ").append(BuildConfig.VERSION_NAME).append('\n')
        append("Telefon: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
            .append(", Android ").append(Build.VERSION.RELEASE).append('\n')
        for (u in Uygulama.values()) surum(u)?.let { append(u.ad).append(": ").append(it).append('\n') }
        append("Tarih: ").append(simdi()).append('\n')
    }

    /**
     * V1.1 "Ekranı kaydet": ekranı yalnızca OKUR ve maskeli dökümünü pakete ekler.
     * Hiçbir dokunuş, kaydırma ya da erişilebilirlik eylemi yapılmaz; motor çalışmaz.
     */
    fun ekraniKaydet() {
        if (calisiyor) {
            mesaj("Silme sürerken ekran kaydedilmez. Önce durdur.")
            return
        }
        val kok = goruntu()
        if (kok == null) {
            mesaj("Instagram ekranı okunamadı.")
            return
        }
        val k = paket.ekle(kok, simdi(), panel.bolge(), aktifUygulama)
        mesaj("Ekran ${k.sira} kaydedildi: ${k.tur.ad}.\nPakette ${paket.kayitlar.size} ekran var. Sıradaki ekranı aç ve yine kaydet; bitince Paket'e bas.")
        panel.yenile()
    }

    /** Toplanan ekranları tek dosya olarak paylaşır. */
    fun paketiGonder() {
        if (paket.bos) {
            mesaj("Paket boş. Önce bir ekran açıp \"Ekranı kaydet\"e bas.")
            return
        }
        val metin = paket.metin(raporBasi("Deleter tanı paketi"))
        val klasor = File(filesDir, PaketSaglayici.KLASOR).apply { mkdirs() }
        val dosya = File(klasor, PaketSaglayici.DOSYA)
        try {
            dosya.writeText(metin)
        } catch (e: Exception) {
            mesaj("Paket yazılamadı: ${e.message}")
            return
        }
        val uri = PaketSaglayici.uri(this)
        val gonder = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Deleter tanı paketi")
            putExtra(Intent.EXTRA_TEXT, "Deleter tanı paketi: ${paket.kayitlar.size} ekran (${paket.turler()}). Dosya ekte; kullanıcı adları ve yorumlar gizli.")
            putExtra(Intent.EXTRA_STREAM, uri)
            clipData = ClipData.newRawUri(PaketSaglayici.DOSYA, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(
                Intent.createChooser(gonder, "Tanı paketini paylaş")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION),
            )
            mesaj("Tanı paketi hazır: ${paket.kayitlar.size} ekran. Göndermeyi bitirince paketi silmek için Paket'e basılı tut.")
        } catch (e: Exception) {
            mesaj("Paylaşma penceresi açılamadı: ${e.message}")
        }
    }

    fun paketiSil() {
        paket.temizle()
        File(File(filesDir, PaketSaglayici.KLASOR), PaketSaglayici.DOSYA).delete()
        mesaj("Tanı paketi silindi.")
        panel.yenile()
    }

    /** Ekranın maskeli yapısını paylaşma penceresiyle gönderir; hata ayıklamak için. */
    fun tani() {
        val kok = goruntu()
        if (kok == null) {
            mesaj("Instagram ekranı okunamadı.")
            return
        }
        val metin = buildString {
            append(raporBasi("Deleter tanı raporu"))
            append("Son durum: ").append(Tani.paketGizle(durumMetni).replace('\n', ' ')).append('\n')
            append("Dokunuş: ").append(if (kayit.tiklama) "tıklama" else "parmak").append('\n')
            val sp = kayit.sonProfil
            if (sp.isNotEmpty()) append("Son çalışma\n").append(sp).append('\n')
            if (okumaSayisi > 0) append("Ekran okuma: ").append(okumaSayisi).append(" kez, ortalama ").append(okumaToplamMs / okumaSayisi).append(" ms\n")
            append('\n')
            append(Tani.ozet(EkranAnalizi(kok, panel.bolge())))
            append('\n')
            append(Tani.dokum(kok))
        }
        val kisa = if (metin.length > 150_000) metin.take(150_000) + "\n… (kesildi)" else metin
        val gonder = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Deleter tanı raporu")
            putExtra(Intent.EXTRA_TEXT, kisa)
        }
        try {
            startActivity(Intent.createChooser(gonder, "Tanı raporunu paylaş").addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            mesaj("Tanı raporu hazır. Kullanıcı adları ve yorum metinleri gizlendi.")
        } catch (e: Exception) {
            mesaj("Paylaşma penceresi açılamadı: ${e.message}")
        }
    }
}
