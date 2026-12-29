package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * V4.5: TikTok / X / Facebook ekran tanımanın sertleştirilmesi. Gerçek dökümler gelmeden önce,
 * bu uygulamaların bilinen düzen biçimlerine karşı (sekme işareti üst düğümde, sekmeler kayan
 * sayfanın içinde, sayılı başlıklar) tanımanın dayanıklı olduğu sınanır.
 */
class V45Test {
    private var no = 0
    private fun n() = no++

    private fun yazi(m: String?, s: Dikdortgen, aciklama: String? = null, secili: Boolean = false) =
        UiDugum(n(), "android.widget.TextView", metin = m, aciklama = aciklama, secili = secili, sinir = s)

    /** Sekme: seçili işareti dıştaki ViewGroup'ta, yazı (ya da simge açıklaması) içteki çocukta. */
    private fun sekme(etiket: String, sira: Int, y: Int, secili: Boolean, simge: Boolean) = UiDugum(
        n(), "android.view.ViewGroup", tiklanabilir = true, secili = secili,
        sinir = Dikdortgen(sira * 270, y, sira * 270 + 260, y + 90),
        cocuklar = listOf(
            if (simge) UiDugum(n(), "android.widget.ImageView", aciklama = etiket, sinir = Dikdortgen(sira * 270 + 100, y + 20, sira * 270 + 160, y + 70))
            else yazi(etiket, Dikdortgen(sira * 270 + 20, y + 20, sira * 270 + 240, y + 70)),
        ),
    )

    /**
     * TikTok profili gibi: üstte "Profili düzenle", ekranın ortasında sekmeler, altında ızgara.
     * [kayan]: başlık + sekmeler + ızgara tek kaydırılan listenin içinde.
     */
    private fun profil(
        sekmeler: List<String>, seciliSira: Int?, simge: Boolean = true, kayan: Boolean = false,
        ust: String = "Profili düzenle", sekmeY: Int = 1000, izgaraYazisi: String = "kullanici.yorum",
    ): UiDugum {
        no = 0
        val duzenle = yazi(ust, Dikdortgen(300, 600, 780, 680))
        val sekmeDugumleri = sekmeler.mapIndexed { i, s -> sekme(s, i, sekmeY, i == seciliSira, simge) }
        val izgara = (0 until 6).map { i ->
            UiDugum(n(), "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen((i % 3) * 360, 1200 + (i / 3) * 480, (i % 3) * 360 + 350, 1670 + (i / 3) * 480),
                cocuklar = listOf(yazi(izgaraYazisi, Dikdortgen((i % 3) * 360 + 10, 1600 + (i / 3) * 480, (i % 3) * 360 + 340, 1660 + (i / 3) * 480))))
        }
        val icerik = if (kayan) {
            listOf(UiDugum(n(), "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, 200, 1080, 2300),
                cocuklar = listOf(duzenle) + sekmeDugumleri + izgara))
        } else {
            listOf(duzenle) + sekmeDugumleri + listOf(UiDugum(n(), "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true,
                sinir = Dikdortgen(0, 1100, 1080, 2300), cocuklar = izgara))
        }
        return UiDugum(-1, cocuklar = listOf(UiDugum(n(), "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = icerik)))
    }

    private val tiktokSekmeleri = listOf("Videos", "Reposts", "Favorites", "Liked")

    @Test
    fun `tiktok profilinde secili sekme ust dugumde ve simge aciklamasinda olsa da tanınır`() {
        val beklenen = listOf(EkranTuru.TIKTOK_PROFIL, EkranTuru.TIKTOK_YENIDEN_PAYLASIMLAR, EkranTuru.TIKTOK_FAVORILER, EkranTuru.TIKTOK_BEGENILER)
        // "Videos" sekmesinin kendi türü yok: profil sayılır.
        for (i in tiktokSekmeleri.indices) {
            assertEquals(beklenen[i], EkranTanima.tur(profil(tiktokSekmeleri, i), uygulama = Uygulama.TIKTOK), tiktokSekmeleri[i])
        }
    }

    @Test
    fun `sekmeler kayan sayfanin icinde olsa da secili sekme tanınır`() {
        assertEquals(EkranTuru.TIKTOK_BEGENILER, EkranTanima.tur(profil(tiktokSekmeleri, 3, kayan = true), uygulama = Uygulama.TIKTOK))
        assertEquals(EkranTuru.TIKTOK_FAVORILER, EkranTanima.tur(profil(tiktokSekmeleri, 2, kayan = true), uygulama = Uygulama.TIKTOK))
    }

    @Test
    fun `secili sekme yoksa ustteki baslik sayilir`() {
        assertEquals(EkranTuru.TIKTOK_PROFIL, EkranTanima.tur(profil(tiktokSekmeleri, null), uygulama = Uygulama.TIKTOK))
    }

    @Test
    fun `listedeki secilmemis kullanici yazisi baslik sayilmaz`() {
        // Izgaradaki bir videonun yazısı "Favorites" olsa da seçili sekme değil, liste içinde.
        val e = profil(listOf("Videos"), null, kayan = true, ust = "Bir video", izgaraYazisi = "Favorites")
        assertEquals(EkranTuru.BILINMIYOR, EkranTanima.tur(e, uygulama = Uygulama.TIKTOK))
    }

    @Test
    fun `butun sayfa secili isaretliyse sekme sayilmaz`() {
        no = 0
        val yorum = yazi("Favorites", Dikdortgen(100, 1500, 900, 1600))
        val sayfa = UiDugum(n(), "android.widget.FrameLayout", secili = true, sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = listOf(
            UiDugum(n(), "android.widget.FrameLayout", sinir = Dikdortgen(0, 1400, 1080, 1700), cocuklar = listOf(yorum)),
        ))
        assertEquals(EkranTuru.BILINMIYOR, EkranTanima.tur(UiDugum(-1, cocuklar = listOf(sayfa)), uygulama = Uygulama.TIKTOK))
    }

    @Test
    fun `ekranin altindaki secili gezinme sekmesi sayilmaz`() {
        // Alt çubukta seçili "Profil" ve listede "Liked" yazılı bir satır: ekran türü yok.
        no = 0
        val alt = sekme("Liked", 0, 2200, secili = true, simge = false)
        val kok = UiDugum(-1, cocuklar = listOf(UiDugum(n(), "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = listOf(alt))))
        assertEquals(EkranTuru.BILINMIYOR, EkranTanima.tur(kok, uygulama = Uygulama.TIKTOK))
    }

    @Test
    fun `sayili basliklar tanınır`() {
        val v4 = V4Test()
        assertEquals(EkranTuru.X_GONDERILER, EkranTanima.tur(v4.ekran("Gönderiler 1.234"), uygulama = Uygulama.X))
        assertEquals(EkranTuru.TIKTOK_BEGENILER, EkranTanima.tur(v4.ekran("Liked videos (23)"), uygulama = Uygulama.TIKTOK))
        assertEquals(EkranTuru.FB_COP_KUTUSU, EkranTanima.tur(v4.ekran("Çöp kutusu · 3"), uygulama = Uygulama.FACEBOOK))
    }

    @Test
    fun `x profilinde secili sekme yazinin ust dugumunde`() {
        val sekmeler = listOf("Posts", "Replies", "Media", "Likes")
        val beklenen = listOf(EkranTuru.X_GONDERILER, EkranTuru.X_YANITLAR, EkranTuru.X_MEDYA, EkranTuru.X_BEGENILER)
        for (i in sekmeler.indices) {
            assertEquals(beklenen[i], EkranTanima.tur(profil(sekmeler, i, simge = false, ust = "Edit profile", sekmeY = 900), uygulama = Uygulama.X), sekmeler[i])
        }
    }

    @Test
    fun `instagram gercek ekranlari degismedi`() {
        // Regresyon seti (tani/beklenen.txt) ayrı testte; burada Instagram'ın tür tahmini öncelikli kalır.
        val ig = SahteInstagram(toplam = 5)
        assertEquals(EkranTuru.BEGENILER, EkranTanima.tur(ig.ekran()))
    }
}
