package com.duoc.syncpass.report.dto;

import com.duoc.syncpass.sync.dto.CommentDto;
import com.duoc.syncpass.sync.dto.ProjectDto;

import java.time.Instant;
import java.util.List;

/** Informe de impacto consolidado (caso §2.2 punto 4 y §2.4: informes automáticos de cierre). */
public final class ReportDtos {

    private ReportDtos() {
    }

    /**
     * Un evento del informe.
     *
     * @param tasaRespuesta encuestas recibidas sobre asistentes marcados (0 a 1); null si nadie marcó.
     * @param quorumCumplido null si el evento no define un quórum mínimo.
     */
    public record EventReport(
            Long eventoId,
            String nombre,
            Instant fechaHoraProgramada,
            Integer cuposMaximos,
            Integer quorumMinimo,
            Boolean quorumCumplido,
            long totalMarcados,
            long validas,
            long fueraDeRadio,
            long sinUbicacion,
            long encuestasRecibidas,
            Double tasaRespuesta,
            Double satisfaccionPromedio,
            Double utilidadPromedio,
            List<CommentDto> comentarios) {
    }

    /**
     * Totales de un proyecto o de todo el informe.
     *
     * @param asistentesUnicos personas distintas que asistieron a al menos un evento.
     * @param eventosConQuorumMinimo cuántos eventos definen un mínimo; solo esos cuentan para "cumplidos".
     */
    public record Totals(
            int eventos,
            int eventosConQuorumMinimo,
            int eventosQuorumCumplido,
            long totalMarcados,
            long asistentesUnicos,
            long encuestasRecibidas,
            Double tasaRespuesta,
            Double satisfaccionPromedio,
            Double utilidadPromedio) {
    }

    public record ProjectReport(ProjectDto proyecto, List<EventReport> eventos, Totals totales) {
    }

    public record ReportResponse(Instant generadoEn, List<ProjectReport> proyectos, Totals totales) {
    }
}
