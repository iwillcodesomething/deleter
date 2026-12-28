package deleter.motor

/**
 * Telefonda saklanan ilerleme. Silinen öğeler listeden kalktığı için "kaldığı yerden devam"
 * listenin başından yeniden başlamak demektir; burada yalnızca sayaçlar ve son durum tutulur.
 *
 * Sayılar uygulamanın saydığıdır, Instagram'ın onayı değildir.
 */
data class Ilerleme(
    val begeniToplam: Int = 0,
    val yorumToplam: Int = 0,
    /** V2 türleri (hikâye yanıtı, değerlendirme, etiket, çıkartma, arama...) toplamı. */
    val digerToplam: Int = 0,
    val takipToplam: Int = 0,
    /** Bugün takipten çıkılan hesap (ayrı günlük sınır). */
    val takipGun: Int = 0,
    /** Bugünün tarihi, yyyy-MM-dd (telefon saatine göre). */
    val gun: String = "",
    val gunSayi: Int = 0,
    /** Son işlem engelinin zamanı (ms), yoksa 0. */
    val sonEngel: Long = 0,
    val sonDurum: String = "",
) {
    /** Gün değiştiyse günlük sayacı sıfırlar. */
    fun gunuGuncelle(bugun: String): Ilerleme = if (gun == bugun) this else copy(gun = bugun, gunSayi = 0, takipGun = 0)

    fun ekle(tur: Tur, adet: Int, bugun: String): Ilerleme {
        val g = gunuGuncelle(bugun)
        return when (tur) {
            Tur.BEGENI -> g.copy(begeniToplam = g.begeniToplam + adet, gunSayi = g.gunSayi + adet)
            Tur.YORUM -> g.copy(yorumToplam = g.yorumToplam + adet, gunSayi = g.gunSayi + adet)
            Tur.TAKIP -> g.copy(takipToplam = g.takipToplam + adet, takipGun = g.takipGun + adet)
            else -> g.copy(digerToplam = g.digerToplam + adet, gunSayi = g.gunSayi + adet)
        }
    }

    /**
     * "Toplamları sıfırla": yalnızca toplamlar sıfırlanır. Bugünkü sayı ve son işlem engeli kalır;
     * yoksa sıfırlamak günlük sınırı ve 24 saatlik engel beklemesini atlatırdı.
     */
    fun toplamlariSifirla(): Ilerleme = copy(begeniToplam = 0, yorumToplam = 0, digerToplam = 0, takipToplam = 0, sonDurum = "")

    fun gunlukKalan(hiz: HizAyari, bugun: String): Int = (hiz.gunlukSinir - gunuGuncelle(bugun).gunSayi).coerceAtLeast(0)

    /** Türe göre kalan: takipten çıkmanın kendi, düşük sınırı var. */
    fun gunlukKalan(hiz: HizAyari, bugun: String, tur: Tur): Int =
        if (tur == Tur.TAKIP) (hiz.takipGunluk - gunuGuncelle(bugun).takipGun).coerceAtLeast(0) else gunlukKalan(hiz, bugun)

    /** Engelden sonra önerilen bekleme bitti mi? */
    /** Bir çalışma (silme ya da Git) bu nedenle durunca kayda geçecek hâl: işlem engeli 24 saat beklemesini başlatır. */
    fun durdu(neden: DurmaNedeni, simdi: Long): Ilerleme = if (neden == DurmaNedeni.ENGEL) copy(sonEngel = simdi) else this

    fun engelBekleniyor(simdi: Long): Boolean = sonEngel > 0 && simdi - sonEngel < ENGEL_BEKLEME_MS

    companion object {
        /** İşlem engelinden sonra önerilen bekleme: 24 saat. */
        const val ENGEL_BEKLEME_MS: Long = 24L * 60 * 60 * 1000
    }
}
