package dev.eliasg.plato.logica

data class Sugerencia(val opcion: Opcion, val cabe: Boolean)

/** Ordena las opciones del lugar: primero las que caben en el presupuesto y tienen más proteína por caloría. */
fun recomendar(lugar: Lugar, tipo: TipoComida, presupuesto: Int, limite: Int = 5): List<Sugerencia> =
    OPCIONES.filter { lugar in it.lugares && tipo in it.tipos }
        .map { o ->
            val densidad = o.prot * 4.0 / maxOf(o.kcal, 1)
            val pasada = if (o.kcal > presupuesto * 1.15) 1.5 else 0.0
            Triple(o, o.kcal <= presupuesto * 1.15, densidad * 1.2 + cercania(o.kcal, (presupuesto * 0.85).toInt()) - pasada)
        }
        .sortedByDescending { it.third }
        .take(limite)
        .map { Sugerencia(it.first, it.second) }
