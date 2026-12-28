package deleter.motor

/**
 * Bir çalışma dururken (ya da başlamadan çıkarken) kayda geçecek nedeni belirler. Android'den bağımsızdır;
 * yalnızca okunmuş ekrana bakar, hiçbir şeye dokunmaz.
 *
 * Durma anında okunabilen Instagram ekranında işlem engeli uyarısı varsa neden ENGEL olur; böylece
 * 24 saat beklemesi başlar. Ekran okunamadıysa (null) neden olduğu gibi kalır. Listedeki kullanıcı
 * yazıları (ör. engel ifadesi geçen bir yorum) sayılmaz ([EkranAnalizi.engelVar] listeyi dışarıda bırakır).
 */
object DurmaKarari {
    fun son(d: Adim.Dur, ekran: EkranAnalizi?): Adim.Dur {
        if (d.neden == DurmaNedeni.ENGEL || ekran == null || !ekran.engelVar) return d
        val ayrinti = buildString {
            append("Durma anında ekranda Instagram'ın işlem engeli uyarısı vardı.")
            if (d.neden != DurmaNedeni.KULLANICI) append(" (Önce: ").append(d.neden.mesaj).append(')')
        }
        return Adim.Dur(DurmaNedeni.ENGEL, ayrinti)
    }
}
