package com.mygtech.orbit

/** Reklam ve izleyici alan adları. Alt alan adları da eşleşir: a.b.com listedeki b.com'a uyar. */
class Engel(satirlar: Sequence<String>) {
    private val liste = satirlar.map { it.trim().lowercase() }.filter { it.isNotEmpty() && !it.startsWith("#") }.toHashSet()

    fun reklamMi(alan: String?): Boolean {
        var a = alan?.lowercase()?.trimEnd('.') ?: return false
        while (true) { if (a in liste) return true; a = a.substringAfter('.', ""); if ('.' !in a) return false }
    }

    companion object {
        private val ikili = setOf("com", "org", "net", "gov", "edu", "co", "gen", "web", "bel", "k12", "av", "info", "biz", "tv")
        /** www.site.com.tr → site.com.tr; iki adresin aynı siteye ait olup olmadığını anlamak için. */
        fun kokAlan(alan: String?): String {
            val p = alan?.lowercase()?.split('.') ?: return ""
            val n = if (p.size >= 3 && p.last().length == 2 && p[p.size - 2] in ikili) 3 else 2
            return p.takeLast(n).joinToString(".")
        }
    }
}
