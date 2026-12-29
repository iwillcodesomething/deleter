package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Denetim rutini (29 Aralık akşam): 1.1.0'ın tanı paketi V2'nin tanıyacağı düğme yazılarını
 * ("Arşivle", "Kaldır", "Tümünü temizle", "Takiptesin"...) ve bilinmeyen menü adlarını gizliyordu.
 * Bu yazılar açık kalmalı; kullanıcı adları, isimler, yorumlar, arama satırları ve numaralar gizli kalmalı.
 */
class TaniSozlukTest {
    private fun acik(y: String) = Tani.maskele(y) == y

    @Test
    fun `V2 dugme yazilari ve gezinme adlari acik kalir`() {
        val yazilar = listOf(
            "Arşivle", "Arşivle (3)", "Archive", "Kaldır", "Kaldır (2)", "Remove", "Etiketleri kaldır", "Remove tags",
            "Kaydedilenlerden kaldır", "Remove from saved", "Unsave", "Tümünü temizle", "Tümünü Temizle", "Clear all",
            "Arama geçmişini temizle", "Clear search history", "Tüm gönderiler", "All posts", "Takiptesin", "Following",
            "Takip ediliyor", "Takipten çık", "Takibi bırak", "Unfollow", "Takip et", "Follow", "Geri takip et", "Follow back",
            "Yanıtlar", "Fotoğraflar ve videolar", "Photos and videos", "Kaydedilenler", "Saved", "Takip edilenler",
            "Profil", "Profile", "Seçenekler", "Options", "Ayarlar ve hareketler", "Settings and activity", "Menü",
            "Gönderiler", "Hikâye yanıtları", "Son aramalar", "Recent searches",
        )
        val gizli = yazilar.filterNot { acik(it) }
        assertTrue(gizli.isEmpty(), "gizlendi: $gizli")
    }

    @Test
    fun `bilinmeyen ama yalniz arayuz kelimelerinden olusan menu adlari acik kalir`() {
        val yazilar = listOf(
            "Hikaye arşivi", "Arşivlenen gönderiler", "Yorumların", "Reels arşivi", "Silinen gönderiler",
            "Story archive", "Archived posts", "Recently deleted", "Hikayeler ve gönderiler", "Takip ettiklerin",
        )
        val gizli = yazilar.filterNot { acik(it) }
        assertTrue(gizli.isEmpty(), "gizlendi: $gizli")
    }

    @Test
    fun `kullanici adlari isimler yorumlar ve arama satirlari gizli kalir`() {
        val kisisel = listOf(
            // Kullanıcı adları: küçük harf, nokta, alt çizgi; arayüz kelimesine benzeyenler de.
            "ayse.yilmaz", "mehmet_42", "reels", "archive", "takip", "son", "following", "kaldir", "takip.et",
            "tum_gonderiler", "@arsivle", "son.aramalar", "clear.all",
            // İsimler: arayüz kelimesiyle yan yana gelse de.
            "Ayşe Yılmaz", "Can", "Deniz", "Umut", "Su", "Gül", "Nur", "Bahar", "Ayşe Kaldır", "Kaldır Ayşe",
            "Takiptesin Mehmet", "Mehmet Arşivle", "Takip et Zeynep", "Can Deniz",
            // Yorumlar ve açıklamalar.
            "Takip et beni lütfen", "Çok güzel olmuş", "see you", "got it bro", "Harika bir gün", "Seni seviyorum",
            "Arşivle bunu Ali", "Remove this please", "Follow me back",
            // Arama geçmişi satırları.
            "#kahve", "İstanbul", "kahve dükkanı", "Kadıköy", "nike", "ali", "Ankara otelleri",
            // Arayüz kelimesiyle gelen numaralar.
            "Kaldır 0532 123 45 67", "Arşivle 12345678", "Takiptesin 4455 6677", "Tümünü temizle 05321234567",
        )
        val acikKalan = kisisel.filter { acik(it) }
        assertTrue(acikKalan.isEmpty(), "açık kaldı: $acikKalan")
    }

    private fun d(no: Int, metin: String? = null, aciklama: String? = null, kimlik: String? = null, cocuklar: List<UiDugum> = emptyList()) =
        UiDugum(no, sinif = "android.widget.TextView", metin = metin, aciklama = aciklama, kimlik = kimlik, cocuklar = cocuklar)

    @Test
    fun `son aramalar ekrani kisisel satirlari gizler arayuzu gosterir`() {
        val kisisel = listOf("ayse.yilmaz", "Ayşe Yılmaz", "#kahve", "Kadıköy", "kahve dükkanı", "nike")
        val kok = d(1, cocuklar = listOf(
            d(2, "Son aramalar"), d(3, "Tümünü temizle"),
            d(4, cocuklar = listOf(d(5, "ayse.yilmaz"), d(6, "Ayşe Yılmaz"), d(7, aciklama = "Kaldır"))),
            d(8, cocuklar = listOf(d(9, "#kahve"), d(10, aciklama = "Kaldır"))),
            d(11, cocuklar = listOf(d(12, "Kadıköy"), d(13, "kahve dükkanı"), d(14, "nike"))),
        ))
        val dokum = Tani.dokum(kok)
        for (k in kisisel) assertFalse(dokum.contains("\"$k\""), "açık kaldı: $k\n$dokum")
        for (a in listOf("Son aramalar", "Tümünü temizle", "Kaldır")) assertTrue(dokum.contains("\"$a\""), "gizlendi: $a\n$dokum")
    }

    @Test
    fun `takip edilenler ekrani kisisel satirlari gizler arayuzu gosterir`() {
        val kisisel = listOf("mehmet_42", "Mehmet Demir", "deniz.su", "Deniz", "following", "Can")
        val kok = d(1, cocuklar = listOf(
            d(2, "Takip edilenler"), d(3, aciklama = "Sırala"),
            d(4, cocuklar = listOf(d(5, "mehmet_42"), d(6, "Mehmet Demir"), d(7, "Takiptesin"))),
            d(8, cocuklar = listOf(d(9, "deniz.su"), d(10, "Deniz"), d(11, "Takip et"))),
            d(12, cocuklar = listOf(d(13, "following"), d(14, "Can"), d(15, "Following"))),
        ))
        val dokum = Tani.dokum(kok)
        for (k in kisisel) assertFalse(dokum.contains("\"$k\""), "açık kaldı: $k\n$dokum")
        for (a in listOf("Takip edilenler", "Takiptesin", "Takip et", "Following")) assertTrue(dokum.contains("\"$a\""), "gizlendi: $a\n$dokum")
    }

    @Test
    fun `eski arayuz yazilari ve uyari kurali degismez`() {
        for (y in listOf("Seç", "İptal", "Beğenmekten Vazgeç (3)", "Unlike (12)", "Sil (100)", "Hareketlerin", "Daha Sonra Tekrar Dene")) {
            assertEquals(y, Tani.maskele(y))
        }
        assertTrue(Tani.maskele("Takip et, daha sonra tekrar dene diyor Ayşe")!!.startsWith("‹uyarı"))
    }
}
