package com.mygtech.orbit

/**
 * Sarma hesabı: basışlar hedefte birikir, atlama son basıştan [BEKLEME] ms sonra bir kez yapılır.
 * Saat (ms) ve süre dışarıdan verilir.
 */
class Sarma {
    /** (hedef ms, toplam sarma ms — geri için eksi, sarıyor mu) */
    var dinleyici: ((Long, Long, Boolean) -> Unit)? = null

    private var sariyor = false
    private var basili = false
    private var ilk = 0L
    private var hedef = 0L
    private var yon = 0
    private var tutmaBasi = 0L
    private var sonAdim = 0L
    private var sonBasis = 0L

    /** Tuş indi; [tekrar] basılı tutma tekrarıdır. [konum] yalnız yeni bir sarma başlarken kullanılır. */
    fun bas(yon: Int, tekrar: Boolean, simdi: Long, konum: Long, sure: Long, sarilir: Boolean) {
        if (!sarilir || sure <= 0) return
        if (!sariyor) { sariyor = true; ilk = konum; hedef = konum }
        sonBasis = simdi
        if (tekrar && basili && yon == this.yon) {
            // Kumanda tekrarı çok sık gelir; adımlar seyreltilir
            if (simdi - sonAdim < TEKRAR_ARASI) return
        } else tutmaBasi = simdi
        basili = true; this.yon = yon; sonAdim = simdi
        val tutma = simdi - tutmaBasi
        val adim = if (tutma >= 3_000) 60_000L else if (tutma >= 1_000) 20_000L else 10_000L
        hedef = (hedef + yon * adim).coerceIn(0L, (sure - 2_000).coerceAtLeast(0L))
        dinleyici?.invoke(hedef, hedef - ilk, true)
    }

    /** Tuş kalktı. */
    fun birak(simdi: Long) {
        if (!basili) return
        basili = false; sonBasis = simdi
    }

    /** Atlama zamanı geldiyse hedefi bir kez döndürür, yoksa null. */
    fun uygula(simdi: Long): Long? {
        if (!sariyor || basili || simdi - sonBasis < BEKLEME) return null
        sariyor = false
        dinleyici?.invoke(hedef, hedef - ilk, false)
        return hedef
    }

    /** Bekleyen sarmayı atmadan bırakır. */
    fun sifirla() {
        if (sariyor) dinleyici?.invoke(hedef, hedef - ilk, false)
        sariyor = false; basili = false
    }

    companion object {
        const val BEKLEME = 350L
        const val TEKRAR_ARASI = 200L
    }
}
