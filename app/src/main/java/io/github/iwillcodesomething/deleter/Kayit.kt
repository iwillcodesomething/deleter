package io.github.iwillcodesomething.deleter

import android.content.Context
import deleter.motor.EkranTuru
import deleter.motor.HizAyari
import deleter.motor.Ilerleme
import deleter.motor.Tani
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Telefonda kalan küçük kayıt: sayaçlar, hız ayarı, son durum. Hiçbir yere gönderilmez. */
class Kayit(baglam: Context) {
    private val p = baglam.applicationContext.getSharedPreferences("deleter", Context.MODE_PRIVATE)

    fun ilerleme(): Ilerleme = Ilerleme(
        begeniToplam = p.getInt("begeni", 0),
        yorumToplam = p.getInt("yorum", 0),
        gun = p.getString("gun", "") ?: "",
        gunSayi = p.getInt("gunSayi", 0),
        sonEngel = p.getLong("sonEngel", 0L),
        // Eski sürümlerin kaydında başka uygulamanın paket adı kalmış olabilir.
        sonDurum = Tani.paketGizle(p.getString("sonDurum", "") ?: ""),
        digerToplam = p.getInt("diger", 0),
        takipToplam = p.getInt("takip", 0),
        takipGun = p.getInt("takipGun", 0),
    )

    fun yaz(i: Ilerleme) {
        p.edit()
            .putInt("begeni", i.begeniToplam)
            .putInt("yorum", i.yorumToplam)
            .putString("gun", i.gun)
            .putInt("gunSayi", i.gunSayi)
            .putLong("sonEngel", i.sonEngel)
            .putString("sonDurum", i.sonDurum)
            .putInt("diger", i.digerToplam)
            .putInt("takip", i.takipToplam)
            .putInt("takipGun", i.takipGun)
            .commit() // hemen diske: parti sayıldıktan hemen sonra uygulama kapansa da bugünkü sayı kaybolmasın
    }

    var hiz: HizAyari
        get() = HizAyari.adla(p.getString("hiz", null))
        set(v) {
            p.edit().putString("hiz", v.ad).apply()
        }

    /** Bir partide seçilecek öğe; [Int.MAX_VALUE] = Instagram'ın izin verdiği kadar. */
    var parti: Int
        get() = p.getInt("parti", HizAyari.VARSAYILAN_PARTI)
        set(v) {
            p.edit().putInt("parti", v).apply()
        }

    /** Kareler erişilebilirlik tıklamasıyla seçilebiliyor mu (değilse parmak dokunuşu). */
    var tiklama: Boolean
        get() = p.getBoolean("tiklama", true)
        set(v) {
            p.edit().putBoolean("tiklama", v).apply()
        }

    /** Telefonda doğrulanmamış (V2) türlerde Sil'e izin var mı. Varsayılan kapalı. */
    var deneysel: Boolean
        get() = p.getBoolean("deneysel", false)
        set(v) {
            p.edit().putBoolean("deneysel", v).apply()
        }

    /** V3: engel ya da günlük sınırdan sonra "devam edebilirsin" bildirimi. Varsayılan kapalı. */
    var hatirlat: Boolean
        get() = p.getBoolean("hatirlat", false)
        set(v) {
            p.edit().putBoolean("hatirlat", v).apply()
        }

    /** Kurulu hatırlatmanın zamanı (ms; yoksa 0) ve metni; telefon yeniden başlayınca yeniden kurmak için. */
    var hatirlatmaZamani: Long
        get() = p.getLong("hatirlatmaZamani", 0L)
        set(v) {
            p.edit().putLong("hatirlatmaZamani", v).apply()
        }

    var hatirlatmaMetni: String
        get() = p.getString("hatirlatmaMetni", "") ?: ""
        set(v) {
            p.edit().putString("hatirlatmaMetni", v).apply()
        }

    /** V2.3: paneldeki "Git" düğmesinin gideceği ekran. */
    var hedef: EkranTuru
        get() = EkranTuru.values().firstOrNull { it.name == p.getString("hedef", null) } ?: EkranTuru.BEGENILER
        set(v) {
            p.edit().putString("hedef", v.name).apply()
        }

    /** Gönderileri kalıcı silmeye izin (varsayılan kapalı; açarken ayrıca onay istenir). */
    var kaliciSilme: Boolean
        get() = p.getBoolean("kaliciSilme", false)
        set(v) {
            p.edit().putBoolean("kaliciSilme", v).apply()
        }

    /** Son çalışmanın aşama aşama süre dökümü (tanı raporu için). */
    var sonProfil: String
        get() = p.getString("sonProfil", "") ?: ""
        set(v) {
            p.edit().putString("sonProfil", v).apply()
        }

    var sonDeneme: String
        get() = Tani.paketGizle(p.getString("sonDeneme", "") ?: "")
        set(v) {
            p.edit().putString("sonDeneme", v).apply()
        }

    /** Toplamları sıfırlar; bugünkü sayı, son engel ve ayarlar kalır (bkz. [Ilerleme.toplamlariSifirla]). */
    fun sayaclariSifirla() {
        yaz(ilerleme().toplamlariSifirla())
    }

    companion object {
        fun bugun(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}
