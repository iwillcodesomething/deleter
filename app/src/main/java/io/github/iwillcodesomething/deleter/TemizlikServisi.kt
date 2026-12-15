package io.github.iwillcodesomething.deleter

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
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
import deleter.motor.Dikdortgen
import deleter.motor.DurmaNedeni
import deleter.motor.EkranAnalizi
import deleter.motor.Motor
import deleter.motor.Tani
import deleter.motor.UiDugum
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

    private fun ondekiUygulamayiKontrolEt() {
        val paket = ondekiUygulama() ?: return
        when (paket) {
            INSTAGRAM -> panel.goster()
            packageName -> Unit
            else -> {
                if (calisiyor) durdur(DurmaNedeni.EKRANDAN_CIKILDI)
                panel.gizle()
            }
        }
    }

    // ---- Ekranı okuma ----

    private fun goruntu(): UiDugum? {
        // Her okumada önbelleği boşalt: ekranın son hâli okunsun.
        if (Build.VERSION.SDK_INT >= 33) {
            try {
                clearCache()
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
            if (kok.packageName?.toString() != INSTAGRAM) continue
            cevir(kok, 0, liste)?.let { kokler.add(it) }
        }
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
        for (i in 0 until n.childCount) {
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
        val ilerleme = kayit.ilerleme()
        if (!deneme && ilerleme.engelBekleniyor(System.currentTimeMillis())) {
            mesaj("Son işlem engelinden bu yana 24 saat geçmedi. Beklemen önerilir. Yine de başlamak istersen Deleter uygulamasından \"Engel uyarısını kaldır\"a bas.")
            return
        }
        val kok = goruntu()
        if (kok == null) {
            mesaj("Instagram ekranı okunamadı.")
            return
        }
        val tur = EkranAnalizi(kok, panel.bolge()).turTahmini()
        if (tur == null) {
            mesaj(DurmaNedeni.YANLIS_EKRAN.mesaj)
            return
        }
        val hiz = kayit.hiz
        val kalan = ilerleme.gunlukKalan(hiz, Kayit.bugun())
        motor = Motor(tur, deneme, hiz, kalan) { adet ->
            kayit.yaz(kayit.ilerleme().ekle(tur, adet, Kayit.bugun()))
        }
        calisiyor = true
        mesaj(if (deneme) "Deneme: birkaç ${tur.ad} seçip bırakacağım, hiçbir şey silinmeyecek." else "${tur.ad.replaceFirstChar { it.uppercase() }} silme başladı. Durdurmak için kırmızı düğmeye bas.")
        panel.yenile()
        ana.postDelayed(dongu, 400)
    }

    fun durdur(neden: DurmaNedeni = DurmaNedeni.KULLANICI) {
        if (!calisiyor) return
        bitir(Adim.Dur(neden))
    }

    private fun adimAt() {
        val m = motor ?: return
        if (!calisiyor) return
        val kok = goruntu()
        if (kok == null) {
            bitir(Adim.Dur(DurmaNedeni.EKRANDAN_CIKILDI))
            return
        }
        val adim = try {
            m.adim(EkranAnalizi(kok, panel.bolge()))
        } catch (t: Throwable) {
            Adim.Dur(DurmaNedeni.ARAYUZ_TANINMADI, t.javaClass.simpleName + ": " + (t.message ?: ""))
        }
        if (adim is Adim.Dur) {
            bitir(adim)
            return
        }
        uygula(adim)
        val bekle = adim.sonraBekle.coerceAtLeast(150)
        val metin = buildString {
            if (m.deneme) append("Deneme sürüyor…") else append("Silinen: ${m.silinen} ${m.tur.ad}, parti ${m.partiSayisi}")
            if (bekle >= 5_000) append("\nInstagram'ı yormamak için ${bekle / 1000} sn bekliyorum.")
        }
        mesaj(metin)
        ana.postDelayed(dongu, bekle)
    }

    private fun uygula(a: Adim) {
        when (a) {
            is Adim.Dokun -> {
                val n = dugumler.getOrNull(a.no)
                val tiklandi = a.tikla && n != null && n.isClickable && n.performAction(AccessibilityNodeInfo.ACTION_CLICK)
                if (!tiklandi) dokun(a.x, a.y)
            }
            is Adim.Kaydir -> {
                val kaydi = dugumler.getOrNull(a.no)?.performAction(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD) == true
                if (!kaydi) kaydir(a.sinir)
            }
            is Adim.Geri -> performGlobalAction(GLOBAL_ACTION_BACK)
            is Adim.Bekle, is Adim.Dur -> Unit
        }
    }

    /** Liste kendisi kaydırılamıyorsa (Instagram 459 ızgarası) parmakla yukarı kaydır. */
    private fun kaydir(s: Dikdortgen) {
        if (s.gen <= 0 || s.yuk <= 0) return
        val x = (s.sol + s.gen * 0.7f)
        val yol = Path().apply {
            moveTo(x, s.ust + s.yuk * 0.8f)
            lineTo(x, s.ust + s.yuk * 0.3f)
        }
        val hareket = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(yol, 0L, 450L))
            .build()
        dispatchGesture(hareket, null, null)
    }

    private fun dokun(x: Int, y: Int) {
        val bolge = panel.bolge()
        if (bolge != null && bolge.icerir(x, y)) return
        val yol = Path().apply { moveTo(x.toFloat(), y.toFloat()) }
        val hareket = GestureDescription.Builder()
            .addStroke(GestureDescription.StrokeDescription(yol, 0L, 60L))
            .build()
        dispatchGesture(hareket, null, null)
    }

    private fun bitir(d: Adim.Dur) {
        val m = motor
        calisiyor = false
        ana.removeCallbacks(dongu)
        val metin = buildString {
            append(d.neden.mesaj)
            if (d.ayrinti.isNotBlank() && d.neden != DurmaNedeni.DENEME_TAMAM) append('\n').append(d.ayrinti)
            if (m != null && m.deneme) append('\n').append(m.rapor.ozet(m.tur))
            if (m != null && !m.deneme) append("\nBu oturumda ${m.silinen} ${m.tur.ad} silindi.")
        }
        var i = kayit.ilerleme()
        if (d.neden == DurmaNedeni.ENGEL) i = i.copy(sonEngel = System.currentTimeMillis())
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

    /** Ekranın maskeli yapısını paylaşma penceresiyle gönderir; hata ayıklamak için. */
    fun tani() {
        val kok = goruntu()
        if (kok == null) {
            mesaj("Instagram ekranı okunamadı.")
            return
        }
        val igSurumu = try {
            packageManager.getPackageInfo(INSTAGRAM, 0).versionName ?: "?"
        } catch (e: Exception) {
            "?"
        }
        val tarih = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val metin = buildString {
            append("Deleter tanı raporu\n")
            append("Deleter: ").append(BuildConfig.VERSION_NAME).append('\n')
            append("Telefon: ").append(Build.MANUFACTURER).append(' ').append(Build.MODEL)
                .append(", Android ").append(Build.VERSION.RELEASE).append('\n')
            append("Instagram: ").append(igSurumu).append('\n')
            append("Tarih: ").append(tarih).append('\n')
            append("Son durum: ").append(durumMetni.replace('\n', ' ')).append("\n\n")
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
