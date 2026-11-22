package dev.eliasg.plato.logica

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class Actividad(val factor: Double, val texto: String, val detalle: String) {
    SEDENTARIO(1.2, "Casi todo el día sentado", "Oficina, clases, poco caminar"),
    LIGERO(1.375, "Me muevo algo", "Camino 30 min o más casi todos los días"),
    MODERADO(1.55, "Entreno", "Gimnasio o deporte 3 a 5 veces por semana"),
}

data class Perfil(
    val hombre: Boolean,
    val edad: Int,
    val altura: Int,
    val peso: Double,
    val actividad: Actividad,
    /** Minutos desde medianoche. Se usan solo si no hay datos de pantalla. */
    val despertar: Int,
    val dormir: Int,
    val pesoInicial: Double = peso,
)

data class Plan(val basal: Int, val gasto: Int, val meta: Int, val proteina: Int, val imc: Double, val ritmo: Double)

private fun redondear(n: Double, paso: Int) = ((n / paso).roundToInt() * paso)

fun tasaBasal(p: Perfil): Double {
    val base = 10 * p.peso + 6.25 * p.altura - 5 * p.edad
    return if (p.hombre) base + 5 else base - 161
}

fun imc(peso: Double, altura: Int): Double {
    val m = altura / 100.0
    return peso / (m * m)
}

fun categoriaImc(v: Double) = when {
    v < 18.5 -> "Bajo peso"
    v < 25 -> "Peso saludable"
    v < 30 -> "Sobrepeso"
    v < 35 -> "Obesidad grado I"
    v < 40 -> "Obesidad grado II"
    else -> "Obesidad grado III"
}

fun plan(p: Perfil): Plan {
    val basal = tasaBasal(p)
    val gasto = basal * p.actividad.factor
    // Déficit moderado: 500 kcal o el 25 % del gasto, con un piso mínimo seguro.
    val minimo = if (p.hombre) 1500 else 1200
    val deficit = min(500.0, gasto * 0.25)
    val meta = max(minimo, redondear(gasto - deficit, 50))
    val m = p.altura / 100.0
    // Con sobrepeso, la proteína se calcula sobre un peso de referencia (IMC 27).
    val referencia = min(p.peso, 27 * m * m)
    val proteina = redondear(referencia * 1.6, 5)
    val ritmo = (gasto - meta) * 7 / 7700
    return Plan(basal.roundToInt(), gasto.roundToInt(), meta, proteina, imc(p.peso, p.altura), ritmo)
}

// ---------- Horas ----------

fun hora(min: Int): String {
    val t = ((min % 1440) + 1440) % 1440
    return "%02d:%02d".format(t / 60, t % 60)
}

fun hora12(min: Int): String {
    val t = ((min % 1440) + 1440) % 1440
    val h = t / 60
    val sufijo = if (h < 12) "a. m." else "p. m."
    val h12 = if (h % 12 == 0) 12 else h % 12
    return "$h12:%02d $sufijo".format(t % 60)
}

enum class TipoComida { DESAYUNO, SNACK, ALMUERZO, CENA }

enum class Comida(val nombre: String, val tipo: TipoComida, val peso: Int) {
    DESAYUNO("Desayuno", TipoComida.DESAYUNO, 25),
    MEDIAMANANA("Media mañana", TipoComida.SNACK, 8),
    ALMUERZO("Almuerzo", TipoComida.ALMUERZO, 35),
    ONCES("Onces", TipoComida.SNACK, 8),
    CENA("Cena", TipoComida.CENA, 24),
}

data class ComidaDelDia(val comida: Comida, val min: Int, val kcal: Int)

private fun cuarto(n: Double) = ((n / 15).roundToInt() * 15)

/**
 * Horario de comidas a partir de la hora de despertar y de dormir.
 * Desayuno 30 min después de despertar, cena 3 h antes de dormir (y al menos 8 h después
 * del desayuno), almuerzo un poco antes de la mitad; meriendas si el hueco pasa de 4 h.
 * Los minutos pueden pasar de 1440 si el día termina después de medianoche.
 */
fun horario(despertar: Int, dormir: Int, meta: Int, fijas: Map<Comida, Int> = emptyMap()): List<ComidaDelDia> {
    var fin = dormir
    if (fin <= despertar) fin += 1440
    fun normal(m: Int) = if (m < despertar) m + 1440 else m
    fun fija(c: Comida) = fijas[c]?.let { normal(it) }

    val desayuno = fija(Comida.DESAYUNO) ?: cuarto(despertar + 30.0)
    val cena = fija(Comida.CENA) ?: cuarto(max(fin - 180, desayuno + 480).toDouble())
    val almuerzo = fija(Comida.ALMUERZO) ?: cuarto(desayuno + (cena - desayuno) * 0.45)

    val lista = mutableListOf(Comida.DESAYUNO to desayuno, Comida.ALMUERZO to almuerzo, Comida.CENA to cena)
    if (fija(Comida.MEDIAMANANA) != null || almuerzo - desayuno >= 240) {
        lista += Comida.MEDIAMANANA to (fija(Comida.MEDIAMANANA) ?: cuarto((desayuno + almuerzo) / 2.0))
    }
    if (fija(Comida.ONCES) != null || cena - almuerzo >= 240) {
        lista += Comida.ONCES to (fija(Comida.ONCES) ?: cuarto((almuerzo + cena) / 2.0))
    }
    lista.sortBy { it.second }
    val total = lista.sumOf { it.first.peso }
    return lista.map { (c, m) -> ComidaDelDia(c, m, redondear(meta.toDouble() * c.peso / total, 10)) }
}

/** Calorías para una comida según lo que ya se comió hoy. Si te pasaste antes, lo que falta se achica. */
fun presupuesto(comidas: List<ComidaDelDia>, id: Comida, consumido: Map<Comida, Int>, meta: Int): Int {
    val actual = comidas.find { it.comida == id } ?: return 0
    val comido = consumido.values.sum()
    val restante = meta - comido
    val pendientes = comidas.filter { (consumido[it.comida] ?: 0) == 0 || it.comida == id }
    val objetivo = pendientes.sumOf { it.kcal }
    val yaEnEsta = consumido[id] ?: 0
    val proporcion = if (objetivo > 0) (restante + yaEnEsta).toDouble() / objetivo else 0.0
    val valor = actual.kcal * min(1.0, proporcion) - yaEnEsta
    return max(120, redondear(valor, 10))
}

/** La comida que toca: la primera sin registrar desde 90 min atrás en adelante. */
fun comidaActual(comidas: List<ComidaDelDia>, ahora: Int, registradas: Set<Comida>): ComidaDelDia =
    comidas.firstOrNull { it.comida !in registradas && it.min >= ahora - 90 }
        ?: comidas.lastOrNull { it.min <= ahora }
        ?: comidas.first()

fun cercania(o: Int, objetivo: Int) = 1.0 - abs(o - objetivo).toDouble() / max(objetivo, 1)
