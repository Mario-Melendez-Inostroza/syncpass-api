package com.duoc.syncpass;

import com.duoc.syncpass.model.enums.ProjectStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class ProjectStatusTest {

    @Test
    void tieneLosTresEstadosEnOrden() {
        assertArrayEquals(
                new ProjectStatus[]{ProjectStatus.PLANIFICADO, ProjectStatus.EN_CURSO, ProjectStatus.CERRADO},
                ProjectStatus.values());
    }
}

