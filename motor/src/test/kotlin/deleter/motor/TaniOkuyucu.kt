package deleter.motor

/**
 * Telefondan gelen "Tanı" raporundaki ağaç dökümünü yeniden [UiDugum] ağacına çevirir.
 * Böylece gerçek Instagram ekranları (maskelenmiş hâlde) test verisi olarak kullanılabilir.
 *
 * Satır biçimi (Tani.dokum ile aynı):  `  Sinif id=x t="..." d="..." [bayraklar] (sol,ust genxyuk)`
 */
object TaniOkuyucu {
    private val satirDeseni = Regex(
        """^( *)(\S+)(?: id=(\S+))?(?: t="([^"]*)")?(?: d="([^"]*)")?(?: \[([^\]]*)\])? \((-?\d+),(-?\d+) (-?\d+)x(-?\d+)\)$""",
    )

    /** [degistir]: düğüm sırası -> o düğümün yeni hâli (ör. işaretli, etkin). */
    fun oku(metin: String, degistir: (Int, UiDugum) -> UiDugum = { _, d -> d }): UiDugum {
        data class Ham(val derinlik: Int, val no: Int, val dugum: UiDugum, val cocuklar: MutableList<Ham> = mutableListOf())

        val yigin = ArrayList<Ham>()
        var kok: Ham? = null
        var sayac = 0
        for (satir in metin.lines()) {
            val m = satirDeseni.matchEntire(satir) ?: continue
            val (bosluk, sinif, kimlik, t, d, bayrak, x, y, g, h) = m.destructured
            val derinlik = bosluk.length / 2
            if (kok == null && derinlik != 0) continue
            val no = if (kok == null && sinif == "?") -1 else sayac++
            val sol = x.toInt()
            val ust = y.toInt()
            val dugum = UiDugum(
                no = no,
                sinif = sinif.takeIf { it != "?" },
                metin = t.ifEmpty { null },
                aciklama = d.ifEmpty { null },
                kimlik = kimlik.ifEmpty { null },
                tiklanabilir = 'T' in bayrak,
                kaydirilabilir = 'K' in bayrak,
                secili = 'S' in bayrak,
                isaretlenebilir = '☐' in bayrak || '☑' in bayrak,
                isaretli = '☑' in bayrak,
                etkin = '-' !in bayrak,
                gorunur = 'g' !in bayrak,
                sinir = Dikdortgen(sol, ust, sol + g.toInt(), ust + h.toInt()),
            )
            val ham = Ham(derinlik, no, degistir(no, dugum))
            while (yigin.isNotEmpty() && yigin.last().derinlik >= derinlik) yigin.removeAt(yigin.size - 1)
            if (yigin.isEmpty()) {
                if (kok != null) error("İkinci kök: $satir")
                kok = ham
            } else {
                yigin.last().cocuklar += ham
            }
            yigin += ham
        }
        fun kur(h: Ham): UiDugum {
            val d = h.dugum
            return UiDugum(
                no = d.no, sinif = d.sinif, metin = d.metin, aciklama = d.aciklama, kimlik = d.kimlik,
                tiklanabilir = d.tiklanabilir, kaydirilabilir = d.kaydirilabilir, secili = d.secili,
                isaretlenebilir = d.isaretlenebilir, isaretli = d.isaretli, etkin = d.etkin, gorunur = d.gorunur,
                sinir = d.sinir, cocuklar = h.cocuklar.map { kur(it) },
            )
        }
        return kur(kok ?: error("Dökümde ağaç yok"))
    }

    fun kaynak(ad: String): String =
        TaniOkuyucu::class.java.getResource("/tani/$ad")?.readText() ?: error("Test verisi yok: $ad")

    /** Ayrıştırılan ağacı tekrar döküp kaynakla satır satır karşılaştırmak için. */
    fun agacSatirlari(metin: String): List<String> =
        metin.lines().dropWhile { !it.startsWith("? ") && !it.matches(Regex("""^\S+ .*\(-?\d+,-?\d+ -?\d+x-?\d+\)$""")) }
            .filter { satirDeseni.matches(it) }
}

/** Bir UiDugum'un kopyası, birkaç alanı değişmiş. */
fun UiDugum.kopya(isaretli: Boolean = this.isaretli, etkin: Boolean = this.etkin): UiDugum = UiDugum(
    no = no, sinif = sinif, metin = metin, aciklama = aciklama, kimlik = kimlik, tiklanabilir = tiklanabilir,
    kaydirilabilir = kaydirilabilir, secili = secili, isaretlenebilir = isaretlenebilir, isaretli = isaretli,
    etkin = etkin, gorunur = gorunur, sinir = sinir, cocuklar = cocuklar,
)
