package com.duoc.syncpass.project.service;

import com.duoc.syncpass.exception.ConflictException;
import com.duoc.syncpass.exception.RecordNotFoundException;
import com.duoc.syncpass.model.Project;
import com.duoc.syncpass.model.enums.ProjectStatus;
import com.duoc.syncpass.project.dto.ProjectRequest;
import com.duoc.syncpass.repository.EventRepository;
import com.duoc.syncpass.repository.ProjectRepository;
import com.duoc.syncpass.sync.dto.ProjectDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Fichas de proyectos que gestiona el Docente / Coordinador(a) (caso §3.1). */
@Service
public class ProjectService {

    private final ProjectRepository proyectoRepository;
    private final EventRepository eventoRepository;

    public ProjectService(ProjectRepository proyectoRepository, EventRepository eventoRepository) {
        this.proyectoRepository = proyectoRepository;
        this.eventoRepository = eventoRepository;
    }

    @Transactional
    public ProjectDto crear(ProjectRequest req) {
        Project proyecto = new Project();
        aplicar(proyecto, req);
        return ProjectDto.de(proyectoRepository.saveAndFlush(proyecto));
    }

    @Transactional
    public ProjectDto actualizar(Long id, ProjectRequest req) {
        Project proyecto = buscar(id);
        aplicar(proyecto, req);
        return ProjectDto.de(proyectoRepository.saveAndFlush(proyecto));
    }

    /** Un proyecto con eventos no se elimina: habría que decidir qué pasa con sus asistencias. */
    @Transactional
    public void eliminar(Long id) {
        Project proyecto = buscar(id);
        if (eventoRepository.existsByProyectoId(id)) {
            throw new ConflictException("El proyecto tiene eventos; elimínalos primero");
        }
        proyectoRepository.delete(proyecto);
    }

    private Project buscar(Long id) {
        return proyectoRepository.findById(id)
                .orElseThrow(() -> new RecordNotFoundException("El proyecto no existe"));
    }

    private static void aplicar(Project p, ProjectRequest req) {
        p.setTitulo(req.getTitulo().trim());
        p.setDescripcion(req.getDescripcion());
        p.setAreaTematica(req.getAreaTematica().trim());
        p.setUnidadVecinal(req.getUnidadVecinal().trim());
        p.setFechaInicio(req.getFechaInicio());
        p.setFechaTermino(req.getFechaTermino());
        p.setEstado(req.getEstado() != null ? req.getEstado() : ProjectStatus.PLANIFICADO);
    }
}
