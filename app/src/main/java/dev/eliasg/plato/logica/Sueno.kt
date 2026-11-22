package dev.eliasg.plato.logica

/** Un rato con la pantalla encendida, en milisegundos. */
data class Encendido(val desde: Long, val hasta: Long)

/** Un episodio de sueño estimado a partir de la pantalla apagada. */
data class Episodio(val dormiste: Long, val despertaste: Long) {
    val minutos get() = ((despertaste - dormiste) / 60000).toInt()
}

/**
 * Deduce los episodios de sueño a partir de cuándo estuvo encendida la pantalla.
 * - Los ratos apagados de 45 min o más son candidatos.
 * - Si entre dos ratos apagados solo miraste el celular menos de 5 min (ver la hora,
 *   una notificación), se unen en el mismo sueño.
 * - Un episodio cuenta como sueño si dura 3 h o más.
 */
fun detectarSueno(
    encendidos: List<Encendido>,
    minApagado: Long = 45 * 60_000L,
    maxInterrupcion: Long = 5 * 60_000L,
    minSueno: Long = 3 * 3600_000L,
): List<Episodio> {
    val orden = encendidos.sortedBy { it.desde }
    val huecos = mutableListOf<Episodio>()
    for (i in 0 until orden.size - 1) {
        val a = orden[i].hasta
        val b = orden[i + 1].desde
        if (b - a >= minApagado) huecos += Episodio(a, b)
    }
    val unidos = mutableListOf<Episodio>()
    for (h in huecos) {
        val ultimo = unidos.lastOrNull()
        if (ultimo != null && h.dormiste - ultimo.despertaste <= maxInterrupcion) {
            unidos[unidos.size - 1] = Episodio(ultimo.dormiste, h.despertaste)
        } else {
            unidos += h
        }
    }
    return unidos.filter { it.despertaste - it.dormiste >= minSueno }
}
