package com.duoc.syncpass.repository;

import com.duoc.syncpass.model.Project;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface ProjectRepository extends JpaRepository<Project, Long> {

    /** >= y no >: el cliente guarda servidorEn y lo reenvía; una fila escrita en ese mismo instante no debe perderse. */
    List<Project> findByActualizadoEnGreaterThanEqual(Instant desde);
}
