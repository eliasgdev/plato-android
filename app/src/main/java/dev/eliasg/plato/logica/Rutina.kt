package dev.eliasg.plato.logica

import java.time.LocalDate
import java.util.UUID

/** De qué depende la hora de una rutina. */
enum class Ancla(val nombre: String) {
    DESPERTAR("Después de levantarme"),
    DORMIR("Antes de dormir"),
    FIJA("A una hora fija"),
}

/** Algo que haces todos los días: bañarte, tender la cama, tomar un medicamento. */
data class Habito(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val ancla: Ancla,
    /** DESPERTAR: minutos después de levantarte. DORMIR: minutos antes de dormir. FIJA: minuto del día. */
    val minutos: Int,
    /** 1 = lunes … 7 = domingo. */
    val dias: Set<Int> = (1..7).toSet(),
    val avisar: Boolean = true,
    val activo: Boolean = true,
)

/** Una rutina ya ubicada en el día de hoy. */
data class HabitoDelDia(val habito: Habito, val min: Int, val hecho: Long?)

/**
 * Minuto en que toca, en la misma escala que el resto del día: puede pasar de 1440
 * si cae después de medianoche. Así, si te levantas tarde, todo lo de la mañana se corre.
 */
fun minutoHabito(h: Habito, despertar: Int, dormir: Int): Int {
    var fin = dormir
    if (fin <= despertar) fin += 1440
    return when (h.ancla) {
        Ancla.DESPERTAR -> despertar + h.minutos
        Ancla.DORMIR -> fin - h.minutos
        Ancla.FIJA -> if (h.minutos < despertar - 180) h.minutos + 1440 else h.minutos
    }
}

/** Cómo se lee la hora de una rutina en la lista. */
fun describirAncla(h: Habito): String = when (h.ancla) {
    Ancla.DESPERTAR -> if (h.minutos == 0) "Apenas te levantes" else "${duracionCorta(h.minutos)} después de levantarte"
    Ancla.DORMIR -> "${duracionCorta(h.minutos)} antes de dormir"
    Ancla.FIJA -> "A las ${hora12(h.minutos)}"
}

fun duracionCorta(min: Int): String = when {
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} h"
    else -> "${min / 60} h ${min % 60} min"
}

/**
 * Días seguidos cumpliendo, contando solo los días en que toca. Si hoy todavía no la
 * has hecho, no se rompe la racha: se empieza a contar desde ayer.
 */
fun racha(h: Habito, hoy: LocalDate, hecho: (LocalDate) -> Boolean): Int {
    var d = if (hecho(hoy)) hoy else hoy.minusDays(1)
    var n = 0
    repeat(366) {
        if (d.dayOfWeek.value in h.dias) {
            if (hecho(d)) n++ else return n
        }
        d = d.minusDays(1)
    }
    return n
}

/** Rutina básica para empezar; se puede editar o borrar cada una. */
fun rutinaBasica() = listOf(
    Habito(nombre = "Tomar un vaso de agua", ancla = Ancla.DESPERTAR, minutos = 0),
    Habito(nombre = "Tender la cama", ancla = Ancla.DESPERTAR, minutos = 10),
    Habito(nombre = "Bañarme", ancla = Ancla.DESPERTAR, minutos = 20),
    Habito(nombre = "Lavarme los dientes", ancla = Ancla.DESPERTAR, minutos = 60),
    Habito(nombre = "Dejar lista la ropa y el morral", ancla = Ancla.DORMIR, minutos = 60),
    Habito(nombre = "Lavarme los dientes antes de dormir", ancla = Ancla.DORMIR, minutos = 30),
)

/** Nombres que se ofrecen al crear una rutina nueva. */
val SUGERENCIAS = listOf(
    "Bañarme", "Tender la cama", "Tomar un vaso de agua", "Lavarme los dientes", "Afeitarme",
    "Tomar el medicamento", "Estirar 10 minutos", "Caminar 30 minutos", "Ordenar el cuarto",
    "Revisar la agenda del día", "Leer 20 minutos", "Dejar lista la ropa y el morral",
)
