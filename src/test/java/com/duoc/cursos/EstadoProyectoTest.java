package com.duoc.cursos;

import com.duoc.cursos.model.enums.EstadoProyecto;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class EstadoProyectoTest {

    @Test
    void tieneLosTresEstadosEnOrden() {
        assertArrayEquals(
                new EstadoProyecto[]{EstadoProyecto.PLANIFICADO, EstadoProyecto.EN_CURSO, EstadoProyecto.CERRADO},
                EstadoProyecto.values());
    }
}

