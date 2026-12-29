package deleter.motor

/**
 * Tanı raporunda açık bırakılabilecek arayüz yazıları (1.1.1). Yalnızca maskelemede kullanılır;
 * silme motoru ve ekran türü listesi bu dosyaya bakmaz.
 *
 * İki yol var:
 *  1. Bilinen tam yazılar: V2'nin tanıyacağı düğmeler (Arşivle, Kaldır, Tümünü temizle, Takiptesin...) ve gezinme adları.
 *  2. Kapalı arayüz sözlüğü: bilinmeyen bir menü adı ("Hikaye arşivi") yalnızca BÜTÜN kelimeleri bu sözlükteyse açık kalır.
 *
 * Her iki yolda da kullanıcı adına benzeyen yazılar gizli kalır: @, _, # içeren, harfler arasında nokta olan
 * ("son.aramalar") ya da tek kelime ve küçük harfle başlayan ("reels") yazılar. Instagram kullanıcı adları
 * küçük harftir; arayüz düğmeleri büyük harfle başlar. Sözlükte yaygın kişi adı olan kelime yoktur (Can, Deniz, Su...).
 */
object TaniSozluk {
    private fun kume(vararg s: String): Set<String> = s.map { Metin.cekirdek(it) }.toSet()

    /** V2 düğme yazıları ve gezinme adları (zincirdeki Etiketler/Gezgin ile aynı yazılar). */
    val EK_ETIKETLER: Set<String> = kume(
        "Remove tags", "Remove tag", "Remove", "Etiketleri kaldır", "Etiketi kaldır", "Kaldır",
        "Remove from saved", "Unsave", "Kaydedilenlerden kaldır", "Kaydedilenden kaldır", "Kaydetmeyi kaldır",
        "Archive", "Arşivle", "Arşive taşı", "Arşivle (gizle)", "All posts", "Tüm gönderiler",
        "Following", "Takiptesin", "Takip ediliyor", "Unfollow", "Takibi bırak", "Takipten çık",
        "Follow", "Takip et", "Follow back", "Geri takip et",
        "Clear all", "Tümünü temizle", "Hepsini temizle", "Clear search history", "Arama geçmişini temizle",
        "Profile", "Profil", "Options", "Seçenekler", "Menu", "Menü", "Settings and activity", "Ayarlar ve hareketler",
        "Photos and videos", "Fotoğraflar ve videolar", "Saved", "Kaydedilenler", "Replies", "Yanıtlar",
    )

    /** Kapalı arayüz sözlüğü (TR + EN). Kişi adı olarak da kullanılan kelimeler bilerek yok. */
    private val KELIMELER: Set<String> = (
        "tüm tümü tümünü hepsi hepsini sil silin silinen silinenler kaldır kaldırılan arşiv arşivle arşive arşivi " +
        "arşivlenen arşivlenenler taşı gizle seç seçin seçim seçili iptal vazgeç tamam bitti kapat anladım geri " +
        "takip et ediliyor edilenler ettiklerin takiptesin takibi bırak takipten çık beğeni beğeniler beğenileri " +
        "beğeniyi beğenmekten beğenmeyi beğendiklerin yorum yorumlar yorumu yorumları yorumların yanıt yanıtlar " +
        "yanıtları hikaye hikâye hikayeler hikâyeler hikaye hikayelere fotoğraflar fotoğrafların videolar " +
        "videoların gönderi gönderiler gönderilerin gönderiyi reels etiket etiketler etiketi etiketleri " +
        "kaydedilenler kaydedilen kaydedilenlerden kaydedilenden kaydetmeyi arama aramalar geçmişi geçmişini " +
        "temizle hareketlerin hareketler etkinliğin etkileşimler sırala filtrele yeniden eskiye eskiden yeniye " +
        "tarih tarihler tarihe tarihi göre değerlendirmeler incelemeler çıkartma anket profil seçenekler menü " +
        "ayarlar başlangıç bitiş hesaplar kalıcı olarak yakında son en ve ile verilen " +
        "all posts post photos videos and your activity interactions likes like unlike comments comment replies reply " +
        "story stories reels tags tag remove from saved unsave archive archived delete deleted recently select selected " +
        "cancel done close ok dismiss following follow unfollow back clear search searches history recent sort filter " +
        "newest oldest to order dates date start end authors reviews sticker responses poll profile options menu " +
        "settings permanently"
        ).split(' ').filter { it.isNotBlank() }.map { Metin.normal(it) }.toSet()

    /** Tek başına anlam taşımayan bağlaçlar: yazı yalnızca bunlardan oluşamaz. */
    private val BAGLAC: Set<String> = setOf("ve", "ile", "en", "son", "and", "to", "from", "your", "all", "back", "olarak")

    private val KULLANICI_ADI = Regex("""[@_#]|\p{L}\.\p{L}""")
    /** Harfler ve tek boşluklar (en çok 5 kelime), sonda isteğe bağlı kısa sayaç: "Arşivle (3)". */
    private val HARF_BICIMI = Regex("""^\p{L}+(?: \p{L}+){0,4}(?: \(\d{1,4}\))?$""")

    /** Kullanıcı adına benzer mi? Benzerse bilinen bir arayüz yazısıyla aynı olsa da gizli kalır. */
    fun kullaniciAdinaBenzer(yazi: String): Boolean {
        val t = yazi.trim()
        if (KULLANICI_ADI.containsMatchIn(t)) return true
        val tekKelime = !t.contains(' ')
        return tekKelime && t.firstOrNull { it.isLetter() }?.isLowerCase() == true
    }

    /** Bilinen V2 yazısı mı, ya da bütün kelimeleri kapalı sözlükte mi? (Sayı denetimi Tani'de.) */
    fun arayuzYazisi(yazi: String): Boolean {
        if (kullaniciAdinaBenzer(yazi)) return false
        if (Etiketler.eslesir(yazi, EK_ETIKETLER)) return true
        val t = yazi.trim().replace(Regex("\\s+"), " ")
        if (!HARF_BICIMI.matches(t)) return false
        val kelimeler = Metin.cekirdek(t).split(' ').filter { it.isNotEmpty() }
        return kelimeler.isNotEmpty() && kelimeler.all { it in KELIMELER } && kelimeler.any { it !in BAGLAC }
    }
}
