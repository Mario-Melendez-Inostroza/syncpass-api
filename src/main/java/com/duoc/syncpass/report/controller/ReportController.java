package com.duoc.syncpass.report.controller;

import com.duoc.syncpass.common.dto.ApiResponse;
import com.duoc.syncpass.report.dto.ReportDtos.ReportResponse;
import com.duoc.syncpass.report.service.ReportService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Informes de impacto para el Docente / Coordinador(a). El acceso por rol (COORDINADOR) se declara en SecurityConfig. */
@RestController
@RequestMapping("/api/informes")
public class ReportController {

    private final ReportService informeService;

    public ReportController(ReportService informeService) {
        this.informeService = informeService;
    }

    /** Sin {@code proyectoId} devuelve todos los proyectos. */
    @GetMapping
    public ResponseEntity<ApiResponse<ReportResponse>> informe(
            @RequestParam(value = "proyectoId", required = false) Long proyectoId) {
        return ResponseEntity.ok(ApiResponse.ok(informeService.generar(proyectoId), "Informe de impacto"));
    }
}
