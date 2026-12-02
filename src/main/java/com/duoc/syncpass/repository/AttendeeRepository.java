package com.duoc.syncpass.repository;

import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.attendee.dto.AttendeeRowDto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AttendeeRepository extends JpaRepository<Attendee, Long> {

    List<Attendee> findByActualizadoEnGreaterThanEqual(Instant desde);

    Optional<Attendee> findByUuid(String uuid);

    /** El asistente de una cuenta (grupo ASISTENTE), por el sub de Cognito. */
    Optional<Attendee> findByUsuarioSub(String usuarioSub);

    /** La lista del coordinador: cada asistente con en cuántos eventos fue marcado. */
    @Query("select new com.duoc.syncpass.attendee.dto.AttendeeRowDto(a.id, a.codigo, a.tipo, a.estadoInscripcion, count(s.id), "
            + "case when a.uuid is null then false else true end) "
            + "from Attendee a left join Attendance s on s.asistente = a "
            + "group by a.id, a.codigo, a.tipo, a.estadoInscripcion, a.uuid order by a.codigo")
    List<AttendeeRowDto> listarConAsistencias();
}
