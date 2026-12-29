package deleter.motor

/**
 * "Tanı" raporu: Instagram ekranının yapısını, kişisel yazıları maskeleyerek metne döker.
 * Kullanıcı adları, yorum metinleri ve açıklamalar "‹12›" (harf sayısı) olarak gizlenir;
 * yalnızca bilinen arayüz yazıları (Seç, Sil, Beğeniler...) ve görünüm kimlikleri açık kalır.
 */
object Tani {
    private val PAKET = Regex("""\b[a-z][a-z0-9_]*(?:\.[a-z][a-z0-9_]*){2,}\b""")

    /** Eski sürümlerin kayıtlarında kalmış olabilecek uygulama paket adlarını ("com.ornek.uygulama") gizler. */
    fun paketGizle(metin: String): String = PAKET.replace(metin, "başka bir uygulama")

    fun maskele(yazi: String?): String? {
        if (yazi.isNullOrBlank()) return null
        // Yalnızca tam eşleşme (sayı ve noktalama dışında): "Sil bunu Mehmet" gibi bilinen bir kelimeyle
        // başlayan ya da biten kişisel yazılar açık kalmasın.
        // Eşleşmede rakamlar atılır; "Tamam 0532 123 45 67" gibi telefon ya da kimlik numarası açık kalmasın:
        // yalnızca tek ve kısa bir sayı (seçim sayacı, ör. "Unlike (12)") olan arayüz yazıları açık kalır.
        // 1.1.1: kullanıcı adına benzeyen yazılar ("reels", "son.aramalar") bilinen bir başlıkla aynı olsa da gizli kalır.
        // V2 düğme yazıları ve yalnız arayüz kelimelerinden oluşan menü adları açık kalır (bkz. TaniSozluk).
        if (!TaniSozluk.kullaniciAdinaBenzer(yazi) && kisaSayac(yazi) &&
            (Etiketler.eslesir(yazi, Etiketler.BILINEN) || TaniSozluk.arayuzYazisi(yazi))
        ) return yazi
        // Uyarı yazısı bir yorumun içinde de geçebilir: yazının tamamı değil, yalnızca eşleşen bilinen ifade gösterilir.
        val n = Metin.normal(yazi)
        (Etiketler.ENGEL + Etiketler.HATA).firstOrNull { n.contains(it) }?.let { ifade ->
            return if (n == ifade) yazi else "‹uyarı: $ifade · ${yazi.length}›"
        }
        if (Metin.normal(yazi).let { it.contains("seçili") || it.contains("selected") }) return "‹seçim:${yazi.length}›"
        return "‹${yazi.length}›"
    }

    private val rakamGrubu = Regex("\\d+")

    private fun kisaSayac(yazi: String): Boolean {
        val gruplar = rakamGrubu.findAll(yazi).toList()
        return gruplar.size <= 1 && gruplar.all { it.value.length <= 4 }
    }

    fun dokum(kok: UiDugum, enFazlaSatir: Int = 4000): String {
        val sb = StringBuilder()
        var satir = 0
        fun yaz(d: UiDugum, derinlik: Int) {
            if (satir >= enFazlaSatir) return
            satir++
            repeat(derinlik) { sb.append("  ") }
            sb.append(d.sinif?.substringAfterLast('.') ?: "?")
            d.kimlik?.let { sb.append(" id=").append(it.substringAfter(":id/")) }
            maskele(d.metin)?.let { sb.append(" t=\"").append(it).append('"') }
            maskele(d.aciklama)?.let { sb.append(" d=\"").append(it).append('"') }
            val bayrak = buildString {
                if (d.tiklanabilir) append('T')
                if (d.kaydirilabilir) append('K')
                if (d.secili) append('S')
                if (d.isaretlenebilir) append(if (d.isaretli) "☑" else "☐")
                if (!d.etkin) append('-')
                if (!d.gorunur) append('g')
            }
            if (bayrak.isNotEmpty()) sb.append(" [").append(bayrak).append(']')
            val s = d.sinir
            sb.append(" (").append(s.sol).append(',').append(s.ust).append(' ').append(s.gen).append('x').append(s.yuk).append(")\n")
            for (c in d.cocuklar) yaz(c, derinlik + 1)
        }
        yaz(kok, 0)
        if (satir >= enFazlaSatir) sb.append("… (kesildi)\n")
        return sb.toString()
    }

    /** Raporun başına motorun ekrandan ne anladığını ekler. */
    fun ozet(e: EkranAnalizi): String = buildString {
        val tur = e.turTahmini()
        append("Ekran türü: ").append(tur?.ad ?: "bilinmiyor").append('\n')
        append("Seç düğmesi: ").append(if (e.secButonu != null) "var" else "yok").append('\n')
        for (t in Tur.values()) append("Seçim modu (").append(t.ad).append("): ").append(e.secimModu(t)).append('\n')
        val l = e.liste
        append("Liste: ")
        if (l == null) append("yok") else {
            val s = l.sinir
            append(l.sinif?.substringAfterLast('.') ?: "?").append(" (").append(s.sol).append(',').append(s.ust).append(' ')
                .append(s.gen).append('x').append(s.yuk).append(")")
        }
        append('\n')
        val o = e.ogeler()
        append("Öğe: ").append(o.size).append(", seçili: ").append(o.count { e.seciliMi(it) }).append('\n')
        for (t in Tur.values()) {
            val b = e.eylemButonu(t) ?: continue
            append("Eylem düğmesi (").append(t.ad).append("): ").append(if (e.eylemEtkin(b)) "etkin" else "pasif").append('\n')
        }
        append("Engel uyarısı: ").append(e.engelVar).append(", hata uyarısı: ").append(e.hataVar).append('\n')
    }
}
