package deleter.motor

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Instagram'ın gezinme ağacını taklit eder: Ana sayfa > Profil > ☰ (Ayarlar ve hareketler) >
 * Hareketlerin > Etkileşimler / Fotoğraflar ve videolar / Son aramalar ...
 */
class SahteGezinme(var ekran: String = "ana", val ingilizce: Boolean = false) {
    val basilanlar = ArrayList<String>()
    private val roller = HashMap<Int, String>()
    private var no = 0
    private var son: UiDugum? = null

    private fun t(tr: String, en: String) = if (ingilizce) en else tr

    /** Her ekran: başlık + (yazı, gidilen ekran) listesi. */
    private val agac: Map<String, Pair<String?, List<Pair<String, String>>>> get() = mapOf(
        // Alt çubukta Reels sekmesi (Reels akışı) var: Git'in hedefi değildir.
        "ana" to (null to listOf(t("Ana sayfa", "Home") to "ana", "Reels" to "reelsakis", t("Profil", "Profile") to "profil")),
        // Profil sekmeleri (Gönderiler, Reels, Etiketler) Hareketlerin ekranları değildir.
        "profilgonderi" to ("kullanici.adi" to emptyList()),
        "reelsakis" to ("Reels" to emptyList()),
        "profil" to ("kullanici.adi" to listOf(t("Seçenekler", "Options") to "menu", t("Profili düzenle", "Edit profile") to "duzenle")),
        "menu" to (t("Ayarlar ve hareketler", "Settings and activity") to listOf(
            t("Kaydedilenler", "Saved") to "kaydedilenler", t("Hareketlerin", "Your activity") to "hareketlerin", t("Bildirimler", "Notifications") to "bildirim")),
        "hareketlerin" to (t("Hareketlerin", "Your activity") to listOf(
            t("Etkileşimler", "Interactions") to "etkilesimler", t("Fotoğraflar ve videolar", "Photos and videos") to "foto",
            t("Son aramalar", "Recent searches") to "aramalar")),
        "etkilesimler" to (t("Etkileşimler", "Interactions") to listOf(
            t("Beğeniler", "Likes") to "begeniler", t("Yorumlar", "Comments") to "yorumlar", t("Hikaye yanıtları", "Story replies") to "hikaye",
            t("Değerlendirmeler", "Reviews") to "degerlendirme", t("Çıkartma yanıtları", "Sticker responses") to "cikartma", t("Etiketler", "Tags") to "etiket")),
        "foto" to (t("Fotoğraflar ve videolar", "Photos and videos") to listOf(t("Gönderiler", "Posts") to "gonderiler", t("Reels", "Reels") to "reels")),
        "kaydedilenler" to (t("Kaydedilenler", "Saved") to listOf(t("Tüm gönderiler", "All posts") to "tumgonderiler")),
        "begeniler" to (t("Beğeniler", "Likes") to emptyList()),
        "yorumlar" to (t("Yorumlar", "Comments") to emptyList()),
        "hikaye" to (t("Hikaye yanıtları", "Story replies") to emptyList()),
        "degerlendirme" to (t("Değerlendirmeler", "Reviews") to emptyList()),
        "cikartma" to (t("Çıkartma yanıtları", "Sticker responses") to emptyList()),
        "etiket" to (t("Etiketler", "Tags") to emptyList()),
        "aramalar" to (t("Son aramalar", "Recent searches") to emptyList()),
        "gonderiler" to (t("Gönderiler", "Posts") to emptyList()),
        "reels" to (t("Reels", "Reels") to emptyList()),
        "tumgonderiler" to (t("Tüm gönderiler", "All posts") to emptyList()),
        "bilinmeyen" to ("???" to listOf("başka bir şey" to "bilinmeyen")),
    )

    fun goruntu(): EkranAnalizi {
        no = 0
        roller.clear()
        val (baslik, ogeler) = agac.getValue(ekran)
        val cocuklar = ArrayList<UiDugum>()
        if (baslik != null) cocuklar += UiDugum(no++, "android.widget.TextView", metin = baslik, sinir = Dikdortgen(150, 80, 800, 180))
        when (ekran) {
            "ana" -> ogeler.forEachIndexed { i, (y, g) ->
                val x = 100 + i * 400
                cocuklar += UiDugum(no++.also { roller[it] = g }, "android.widget.FrameLayout", aciklama = y, tiklanabilir = true, sinir = Dikdortgen(x, 2200, x + 300, 2330))
            }
            "profil" -> {
                cocuklar += UiDugum(no++.also { roller[it] = "menu" }, "android.widget.ImageView", aciklama = ogeler[0].first, tiklanabilir = true, sinir = Dikdortgen(950, 80, 1060, 180))
                cocuklar += UiDugum(no++.also { roller[it] = "duzenle" }, "android.widget.Button", metin = ogeler[1].first, tiklanabilir = true, sinir = Dikdortgen(40, 600, 520, 700))
                // Profil sekmeleri, ekranın üst kısmında.
                listOf(t("Gönderiler", "Posts"), "Reels", t("Etiketler", "Tags")).forEachIndexed { i, y ->
                    val x = 40 + i * 340
                    cocuklar += UiDugum(no++.also { roller[it] = "profilgonderi" }, "android.widget.FrameLayout", aciklama = y, tiklanabilir = true, sinir = Dikdortgen(x, 450, x + 320, 540))
                }
            }
            else -> {
                val satirlar = ogeler.mapIndexed { i, (y, g) ->
                    val ust = 300 + i * 150
                    UiDugum(no++.also { roller[it] = g }, "android.view.ViewGroup", tiklanabilir = true, sinir = Dikdortgen(0, ust, 1080, ust + 140), cocuklar = listOf(
                        UiDugum(no++, "android.widget.TextView", metin = y, sinir = Dikdortgen(150, ust + 30, 900, ust + 110)),
                    ))
                }
                cocuklar += UiDugum(no++, "androidx.recyclerview.widget.RecyclerView", kaydirilabilir = true, sinir = Dikdortgen(0, 280, 1080, 2300), cocuklar = satirlar)
            }
        }
        val k = UiDugum(-1, cocuklar = listOf(UiDugum(no++, "android.widget.FrameLayout", sinir = Dikdortgen(0, 0, 1080, 2340), cocuklar = cocuklar)))
        son = k
        return EkranAnalizi(k)
    }

    fun uygula(a: Adim) {
        val d = a as? Adim.Dokun ?: return
        val k = son ?: return
        val hedef = k.hepsi().filter { it.sinir.icerir(d.x, d.y) && it.tiklanabilir }.lastOrNull() ?: return
        val g = roller[hedef.no] ?: return
        basilanlar += g
        ekran = g
    }
}

class GezginTest {
    private fun git(s: SahteGezinme, hedef: EkranTuru): Adim.Dur {
        val g = Gezgin(hedef)
        repeat(60) {
            val a = g.adim(s.goruntu())
            if (a is Adim.Dur) return a
            s.uygula(a)
        }
        error("durmadı")
    }

    private val hedefler = mapOf(
        EkranTuru.BEGENILER to "begeniler", EkranTuru.YORUMLAR to "yorumlar", EkranTuru.HIKAYE_YANITLARI to "hikaye",
        EkranTuru.DEGERLENDIRMELER to "degerlendirme", EkranTuru.CIKARTMA_YANITLARI to "cikartma", EkranTuru.ETIKETLER to "etiket",
        EkranTuru.SON_ARAMALAR to "aramalar", EkranTuru.GONDERILER to "gonderiler", EkranTuru.REELS to "reels",
        EkranTuru.KAYDEDILENLER to "tumgonderiler", EkranTuru.HAREKETLERIN to "hareketlerin",
    )

    @Test
    fun `ana sayfadan her hedefe gider`() {
        for (en in listOf(false, true)) for ((hedef, ekran) in hedefler) {
            val s = SahteGezinme("ana", en)
            val d = git(s, hedef)
            assertEquals(DurmaNedeni.HEDEFTE, d.neden, "$hedef en=$en: ${d.ayrinti} (${s.basilanlar})")
            assertEquals(ekran, s.ekran, "$hedef en=$en")
        }
    }

    @Test
    fun `yolun ortasindan devam eder`() {
        val s = SahteGezinme("etkilesimler")
        assertEquals(DurmaNedeni.HEDEFTE, git(s, EkranTuru.YORUMLAR).neden)
        assertEquals(listOf("yorumlar"), s.basilanlar)
    }

    @Test
    fun `yalnizca yol uzerindeki yazilara basar`() {
        val izinli = setOf("profil", "menu", "hareketlerin", "etkilesimler", "foto", "kaydedilenler") + hedefler.values
        for ((hedef, _) in hedefler) {
            val s = SahteGezinme("ana")
            git(s, hedef)
            assertTrue(s.basilanlar.all { it in izinli }, "$hedef: ${s.basilanlar}")
            assertTrue("duzenle" !in s.basilanlar && "bildirim" !in s.basilanlar && "ana" !in s.basilanlar)
        }
    }

    @Test
    fun `tanimadigi ekranda bir sey basmadan durur`() {
        val s = SahteGezinme("bilinmeyen")
        val d = git(s, EkranTuru.BEGENILER)
        assertEquals(DurmaNedeni.YOL_BULUNAMADI, d.neden)
        assertTrue(s.basilanlar.isEmpty())
    }

    @Test
    fun `takip edilenlere gezinme desteklenmez`() {
        assertEquals(DurmaNedeni.YOL_BULUNAMADI, (Gezgin(EkranTuru.TAKIP).adim(SahteGezinme("ana").goruntu()) as Adim.Dur).neden)
    }

    @Test
    fun `alt cubuktaki reels sekmesine ve profil sekmelerine basmaz`() {
        for (en in listOf(false, true)) for (hedef in listOf(EkranTuru.REELS, EkranTuru.GONDERILER, EkranTuru.ETIKETLER)) {
            val s = SahteGezinme("ana", en)
            val d = git(s, hedef)
            assertEquals(DurmaNedeni.HEDEFTE, d.neden, "$hedef en=$en: ${d.ayrinti} (${s.basilanlar})")
            assertTrue("reelsakis" !in s.basilanlar && "profilgonderi" !in s.basilanlar, "$hedef en=$en: ${s.basilanlar}")
            assertEquals(hedefler.getValue(hedef), s.ekran)
        }
    }

    @Test
    fun `reels akisi ve profil sayfasi hedef sayilmaz`() {
        for (hedef in listOf(EkranTuru.REELS, EkranTuru.GONDERILER, EkranTuru.ETIKETLER)) {
            for (ekran in listOf("reelsakis", "profil")) {
                val d = Gezgin(hedef).adim(SahteGezinme(ekran).goruntu())
                assertTrue(!(d is Adim.Dur && d.neden == DurmaNedeni.HEDEFTE), "$hedef @ $ekran: $d")
            }
        }
    }
}
