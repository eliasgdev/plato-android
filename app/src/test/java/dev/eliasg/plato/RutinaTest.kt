package dev.eliasg.plato

import dev.eliasg.plato.logica.Ancla
import dev.eliasg.plato.logica.Habito
import dev.eliasg.plato.logica.minutoHabito
import dev.eliasg.plato.logica.racha
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class RutinaTest {
    private val banarse = Habito(nombre = "Bañarme", ancla = Ancla.DESPERTAR, minutos = 20)

    @Test fun `la rutina de la mañana se corre si te levantas tarde`() {
        assertEquals(3 * 60 + 20, minutoHabito(banarse, despertar = 3 * 60, dormir = 21 * 60))
        assertEquals(5 * 60 + 20, minutoHabito(banarse, despertar = 5 * 60, dormir = 21 * 60))
    }

    @Test fun `antes de dormir cruza la medianoche`() {
        val dientes = Habito(nombre = "Dientes", ancla = Ancla.DORMIR, minutos = 30)
        assertEquals(20 * 60 + 30, minutoHabito(dientes, 3 * 60, 21 * 60))
        assertEquals(1440 + 30, minutoHabito(dientes, 7 * 60, 60))
    }

    @Test fun `hora fija de madrugada antes de levantarse sigue siendo hoy`() {
        val med = Habito(nombre = "Medicamento", ancla = Ancla.FIJA, minutos = 2 * 60 + 30)
        assertEquals(150, minutoHabito(med, 3 * 60, 21 * 60))
        assertEquals(1440 + 150, minutoHabito(med, 9 * 60, 23 * 60))
    }

    @Test fun `la racha no se rompe por lo que falta hoy ni por días que no tocan`() {
        val hoy = LocalDate.of(2026, 11, 22) // domingo
        val entreSemana = banarse.copy(dias = (1..5).toSet())
        val hechos = setOf(hoy.minusDays(2), hoy.minusDays(3), hoy.minusDays(4))
        assertEquals(3, racha(entreSemana, hoy) { it in hechos })
        assertEquals(0, racha(banarse, hoy) { it in hechos })
        assertEquals(1, racha(banarse, hoy) { it == hoy })
    }
}
