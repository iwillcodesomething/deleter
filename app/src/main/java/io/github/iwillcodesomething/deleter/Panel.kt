package io.github.iwillcodesomething.deleter

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView
import deleter.motor.Dikdortgen

/**
 * Instagram'ın üstünde duran küçük Deleter paneli.
 * Çalışırken yalnızca yuvarlak bir "durdur" düğmesine dönüşür; motor bu düğmenin altına dokunmaz.
 */
class Panel(private val servis: TemizlikServisi) {
    private val wm = servis.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val yogunluk = servis.resources.displayMetrics.density
    private fun dp(v: Int): Int = (v * yogunluk).toInt()

    private var gorunum: View? = null
    private var durumYazi: TextView? = null
    private var sayacYazi: TextView? = null
    private var silOnayZamani = 0L
    private var kucuk = false

    val gorunuyor: Boolean get() = gorunum != null

    fun goster() {
        if (gorunum != null) return
        val v = if (servis.calisiyor) calisiyorGorunumu() else if (kucuk) kucukGorunum() else buyukGorunum()
        val p = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT,
        )
        p.gravity = Gravity.TOP or Gravity.START
        p.x = 0
        p.y = (servis.resources.displayMetrics.heightPixels * 0.55).toInt()
        try {
            wm.addView(v, p)
            gorunum = v
        } catch (e: Exception) {
            gorunum = null
        }
    }

    fun gizle() {
        val v = gorunum ?: return
        try {
            wm.removeView(v)
        } catch (e: Exception) {
            // zaten kaldırılmış
        }
        gorunum = null
        durumYazi = null
        sayacYazi = null
    }

    /** Görünümü güncel duruma göre yeniden kurar. */
    fun yenile() {
        if (gorunum == null) return
        gizle()
        goster()
    }

    fun durumGuncelle(metin: String, sayac: String) {
        durumYazi?.text = metin
        sayacYazi?.text = sayac
    }

    /** Panelin ekrandaki yeri: motor buraya düşen öğelere dokunmaz. */
    fun bolge(): Dikdortgen? {
        val v = gorunum ?: return null
        if (v.width == 0) return null
        val konum = IntArray(2)
        v.getLocationOnScreen(konum)
        val pay = dp(6)
        return Dikdortgen(konum[0] - pay, konum[1] - pay, konum[0] + v.width + pay, konum[1] + v.height + pay)
    }

    private fun zemin(renk: Int, yaricap: Int): GradientDrawable = GradientDrawable().apply {
        setColor(renk)
        cornerRadius = yaricap.toFloat()
    }

    private fun dugme(yazi: String, renk: Int, tik: () -> Unit): TextView = TextView(servis).apply {
        text = yazi
        setTextColor(Color.WHITE)
        textSize = 14f
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        background = zemin(renk, dp(10))
        setPadding(dp(10), dp(8), dp(10), dp(8))
        setOnClickListener { tik() }
    }

    private fun satir(vararg dugmeler: View): LinearLayout = LinearLayout(servis).apply {
        orientation = LinearLayout.HORIZONTAL
        for ((i, d) in dugmeler.withIndex()) {
            val lp = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            if (i > 0) lp.marginStart = dp(6)
            lp.topMargin = dp(6)
            addView(d, lp)
        }
    }

    private fun buyukGorunum(): View {
        val kok = LinearLayout(servis).apply {
            orientation = LinearLayout.VERTICAL
            background = zemin(0xEE1E1B2E.toInt(), dp(16))
            setPadding(dp(12), dp(10), dp(12), dp(12))
        }
        val baslik = TextView(servis).apply {
            text = if (servis.aktifUygulama == deleter.motor.Uygulama.INSTAGRAM) "Deleter" else "Deleter · ${servis.aktifUygulama.ad}"
            setTextColor(Color.WHITE)
            textSize = 16f
            setTypeface(typeface, Typeface.BOLD)
        }
        val durum = TextView(servis).apply {
            text = servis.durumMetni
            setTextColor(0xFFDDDDEE.toInt())
            textSize = 13f
            maxLines = 12
        }
        durumYazi = durum
        kok.addView(baslik)
        kok.addView(durum, LinearLayout.LayoutParams(dp(230), LinearLayout.LayoutParams.WRAP_CONTENT))
        kok.addView(
            satir(
                dugme("Dene", 0xFF3A6FD8.toInt()) { servis.baslat(deneme = true) },
                dugme("Sil", 0xFFD8344F.toInt()) { silBasildi() },
            ),
        )
        kok.addView(
            satir(
                dugme("Ekranı kaydet", 0xFF2F8F6A.toInt()) { servis.ekraniKaydet() },
                dugme("Paket (${servis.paketSayisi})", 0xFF2F8F6A.toInt()) { servis.paketiGonder() }.apply {
                    setOnLongClickListener {
                        servis.paketiSil()
                        true
                    }
                },
            ),
        )
        kok.addView(
            satir(
                dugme("Git", 0xFF3A6FD8.toInt()) { servis.git() },
                dugme("Tanı", 0xFF555566.toInt()) { servis.tani() },
                dugme("Küçült", 0xFF555566.toInt()) {
                    kucuk = true
                    yenile()
                },
            ),
        )
        return kok
    }

    private fun silBasildi() {
        val simdi = SystemClock.elapsedRealtime()
        if (simdi - silOnayZamani < 5_000) {
            silOnayZamani = 0
            servis.baslat(deneme = false)
        } else {
            silOnayZamani = simdi
            durumYazi?.text = "Silinenler geri gelmez. Eminsen 5 saniye içinde Sil'e bir kez daha bas."
        }
    }

    private fun yuvarlak(yazi: String, renk: Int, tik: () -> Unit): TextView = TextView(servis).apply {
        text = yazi
        setTextColor(Color.WHITE)
        textSize = 12f
        setTypeface(typeface, Typeface.BOLD)
        gravity = Gravity.CENTER
        background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(renk)
        }
        layoutParams = LinearLayout.LayoutParams(dp(50), dp(50))
        minimumWidth = dp(50)
        minimumHeight = dp(50)
        setOnClickListener { tik() }
    }

    private fun kucukGorunum(): View {
        val v = yuvarlak("D", 0xEE1E1B2E.toInt()) {
            kucuk = false
            yenile()
        }
        return LinearLayout(servis).apply { addView(v, LinearLayout.LayoutParams(dp(50), dp(50))) }
    }

    private fun calisiyorGorunumu(): View {
        val v = yuvarlak("■\n0", 0xEED8344F.toInt()) { servis.durdur() }
        sayacYazi = v
        return LinearLayout(servis).apply { addView(v, LinearLayout.LayoutParams(dp(50), dp(50))) }
    }
}
