package deleter.motor

/** Bir çalışma dururken kayda geçecek nedeni belirler. (Şimdilik eski davranış: neden değişmez.) */
object DurmaKarari {
    fun son(d: Adim.Dur, ekran: EkranAnalizi?): Adim.Dur = d
}
