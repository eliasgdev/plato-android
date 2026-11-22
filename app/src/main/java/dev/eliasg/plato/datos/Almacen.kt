package dev.eliasg.plato.datos

import android.content.Context
import android.content.SharedPreferences
import dev.eliasg.plato.logica.Actividad
import dev.eliasg.plato.logica.Ancla
import dev.eliasg.plato.logica.Comida
import dev.eliasg.plato.logica.Habito
import dev.eliasg.plato.logica.Lugar
import dev.eliasg.plato.logica.Perfil
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

enum class TipoBloque(val nombre: String) {
    DESPERTAR("Despertar"),
    TRABAJO("Trabajo"),
    ESTUDIO("Estudio"),
    CONCENTRACION("Concentración"),
    EJERCICIO("Ejercicio"),
    DESCANSO("Descanso"),
    DORMIR("Ir a dormir"),
    OTRO("Otro"),
}

enum class Aviso(val nombre: String) { NINGUNO("Sin aviso"), NOTIFICACION("Notificación"), ALARMA("Alarma") }

enum class Reto(val nombre: String, val unidad: String) {
    NINGUNO("Botón", ""),
    PASOS("Caminar", "pasos"),
    SACUDIR("Sacudir", "sacudidas"),
}

data class Bloque(
    val id: String = UUID.randomUUID().toString(),
    val nombre: String,
    val tipo: TipoBloque,
    /** 1 = lunes … 7 = domingo. */
    val dias: Set<Int>,
    val inicio: Int,
    val fin: Int? = null,
    val aviso: Aviso = Aviso.NOTIFICACION,
    val reto: Reto = Reto.NINGUNO,
    val cantidad: Int = 30,
    val noMolestar: Boolean = false,
    val activo: Boolean = true,
)

data class Registro(val comida: Comida, val nombre: String, val kcal: Int, val prot: Int, val hora: Long)

data class Dia(val registros: List<Registro> = emptyList(), val agua: Int = 0)

data class Peso(val fecha: LocalDate, val kg: Double)

/** Cuándo te levantaste y cómo se supo: "alarma" (la apagaste) o "boton" (lo marcaste tú). */
data class Levantado(val ms: Long, val como: String)

/** Todo se guarda en el teléfono, en preferencias privadas de la app. */
class Almacen private constructor(ctx: Context) {
    private val prefs: SharedPreferences = ctx.getSharedPreferences("plato", Context.MODE_PRIVATE)
    private val _version = MutableStateFlow(0)
    /** Cambia cada vez que se guarda algo, para que la interfaz se redibuje. */
    val version: StateFlow<Int> = _version

    private fun guardar(clave: String, valor: String?) {
        prefs.edit().apply { if (valor == null) remove(clave) else putString(clave, valor) }.apply()
        _version.value++
    }

    // ---------- Perfil ----------

    fun perfil(): Perfil? = prefs.getString("perfil", null)?.let {
        val j = JSONObject(it)
        Perfil(
            hombre = j.getBoolean("hombre"),
            edad = j.getInt("edad"),
            altura = j.getInt("altura"),
            peso = j.getDouble("peso"),
            actividad = Actividad.valueOf(j.getString("actividad")),
            despertar = j.getInt("despertar"),
            dormir = j.getInt("dormir"),
            pesoInicial = j.optDouble("pesoInicial", j.getDouble("peso")),
        )
    }

    fun guardarPerfil(p: Perfil) = guardar(
        "perfil",
        JSONObject()
            .put("hombre", p.hombre).put("edad", p.edad).put("altura", p.altura).put("peso", p.peso)
            .put("actividad", p.actividad.name).put("despertar", p.despertar).put("dormir", p.dormir)
            .put("pesoInicial", p.pesoInicial).toString(),
    )

    // ---------- Horas fijas de comida ----------

    fun fijas(): Map<Comida, Int> = prefs.getString("fijas", null)?.let { s ->
        val j = JSONObject(s)
        j.keys().asSequence().mapNotNull { k -> runCatching { Comida.valueOf(k) to j.getInt(k) }.getOrNull() }.toMap()
    } ?: emptyMap()

    fun guardarFijas(f: Map<Comida, Int>) =
        guardar("fijas", JSONObject().apply { f.forEach { (k, v) -> put(k.name, v) } }.toString())

    // ---------- Agenda ----------

    fun bloques(): List<Bloque> = prefs.getString("bloques", null)?.let { s ->
        val a = JSONArray(s)
        (0 until a.length()).map { i ->
            val j = a.getJSONObject(i)
            val dias = j.getJSONArray("dias")
            Bloque(
                id = j.getString("id"),
                nombre = j.getString("nombre"),
                tipo = TipoBloque.valueOf(j.getString("tipo")),
                dias = (0 until dias.length()).map { dias.getInt(it) }.toSet(),
                inicio = j.getInt("inicio"),
                fin = if (j.has("fin") && !j.isNull("fin")) j.getInt("fin") else null,
                aviso = Aviso.valueOf(j.getString("aviso")),
                reto = Reto.valueOf(j.getString("reto")),
                cantidad = j.getInt("cantidad"),
                noMolestar = j.optBoolean("noMolestar"),
                activo = j.optBoolean("activo", true),
            )
        }.sortedBy { it.inicio }
    } ?: emptyList()

    fun guardarBloques(lista: List<Bloque>) = guardar("bloques", JSONArray().apply {
        lista.forEach { b ->
            put(
                JSONObject()
                    .put("id", b.id).put("nombre", b.nombre).put("tipo", b.tipo.name)
                    .put("dias", JSONArray(b.dias.sorted())).put("inicio", b.inicio).put("fin", b.fin ?: JSONObject.NULL)
                    .put("aviso", b.aviso.name).put("reto", b.reto.name).put("cantidad", b.cantidad)
                    .put("noMolestar", b.noMolestar).put("activo", b.activo),
            )
        }
    }.toString())

    fun guardarBloque(b: Bloque) = guardarBloques(bloques().filter { it.id != b.id } + b)
    fun borrarBloque(id: String) = guardarBloques(bloques().filter { it.id != id })

    // ---------- Rutinas ----------

    fun habitos(): List<Habito> = prefs.getString("habitos", null)?.let { s ->
        val a = JSONArray(s)
        (0 until a.length()).mapNotNull { i ->
            runCatching {
                val j = a.getJSONObject(i)
                val dias = j.getJSONArray("dias")
                Habito(
                    id = j.getString("id"),
                    nombre = j.getString("nombre"),
                    ancla = Ancla.valueOf(j.getString("ancla")),
                    minutos = j.getInt("minutos"),
                    dias = (0 until dias.length()).map { dias.getInt(it) }.toSet(),
                    avisar = j.optBoolean("avisar", true),
                    activo = j.optBoolean("activo", true),
                )
            }.getOrNull()
        }
    } ?: emptyList()

    fun guardarHabitos(lista: List<Habito>) = guardar("habitos", JSONArray().apply {
        lista.forEach { h ->
            put(
                JSONObject()
                    .put("id", h.id).put("nombre", h.nombre).put("ancla", h.ancla.name).put("minutos", h.minutos)
                    .put("dias", JSONArray(h.dias.sorted())).put("avisar", h.avisar).put("activo", h.activo),
            )
        }
    }.toString())

    fun guardarHabito(h: Habito) {
        val lista = habitos()
        guardarHabitos(if (lista.any { it.id == h.id }) lista.map { if (it.id == h.id) h else it } else lista + h)
    }

    fun borrarHabito(id: String) = guardarHabitos(habitos().filter { it.id != id })

    /** Rutinas cumplidas en una fecha: id → cuándo se marcó (ms). */
    fun hechos(fecha: LocalDate): Map<String, Long> = prefs.getString("hechos:$fecha", null)?.let { s ->
        val j = JSONObject(s)
        j.keys().asSequence().associateWith { j.getLong(it) }
    } ?: emptyMap()

    /** Marca (o desmarca con null) una rutina como hecha. */
    fun marcar(fecha: LocalDate, id: String, cuando: Long?) {
        val m = hechos(fecha).toMutableMap()
        if (cuando == null) m.remove(id) else m[id] = cuando
        guardar("hechos:$fecha", JSONObject().apply { m.forEach { (k, v) -> put(k, v) } }.toString())
    }

    /** Hora real en que te levantaste (al apagar la alarma o con "Ya me levanté"). */
    fun levantado(fecha: LocalDate): Levantado? = prefs.getString("levantado:$fecha", null)?.let {
        val j = JSONObject(it)
        Levantado(j.getLong("ms"), j.optString("como", "boton"))
    }

    fun guardarLevantado(fecha: LocalDate, l: Levantado?) =
        guardar("levantado:$fecha", l?.let { JSONObject().put("ms", it.ms).put("como", it.como).toString() })

    // ---------- Días ----------

    fun dia(fecha: LocalDate): Dia = prefs.getString("dia:$fecha", null)?.let { s ->
        val j = JSONObject(s)
        val r = j.getJSONArray("registros")
        Dia(
            registros = (0 until r.length()).map { i ->
                val x = r.getJSONObject(i)
                Registro(Comida.valueOf(x.getString("comida")), x.getString("nombre"), x.getInt("kcal"), x.optInt("prot"), x.getLong("hora"))
            },
            agua = j.optInt("agua"),
        )
    } ?: Dia()

    fun guardarDia(fecha: LocalDate, d: Dia) = guardar("dia:$fecha", JSONObject().apply {
        put("agua", d.agua)
        put("registros", JSONArray().apply {
            d.registros.forEach {
                put(JSONObject().put("comida", it.comida.name).put("nombre", it.nombre).put("kcal", it.kcal).put("prot", it.prot).put("hora", it.hora))
            }
        })
    }.toString())

    // ---------- Peso ----------

    fun pesos(): List<Peso> = prefs.getString("pesos", null)?.let { s ->
        val a = JSONArray(s)
        (0 until a.length()).map { Peso(LocalDate.parse(a.getJSONObject(it).getString("fecha")), a.getJSONObject(it).getDouble("kg")) }
    } ?: emptyList()

    fun guardarPeso(fecha: LocalDate, kg: Double) {
        val lista = (pesos().filter { it.fecha != fecha } + Peso(fecha, kg)).sortedBy { it.fecha }
        guardar("pesos", JSONArray().apply { lista.forEach { put(JSONObject().put("fecha", it.fecha.toString()).put("kg", it.kg)) } }.toString())
    }

    // ---------- Otros ----------

    var lugar: Lugar
        get() = runCatching { Lugar.valueOf(prefs.getString("lugar", null)!!) }.getOrDefault(Lugar.TIENDA)
        set(v) = guardar("lugar", v.name)

    /** Para restaurar el "No molestar" que había antes de un bloque de concentración. */
    var filtroPrevio: Int
        get() = prefs.getInt("filtroPrevio", -1)
        set(v) { prefs.edit().putInt("filtroPrevio", v).apply() }

    fun borrarTodo() {
        prefs.edit().clear().apply()
        _version.value++
    }

    companion object {
        @Volatile private var instancia: Almacen? = null
        fun de(ctx: Context) = instancia ?: synchronized(this) {
            instancia ?: Almacen(ctx.applicationContext).also { instancia = it }
        }

        /** El "día" empieza a las 2 a. m.: lo que comes a la 1 a. m. cuenta para el día anterior. */
        fun hoy(): LocalDate = LocalDateTime.now().minusHours(2).toLocalDate()

        /**
         * Fecha a la que pertenece un despertar. Levantarse a la 1:30 a. m. cuenta para el día
         * que empieza, no para el anterior (a diferencia de las comidas).
         */
        fun diaDeDespertar(): LocalDate = LocalDate.now()
    }
}
