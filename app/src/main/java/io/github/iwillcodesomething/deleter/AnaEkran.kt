package io.github.iwillcodesomething.deleter

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Intent
import android.graphics.Typeface
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import deleter.motor.EkranTuru
import deleter.motor.HizAyari

/** Kurulum adımları, hız ayarı ve ilerleme sayaçları. Asıl iş Instagram'ın üstündeki panelden yapılır. */
class AnaEkran : Activity() {
    private lateinit var kayit: Kayit
    private lateinit var servisDurumu: TextView
    private lateinit var ilerlemeYazi: TextView
    private lateinit var denemeYazi: TextView
    private lateinit var engelYazi: TextView

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        kayit = Kayit(this)
        setContentView(kur())
    }

    override fun onResume() {
        super.onResume()
        yenile()
    }

    private fun baslik(t: String, boyut: Float = 18f): TextView = TextView(this).apply {
        text = t
        textSize = boyut
        setTypeface(typeface, Typeface.BOLD)
        setPadding(0, dp(14), 0, dp(4))
    }

    private fun yazi(t: String): TextView = TextView(this).apply {
        text = t
        textSize = 15f
        setPadding(0, dp(4), 0, dp(4))
    }

    private fun dugme(t: String, tik: () -> Unit): Button = Button(this).apply {
        text = t
        isAllCaps = false
        setOnClickListener { tik() }
    }

    private fun kur(): View {
        val kok = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(28))
        }
        kok.addView(baslik("Deleter", 26f))
        kok.addView(yazi("Instagram'daki beğenilerini ve yorumlarını, Instagram'ın kendi \"Hareketlerin\" ekranı üzerinden toplu siler. Şifre istemez, internete bağlanmaz, hiçbir yere veri göndermez."))
        kok.addView(yazi("⚠ Silinen beğeni ve yorumlar geri gelmez. Önce panelden \"Dene\" ile kontrol et."))

        kok.addView(baslik("Kurulum"))
        servisDurumu = yazi("")
        kok.addView(servisDurumu)
        kok.addView(yazi("1) Kısıtlı ayarlara izin ver: Uygulama bilgisi açılınca sağ üstteki ⋮ menüsünden \"Kısıtlı ayarlara izin ver\"e bas. Bu seçenek, 2. adımı bir kez denedikten sonra görünür."))
        kok.addView(dugme("Uygulama bilgisini aç") {
            ac(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        })
        kok.addView(yazi("2) Erişilebilirlikte Deleter'ı aç: Yüklü uygulamalar > Deleter temizleyici > Aç."))
        kok.addView(dugme("Erişilebilirlik ayarlarını aç") { ac(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        kok.addView(yazi("3) Instagram'da Profil > ☰ > Hareketlerin > Etkileşimler > Beğeniler (ya da Yorumlar) ekranını aç. Sol tarafta Deleter paneli çıkar: önce Dene, sonra Sil."))
        kok.addView(dugme("Instagram'ı aç") {
            val i = packageManager.getLaunchIntentForPackage(TemizlikServisi.INSTAGRAM)
            if (i != null) ac(i) else servisDurumu.text = "Instagram bu telefonda bulunamadı."
        })

        kok.addView(baslik("Hız"))
        kok.addView(yazi("Instagram toplu silmeye resmî bir sınır yayımlamıyor; çok hızlı silmek geçici işlem engeline yol açabiliyor. Engel görülürse Deleter kendiliğinden durur."))
        val grup = RadioGroup(this)
        for ((i, h) in HizAyari.HEPSI.withIndex()) {
            val r = RadioButton(this).apply {
                id = 1000 + i
                text = "${h.baslik}: partiler arası ${h.partiArasiMinMs / 1000}–${h.partiArasiMaxMs / 1000} sn, günde en fazla ${h.gunlukSinir}; takipten çıkma hesap başına ${h.takipArasiMinMs / 1000}–${h.takipArasiMaxMs / 1000} sn, günde en fazla ${h.takipGunluk}"
                isChecked = kayit.hiz == h
                setOnClickListener {
                    kayit.hiz = h
                    yenile()
                }
            }
            grup.addView(r)
        }
        kok.addView(grup)

        kok.addView(baslik("Parti boyu"))
        kok.addView(yazi("Bir seferde kaç öğe seçilip silinsin. Seçim hızlıdır; Instagram'ı yormamak için bekleme partiler arasındadır."))
        val partiGrubu = RadioGroup(this)
        for ((i, n) in HizAyari.PARTI_SECENEKLERI.withIndex()) {
            val r = RadioButton(this).apply {
                id = 2000 + i
                text = if (n == Int.MAX_VALUE) HizAyari.partiAdi(n) else "$n öğe"
                isChecked = kayit.parti == n
                setOnClickListener {
                    kayit.parti = n
                    yenile()
                }
            }
            partiGrubu.addView(r)
        }
        kok.addView(partiGrubu)

        kok.addView(baslik("Git"))
        kok.addView(yazi("Paneldeki \"Git\" düğmesi, Instagram'ın herhangi bir ekranından aşağıdaki ekrana kendiliğinden gider (Profil > ☰ > Hareketlerin > ...). Yalnızca menülere dokunur, hiçbir şey silmez. Takip edilenler elle açılır."))
        val hedefler = listOf(
            EkranTuru.BEGENILER, EkranTuru.YORUMLAR, EkranTuru.HIKAYE_YANITLARI, EkranTuru.DEGERLENDIRMELER,
            EkranTuru.CIKARTMA_YANITLARI, EkranTuru.ETIKETLER, EkranTuru.SON_ARAMALAR, EkranTuru.GONDERILER,
            EkranTuru.REELS, EkranTuru.KAYDEDILENLER,
        )
        val hedefGrubu = RadioGroup(this)
        for ((i, h) in hedefler.withIndex()) {
            hedefGrubu.addView(RadioButton(this).apply {
                id = 3000 + i
                text = h.ad
                isChecked = kayit.hedef == h
                setOnClickListener { kayit.hedef = h }
            })
        }
        kok.addView(hedefGrubu)

        kok.addView(baslik("Deneysel türler"))
        kok.addView(yazi("Hikâye yanıtları, değerlendirmeler, etiketler, çıkartma yanıtları, son aramalar, kaydedilenler ve takip edilenler ekranları telefonda henüz doğrulanmadı. Takipten çıkma hesaplar arasında bekler ve kendi düşük günlük sınırı vardır. Bu ekranlarda Dene her zaman çalışır ve hiçbir şey silmez. Sil yalnızca aşağıdaki kutu açıksa çalışır."))
        kok.addView(CheckBox(this).apply {
            text = "Deneysel türlerde silmeye izin ver"
            isChecked = kayit.deneysel
            setOnCheckedChangeListener { _, acik -> kayit.deneysel = acik }
        })

        kok.addView(baslik("Gönderiler"))
        kok.addView(yazi("Gönderiler (Hareketlerin > Fotoğraflar ve videolar > Gönderiler) varsayılan olarak ARŞİVLENİR: senden başkası göremez, istediğinde geri alırsın. Kalıcı silme geri alınamaz ve varsayılan kapalıdır."))
        kok.addView(CheckBox(this).apply {
            text = "Gönderileri kalıcı silmeye izin ver (geri alınamaz)"
            isChecked = kayit.kaliciSilme
            setOnCheckedChangeListener { kutu, acik ->
                if (!acik) {
                    kayit.kaliciSilme = false
                    return@setOnCheckedChangeListener
                }
                if (kayit.kaliciSilme) return@setOnCheckedChangeListener
                // İkinci adım: açık onay penceresi. Panelde Sil'e iki kez basmak üçüncü adımdır.
                AlertDialog.Builder(this@AnaEkran)
                    .setTitle("Kalıcı silme")
                    .setMessage("Gönderiler arşivlenmek yerine kalıcı olarak silinecek. Bu geri alınamaz. Emin misin?")
                    .setPositiveButton("Evet, kalıcı sil") { _, _ -> kayit.kaliciSilme = true }
                    .setNegativeButton("Vazgeç") { _, _ -> kutu.isChecked = false }
                    .setOnCancelListener { kutu.isChecked = false }
                    .show()
            }
        })

        kok.addView(baslik("Hatırlatma"))
        kok.addView(yazi("İşlem engelinden 24 saat sonra ya da günlük sınır dolunca ertesi sabah \"devam edebilirsin\" bildirimi. Deleter kendiliğinden hiçbir şey silmez; devam etmek için Instagram'da panelden başlatırsın."))
        kok.addView(CheckBox(this).apply {
            text = "Devam zamanı gelince hatırlat"
            isChecked = kayit.hatirlat
            setOnCheckedChangeListener { _, acik ->
                kayit.hatirlat = acik
                if (!acik) HatirlatmaAlici.iptal(this@AnaEkran)
                if (acik && android.os.Build.VERSION.SDK_INT >= 33 &&
                    checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ) {
                    requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
                }
            }
        })

        kok.addView(baslik("İlerleme"))
        ilerlemeYazi = yazi("")
        kok.addView(ilerlemeYazi)
        denemeYazi = yazi("")
        kok.addView(denemeYazi)
        // 24 saatlik engel beklemesi kısaltılamaz; yalnızca ne zaman biteceği gösterilir.
        engelYazi = yazi("")
        kok.addView(engelYazi)
        kok.addView(dugme("Toplamları sıfırla (bugünkü sınır ve engel beklemesi değişmez)") {
            kayit.sayaclariSifirla()
            yenile()
        })

        kok.addView(yazi("\nSürüm ${BuildConfig.VERSION_NAME} · Açık kaynak: github.com/iwillcodesomething/deleter"))

        return ScrollView(this).apply {
            fitsSystemWindows = true
            addView(kok)
        }
    }

    private fun ac(i: Intent) {
        try {
            startActivity(i)
        } catch (e: Exception) {
            servisDurumu.text = "Ayar ekranı açılamadı: ${e.message}"
        }
    }

    private fun servisAcik(): Boolean {
        val acik = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val bilesen = ComponentName(this, TemizlikServisi::class.java)
        val adlar = setOf(bilesen.flattenToString(), bilesen.flattenToShortString())
        return acik.split(':').any { parca -> adlar.any { it.equals(parca, ignoreCase = true) } }
    }

    private fun yenile() {
        servisDurumu.text = if (servisAcik()) "✓ Erişilebilirlik izni açık. Instagram'a geçebilirsin." else "✗ Erişilebilirlik izni kapalı. Aşağıdaki 1. ve 2. adımları yap."
        val i = kayit.ilerleme()
        val hiz = kayit.hiz
        val bugun = Kayit.bugun()
        val bugunSayi = i.gunuGuncelle(bugun).gunSayi
        ilerlemeYazi.text = buildString {
            append("Silinen beğeni: ${i.begeniToplam}\nSilinen yorum: ${i.yorumToplam}\n")
            if (i.digerToplam > 0) append("Silinen diğer (V2): ${i.digerToplam}\n")
            if (i.takipToplam > 0) append("Takipten çıkılan: ${i.takipToplam}\n")
            append("Bugün: $bugunSayi / ${hiz.gunlukSinir}\n")
            val takipBugun = i.gunuGuncelle(bugun).takipGun
            if (takipBugun > 0) append("Bugün takipten çıkılan: $takipBugun / ${hiz.takipGunluk}\n")
            append("(Sayılar Deleter'ın saydığıdır, Instagram'ın onayı değildir.)")
            if (i.sonDurum.isNotBlank()) append("\n\nSon durum: ").append(i.sonDurum)
        }
        val d = kayit.sonDeneme
        denemeYazi.text = if (d.isBlank()) "Henüz deneme yapılmadı." else "Son deneme:\n$d"
        if (i.engelBekleniyor(System.currentTimeMillis())) {
            val bitis = java.text.SimpleDateFormat("d MMM HH:mm", java.util.Locale("tr")).format(java.util.Date(i.sonEngel + 24 * 3_600_000L))
            engelYazi.text = "Instagram işlem engeli gösterdi. Silme $bitis'te yeniden açılır (deneme açık)."
            engelYazi.visibility = View.VISIBLE
        } else engelYazi.visibility = View.GONE
    }
}
