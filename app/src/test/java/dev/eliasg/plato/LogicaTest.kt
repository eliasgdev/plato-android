package dev.eliasg.plato

import dev.eliasg.plato.alarma.Programador
import dev.eliasg.plato.logica.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDateTime

class LogicaTest {
    private val perfil = Perfil(hombre = true, edad = 20, altura = 175, peso = 105.0, actividad = Actividad.SEDENTARIO, despertar = 360, dormir = 1380)

    @Test fun planConDeficitModerado() {
        val p = plan(perfil)
        assertTrue(p.meta <= p.gasto - 400 && p.meta >= 1500)
        assertTrue(p.ritmo in 0.3..0.7)
        assertTrue(p.proteina < 105 * 1.6)
        assertEquals(1200, plan(Perfil(false, 50, 150, 50.0, Actividad.SEDENTARIO, 360, 1380)).meta)
    }

    @Test fun horas() {
        assertEquals("1:05 p. m.", hora12(13 * 60 + 5))
        assertEquals("12:00 a. m.", hora12(0))
        assertEquals("00:30", hora(1470))
    }

    @Test fun horarioNormal() {
        val h = horario(360, 1380, 2000)
        assertEquals(listOf(Comida.DESAYUNO, Comida.MEDIAMANANA, Comida.ALMUERZO, Comida.ONCES, Comida.CENA), h.map { it.comida })
        assertEquals("06:30", hora(h.first().min))
        assertEquals("20:00", hora(h.last().min))
        assertTrue(kotlin.math.abs(h.sumOf { it.kcal } - 2000) <= 30)
    }

    @Test fun horarioMadrugador() {
        // Se levanta a las 3 a. m. y se duerme a las 11 p. m.
        val h = horario(180, 1380, 2000)
        assertEquals("03:30", hora(h.first().min))
        assertEquals("20:00", hora(h.last().min))
        assertTrue(h.zipWithNext().all { (a, b) -> b.min > a.min })
    }

    @Test fun horarioCruzaMedianoche() {
        val h = horario(540, 60, 2000)
        assertEquals("22:00", hora(h.last().min))
    }

    @Test fun horasFijas() {
        val h = horario(360, 1320, 2000, mapOf(Comida.ALMUERZO to 780))
        assertEquals(780, h.first { it.comida == Comida.ALMUERZO }.min)
    }

    @Test fun presupuestoSeAchica() {
        val h = horario(360, 1380, 2000)
        val normal = presupuesto(h, Comida.ALMUERZO, emptyMap(), 2000)
        val pasado = presupuesto(h, Comida.ALMUERZO, mapOf(Comida.DESAYUNO to 1000), 2000)
        assertEquals(h.first { it.comida == Comida.ALMUERZO }.kcal, normal)
        assertTrue(pasado < normal)
        assertTrue(presupuesto(h, Comida.CENA, mapOf(Comida.DESAYUNO to 3000), 2000) >= 120)
    }

    @Test fun recomendacionesParaTodo() {
        for (l in Lugar.entries) for (t in TipoComida.entries) {
            val r = recomendar(l, t, 500)
            assertTrue("sin opciones $l/$t", r.isNotEmpty())
            assertTrue(r.all { l in it.opcion.lugares && t in it.opcion.tipos })
        }
        assertEquals(OPCIONES.size, OPCIONES.map { it.id }.toSet().size)
    }

    private val h = 3600_000L
    private val m = 60_000L

    @Test fun suenoSimple() {
        // Pantalla prendida hasta las 23:00, apagada hasta las 3:00.
        val e = detectarSueno(listOf(Encendido(20 * h, 23 * h), Encendido(27 * h, 28 * h)))
        assertEquals(1, e.size)
        assertEquals(240, e[0].minutos)
    }

    @Test fun suenoConMiradaRapida() {
        // Mira la hora 2 min a la 1 a. m.: sigue siendo un solo sueño.
        val e = detectarSueno(listOf(Encendido(20 * h, 23 * h), Encendido(25 * h, 25 * h + 2 * m), Encendido(30 * h, 31 * h)))
        assertEquals(1, e.size)
        assertEquals(7 * 60, e[0].minutos)
    }

    @Test fun siestaCortaNoEsSueno() {
        val e = detectarSueno(listOf(Encendido(10 * h, 13 * h), Encendido(14 * h, 15 * h)))
        assertTrue(e.isEmpty())
    }

    @Test fun proximaAlarma() {
        val lunes8 = LocalDateTime.of(2026, 11, 23, 8, 0) // lunes
        assertEquals(LocalDateTime.of(2026, 11, 24, 3, 0), Programador.proxima(180, (1..5).toSet(), lunes8))
        // Viernes en la noche: la siguiente entre semana es el lunes.
        val viernes = LocalDateTime.of(2026, 11, 27, 22, 0)
        assertEquals(LocalDateTime.of(2026, 11, 30, 3, 0), Programador.proxima(180, (1..5).toSet(), viernes))
        assertNull(Programador.proxima(180, emptySet(), lunes8))
    }
}
