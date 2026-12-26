package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** V4: Instagram dışındaki uygulamalar tanı paketiyle başlar. */
class V4Test {
    private var no = 0

    /** Başlığı üstte, altında kullanıcı yazılı satırlar olan basit bir ekran. */
    fun ekran(baslik: String, satirlar: List<String> = listOf("kullanici.bir", "çok güzel")): UiDugum {
        no = 0
        val ust = UiDugum(no++, "android.widget.TextView", metin = baslik, sinir = Dikdortgen(100, 80, 700, 160))
        val liste = UiDugum(no++, "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, 200, 1080, 2300),
            cocuklar = satirlar.mapIndexed { i, s ->
                UiDugum(no++, "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, 220 + i * 150, 1080, 360 + i * 150), cocuklar = listOf(
                    UiDugum(no++, "android.widget.TextView", metin = s, sinir = Dikdortgen(150, 240 + i * 150, 900, 340 + i * 150)),
                ))
            })
        return UiDugum(-1, cocuklar = listOf(UiDugum(no++, "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = listOf(ust, liste))))
    }

    @Test
    fun `paket adindan uygulama`() {
        assertEquals(Uygulama.INSTAGRAM, Uygulama.paketten("com.instagram.android"))
        assertEquals(Uygulama.TIKTOK, Uygulama.paketten("com.zhiliaoapp.musically"))
        assertEquals(Uygulama.TIKTOK, Uygulama.paketten("com.ss.android.ugc.trill"))
        assertEquals(null, Uygulama.paketten("com.whatsapp"))
        assertTrue(Uygulama.INSTAGRAM.silmeAcik)
        for (u in Uygulama.values().filter { it != Uygulama.INSTAGRAM }) assertFalse(u.silmeAcik, "${u.ad} silmesi tanı paketinden önce kapalı")
    }

    @Test
    fun `tiktok ekranlari tanınır`() {
        val ornekler = mapOf(
            "Beğenilen videolar" to EkranTuru.TIKTOK_BEGENILER, "Liked videos" to EkranTuru.TIKTOK_BEGENILER,
            "Favoriler" to EkranTuru.TIKTOK_FAVORILER, "Reposts" to EkranTuru.TIKTOK_YENIDEN_PAYLASIMLAR,
            "Ayarlar ve gizlilik" to EkranTuru.TIKTOK_AYARLAR, "Activity center" to EkranTuru.TIKTOK_ETKINLIK,
            "İzleme geçmişi" to EkranTuru.TIKTOK_IZLEME_GECMISI, "Comment history" to EkranTuru.TIKTOK_YORUM_GECMISI,
        )
        for ((b, t) in ornekler) assertEquals(t, EkranTanima.tur(ekran(b), uygulama = Uygulama.TIKTOK), b)
    }

    @Test
    fun `uygulamalar birbirinin ekranini almaz`() {
        // Instagram'daki "Beğeniler" TikTok'ta tanınmaz; TikTok'un "Beğenilen videolar"ı Instagram'da tanınmaz.
        assertEquals(EkranTuru.BILINMIYOR, EkranTanima.tur(ekran("Hikaye yanıtları"), uygulama = Uygulama.TIKTOK))
        assertEquals(EkranTuru.BILINMIYOR, EkranTanima.tur(ekran("Beğenilen videolar")))
        assertEquals(EkranTuru.HIKAYE_YANITLARI, EkranTanima.tur(ekran("Hikaye yanıtları")))
    }

    @Test
    fun `pakette uygulama adi yazar ve kisisel yazilar gizli`() {
        val p = TaniPaketi()
        p.ekle(ekran("Beğenilen videolar", listOf("ali.tiktok", "harika video")), "t1", uygulama = Uygulama.TIKTOK)
        val m = p.metin("Deleter tanı paketi")
        assertTrue("=== Ekran 1: TikTok · TikTok beğenilen videolar" in m, m.lines().take(8).joinToString("\n"))
        assertTrue("Beğenilen videolar" in m, "başlık açık kalmalı")
        assertFalse("ali.tiktok" in m)
        assertFalse("harika video" in m)
    }
}
