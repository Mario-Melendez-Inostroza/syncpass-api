package com.duoc.syncpass.repository;

import com.duoc.syncpass.model.Event;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface EventRepository extends JpaRepository<Event, Long> {

    /** Carga el proyecto junto con el evento: el DTO expone proyectoId y se arma fuera de la sesión. */
    @EntityGraph(attributePaths = "proyecto")
    List<Event> findByActualizadoEnGreaterThanEqual(Instant desde);

    @Override
    @EntityGraph(attributePaths = "proyecto")
    List<Event> findAll();

    boolean existsByProyectoId(Long proyectoId);

    List<Event> findByProyectoIdOrderByFechaHoraProgramadaAsc(Long proyectoId);
}
