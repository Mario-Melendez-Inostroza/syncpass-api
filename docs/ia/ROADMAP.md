# Roadmap

Estado real del proyecto. La IA debe actualizar este archivo al cerrar cada fase y no marcar como hecho lo que no se probó.

Leyenda: ✅ hecho y verificado con pruebas · 🟡 hecho, falta probar en dispositivo o entorno real · ⬜ pendiente

| Fase | Contenido | Estado |
|---|---|---|
| 0 | Análisis del caso: roles, datos, restricciones y arquitectura | ✅ |
| 1 | Backend base: contrato `{success, data, message}`, login y renovación de token contra Cognito | ✅ |
| 2 | Dominio y sincronización: catálogo, asistencias y encuestas por lotes, idempotencia, quórum | ✅ |
| 3 | App Android offline-first: Room, WorkManager, QR, GPS referencial, encuesta | ✅ pruebas · 🟡 teléfono |
| 4 | Panel web del coordinador: login, eventos, quórum en vivo | ✅ |
| 5 | Gestión: CRUD de proyectos, eventos y asistentes, CSV, informes de impacto, quórum mínimo | ✅ |
| 6 | Alta de asistentes en terreno (sin inscripción previa) | ✅ pruebas · 🟡 teléfono |
| 7 | Despliegue en AWS: EC2, API Gateway con authorizer JWT, Cognito, Supabase | ✅ |
| 8 | Rol ASISTENTE: registro, talleres, inscripción con cupos y credencial QR | ✅ (probado contra el API Gateway) · 🟡 app en teléfono |
| 9 | Mantenedores del coordinador en la app (proyectos, eventos, asistentes) | ✅ pruebas · 🟡 teléfono |
| 10 | Identidad visual de la app (paleta de marca, modo oscuro opcional) | 🟡 falta verla en teléfono |
| 11 | Integración continua con GitHub Actions (API y web) | ✅ corriendo en verde en cada push y Pull Request |
| 12 | Documentación para la defensa y archivos de contexto para la IA | ✅ |

## Pendiente

- ⬜ Probar en teléfono real: asistente, mantenedores, ícono y apariencia (la migración de Room ya pasó en emulador).
- ⬜ Medir las metas del caso (tiempo de registro, tasa de respuesta); hoy son objetivos.
- ⬜ Horas de participación por estudiante (la lista de quién asistió ya existe en `GET /api/eventos/{id}/asistencias`; las horas necesitan decidir el modelo de datos).
- ✅ Recuperar contraseña (`/api/auth/olvide-contrasena/*`, 8 pruebas; la pantalla está en la web). Sin probar contra el backend real: el estudiante decidió no hacerlo.
- ✅ Quórum mínimo visible en la app.
- ✅ Validar `token_use` y `client_id` del token (el access token de Cognito no lleva `aud`): solo se aceptan access tokens de esta aplicación. ✅ **Desplegado** en la EC2 el 1-dic (JAR anterior en `/opt/syncpass/syncpass.jar.anterior`).
- ✅ Cerrar `/api/auth/registro`: ahora exige un COORDINADOR. ✅ **Desplegado** el 1-dic; sin token responde 401 por el Gateway.
- ⬜ Puerto 8080 de la EC2 abierto al mundo (decisión: mantener la arquitectura del profesor; mejora futura: VPC Link). Ver `AUDITORIA_GENERAL.md` §9 ter.
- ⬜ Un correo inexistente en la recuperación responde 404 (permite saber qué correos existen; riesgo bajo).
- ⬜ Propagar borrados del catálogo a los teléfonos ya sincronizados.
