package com.duoc.syncpass.sync;

import com.duoc.syncpass.model.Attendance;
import com.duoc.syncpass.model.Attendee;
import com.duoc.syncpass.model.Survey;
import com.duoc.syncpass.model.Event;
import com.duoc.syncpass.model.Project;
import com.duoc.syncpass.model.enums.EnrollmentStatus;
import com.duoc.syncpass.model.enums.ProjectStatus;
import com.duoc.syncpass.model.enums.ValidationStatus;
import com.duoc.syncpass.model.enums.ParticipantType;

import java.time.Instant;
import java.time.LocalDate;

/** Entidades ficticias (sin guardar). Todo dato es inventado: el caso prohíbe datos personales (§5.1). */
final class SyncFixtures {

    static final double LAT_RECINTO = -33.5121;
    static final double LON_RECINTO = -70.6003;

    private SyncFixtures() {
    }

    static Project proyecto() {
        Project p = new Project();
        p.setTitulo("Alfabetización digital");
        p.setDescripcion("Proyecto ficticio de prueba");
        p.setAreaTematica("tecnologia");
        p.setUnidadVecinal("UV-12");
        p.setFechaInicio(LocalDate.of(2026, 8, 1));
        p.setFechaTermino(LocalDate.of(2026, 12, 15));
        p.setEstado(ProjectStatus.EN_CURSO);
        return p;
    }

    static Event evento(Project proyecto) {
        Event e = new Event();
        e.setProyecto(proyecto);
        e.setNombre("Taller de correo electrónico");
        e.setFechaHoraProgramada(Instant.parse("2026-10-28T15:00:00Z"));
        e.setCuposMaximos(30);
        e.setRecinto("Sede UV-12");
        e.setLatitud(LAT_RECINTO);
        e.setLongitud(LON_RECINTO);
        e.setRadioMetros(200);
        return e;
    }

    static Attendee asistente(String codigo) {
        Attendee a = new Attendee();
        a.setCodigo(codigo);
        a.setTipo(ParticipantType.VECINO);
        a.setEstadoInscripcion(EnrollmentStatus.INSCRITO);
        return a;
    }

    static Attendance asistencia(String uuid, Event evento, Attendee asistente) {
        Attendance a = new Attendance();
        a.setUuid(uuid);
        a.setEvento(evento);
        a.setAsistente(asistente);
        a.setMarcadoEn(Instant.parse("2026-10-28T15:04:11Z"));
        a.setEstadoValidacion(ValidationStatus.SIN_UBICACION);
        a.setRegistradoPorSub("sub-de-prueba");
        a.setRecibidoEn(Instant.now());
        return a;
    }

    static Survey encuesta(String uuid, Attendance asistencia) {
        Survey e = new Survey();
        e.setUuid(uuid);
        e.setAsistencia(asistencia);
        e.setSatisfaccion(5);
        e.setUtilidad(4);
        e.setComentarios("Muy útil");
        e.setEnviadaEn(Instant.parse("2026-10-28T16:10:00Z"));
        e.setRecibidaEn(Instant.now());
        return e;
    }
}
