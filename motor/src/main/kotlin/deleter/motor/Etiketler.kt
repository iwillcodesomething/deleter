package deleter.motor

/** Türkçe ve İngilizce arayüz yazılarını karşılaştırılabilir hâle getirir. */
object Metin {
    private val bosluk = Regex("\\s+")
    private val rakam = Regex("[0-9]+")
    private val noktalama = Regex("[()\\[\\]•·:.,!?\"'«»“”]")
    /** Binlik ayraçlı ("1.234", "1,234", "1 234") ya da düz sayı. */
    private val sayiBul = Regex("([0-9]{1,3}(?:[.,\u00A0\u202F ][0-9]{3})+|[0-9]{1,7})")
    private val rakamDisi = Regex("[^0-9]")

    /** Küçük harfe çevirir; i/ı/İ/I farkını yok sayar, boşlukları sadeleştirir. */
    fun normal(s: String?): String {
        if (s == null) return ""
        val sb = StringBuilder(s.length)
        for (c in s) {
            when (c) {
                'İ', 'I', 'ı' -> sb.append('i')
                // Kesme işaretleri tek biçime: Instagram "Couldn’t" (U+2019) da yazabilir.
                '\u2019', '\u2018', '\u02BC', '\u2032', '\u00B4', '`' -> sb.append('\'')
                '̇' -> Unit
                ' ' -> sb.append(' ')
                else -> sb.append(c.lowercaseChar())
            }
        }
        return sb.toString().replace(bosluk, " ").trim()
    }

    /** Sayıları ve noktalamayı da atar: "Unlike (3)" -> "unlike". */
    fun cekirdek(s: String?): String =
        normal(s).replace(rakam, " ").replace(noktalama, " ").replace(bosluk, " ").trim()

    /** Yazıdaki ilk sayı: "Beğenmekten Vazgeç (12)" -> 12, "Unlike (1,234)" -> 1234. */
    fun sayi(s: String?): Int? = sayiBul.find(s ?: "")?.groupValues?.get(1)?.replace(rakamDisi, "")?.toIntOrNull()
}

/**
 * Instagram Android arayüzünde aranan yazılar.
 * Telefonda doğrulanmadılar; tanı raporlarıyla güncellenecekler (docs/INSTAGRAM-ARAYUZ.md).
 */
object Etiketler {
    private fun kume(vararg s: String): Set<String> = s.map { Metin.cekirdek(it) }.toSet()

    val SEC = kume("Select", "Seç", "Seçin", "Seçim yap")
    val BEGENI_KALDIR = kume(
        "Unlike", "Beğenmekten Vazgeç", "Beğenmekten vazgeç", "Beğeniyi Kaldır",
        "Beğenileri Kaldır", "Beğenmeyi Kaldır", "Beğenmeyi Bırak",
    )
    val SIL = kume("Delete", "Sil", "Yorumları sil", "Yorumu sil", "Delete comments", "Delete comment")
    val ETIKET_KALDIR = kume("Remove tags", "Remove tag", "Remove", "Etiketleri kaldır", "Etiketi kaldır", "Kaldır")
    val KAYDEDILENDEN_KALDIR = kume("Remove from saved", "Unsave", "Kaydedilenlerden kaldır", "Kaydedilenden kaldır", "Kaydetmeyi kaldır")
    val ARSIVLE = kume("Archive", "Arşivle", "Arşive taşı", "Arşivle (gizle)")
    val KAYDEDILEN_EK_BASLIK = kume("All posts", "Tüm gönderiler")
    /** Takip listesindeki satır düğmesi. */
    val TAKIPTESIN = kume("Following", "Takiptesin", "Takip ediliyor")
    val TAKIBI_BIRAK = kume("Unfollow", "Takibi bırak", "Takibi Bırak", "Takipten çık")
    val TAKIP_ET = kume("Follow", "Takip et", "Follow back", "Geri takip et")
    val TUMUNU_TEMIZLE = kume("Clear all", "Tümünü temizle", "Tümünü Temizle", "Hepsini temizle", "Clear search history", "Arama geçmişini temizle")
    val IPTAL = kume("Cancel", "İptal", "Vazgeç", "Done", "Bitti", "Kapat", "Close")
    /** Seçim modunu kapatan düğme; seçim modunun işareti olarak yalnızca bunlar sayılır. */
    val SECIM_IPTAL = kume("Cancel", "İptal", "Vazgeç")
    val TAMAM = kume("OK", "Tamam", "Anladım", "Got it", "Dismiss")

    val BEGENI_BASLIK = kume("Likes", "Beğeniler", "Beğenmeler", "Beğendiklerin", "Beğendiğin gönderiler", "Beğenilerin")
    val YORUM_BASLIK = kume("Comments", "Yorumlar", "Yorumların")

    /** Liste başındaki sıralama/filtre çipleri: öğe sayılmaz, dokunulmaz. */
    val SIRALA = kume(
        "Sort & filter", "Sort and filter", "Sırala ve filtrele", "Sırala ve Filtrele",
        "Newest to oldest", "Oldest to newest", "En yeniden en eskiye", "En eskiden en yeniye",
        "Sort", "Sırala", "Filter", "Filtrele", "All dates", "Tüm tarihler",
        "Start date", "End date", "Başlangıç tarihi", "Bitiş tarihi", "Authors", "Hesaplar",
    )

    /** Instagram'ın işlem engeli uyarıları (içerir araması). */
    val ENGEL: List<String> = listOf(
        "try again later", "daha sonra tekrar dene", "daha sonra yeniden dene",
        "we restrict certain activity", "belirli etkinlikleri kısıtlıyoruz", "bazı etkinlikleri kısıtlıyoruz",
        "action blocked", "işlem engellendi", "topluluğumuzu korumak", "protect our community",
        "temporarily blocked", "geçici olarak engellendi", "geçici olarak kısıtlandı", "geçici olarak engellendin",
    ).map { Metin.normal(it) }

    /** Geçici hata uyarıları (içerir araması). */
    val HATA: List<String> = listOf(
        "something went wrong", "bir sorun oluştu", "bir hata oluştu", "bir şeyler ters gitti",
        "couldn't unlike", "couldn't delete", "silinemedi", "kaldırılamadı",
    ).map { Metin.normal(it) }

    /** Tanı raporunda maskelenmeden bırakılan bilinen yazılar. */
    val BILINEN: Set<String> = SEC + BEGENI_KALDIR + SIL + ETIKET_KALDIR + TUMUNU_TEMIZLE + KAYDEDILENDEN_KALDIR + ARSIVLE +
        KAYDEDILEN_EK_BASLIK + TAKIPTESIN + TAKIBI_BIRAK + TAKIP_ET + IPTAL + TAMAM + BEGENI_BASLIK + YORUM_BASLIK + SIRALA +
        kume("Your activity", "Hareketlerin", "Interactions", "Etkileşimler", "Select all", "Tümünü seç") +
        // Telefonda görülen sıralama/süzgeç açıklamaları (Tanı tam eşleşme ister).
        kume("Tüm tarihler, tarihe göre filtrele", "Newest to oldest, sort order") +
        EkranTuru.TUM_BASLIKLAR

    /** Kısa bir yazı bu kümeden bir etikete denk mi? Ön/son ek izinliyse "Unlike (3)" gibi biçimleri de tutar. */
    fun eslesir(yazi: String?, kume: Set<String>, ekIzin: Boolean = false): Boolean {
        val n = Metin.normal(yazi)
        if (n.isEmpty() || n.length > 40) return false
        val c = Metin.cekirdek(yazi)
        if (c.isEmpty()) return false
        if (c in kume || n in kume) return true
        if (!ekIzin) return false
        return kume.any { c.startsWith("$it ") || c.endsWith(" $it") }
    }

    fun icerir(yazi: String?, liste: List<String>): Boolean {
        val n = Metin.normal(yazi)
        if (n.isEmpty()) return false
        return liste.any { n.contains(it) }
    }
}
