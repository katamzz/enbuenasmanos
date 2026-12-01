# En Buenas Manos · Sprint 3 (versión final)

Cuidadores verificados para adultos mayores.

**Meta del Sprint 3:** cerrar el ciclo del cuidado. El sistema avisa si una dosis no se registra a tiempo, el cuidador puede reportar una novedad urgente, la familia califica al cuidador y paga el turno, y el Administrador ve los reportes y maneja las tarifas.

### Qué cambió frente al Sprint 2

- **Sin capa `service`:** como pidió el profesor, ya no hay archivos `*Service.java`. La lógica quedó repartida así:
  - **Reglas de negocio en las entidades** (`Turno.solicitar`, `Turno.asignar`, `EntradaBitacora.nueva`, `Calificacion.de`, `Pago.reportarNequi`…). Así se prueban sin base de datos ni mocks.
  - **Consultas en los repositorios** de Spring Data JPA (con métodos `default` cuando hace falta, como `TurnoRepository.choques` o `MovimientoRepository.registrar` para la auditoría).
  - **Los controladores** coordinan: buscan con el repositorio, llaman la regla de la entidad y guardan.
  - La revisión automática de dosis es un `@Component` programado en el paquete `tareas`.
- **Alertas (HU-14 y HU-15):** dosis sin registrar a los 30 minutos y novedades urgentes, con el contacto de emergencia.
- **Calificaciones (HU-16):** de 1 a 5 estrellas por turno finalizado; si el promedio de las últimas 5 baja de 3, el cuidador pasa a revisión.
- **Pagos (HU-17):** Nequi con referencia que verifica el Coordinador, o efectivo.
- **Reportes y tarifas (HU-18):** turnos cubiertos, cumplimiento de medicamentos, calificaciones por cuidador e ingresos.
- **Migración `V5`:** tablas `alertas`, `calificaciones`, `pagos` y `tarifas`, con restricciones en la base y RLS.

## Arquitectura y restricciones del curso

- **Cliente-servidor:** una sola aplicación Spring Boot (monolito). El navegador pide páginas y el servidor responde con HTML generado por Thymeleaf.
- **Sin microservicios** y **sin API REST:** todos los controladores son `@Controller` que devuelven vistas; no hay endpoints JSON.
- **Base de datos:** PostgreSQL (Supabase). No se usa H2 ni MongoDB.
- **Duración:** tres sprints de una semana (del 11 de noviembre al 1 de diciembre de 2026).
- **Publicada en:** https://enbuenasmanos.onrender.com (Render, plan gratis; si nadie la usa en 15 minutos se duerme y la primera visita tarda cerca de un minuto). El `Dockerfile` solo empaqueta esta misma aplicación para Render: sigue siendo un único servidor, no microservicios.

## 1. Crear la base de datos en Supabase (una sola vez)

1. Entra a **https://supabase.com**, crea una cuenta y dale **New project**.
2. Llena los datos:
   - **Name:** `en-buenas-manos`.
   - **Database Password:** inventa una contraseña y **guárdala**.
   - **Region:** *South America (São Paulo)*, que es la más cercana.
3. Espera uno o dos minutos a que el proyecto quede listo.
4. Arriba dale **Connect** y en la pestaña **Connection String** elige:
   - **Type:** `JDBC`
   - **Method:** `Session pooler` (funciona con cualquier internet; la conexión directa necesita IPv6).
5. Copia la cadena que aparece. Se ve así:

   ```
   jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?user=postgres.abcdxyz&password=[YOUR-PASSWORD]
   ```

## 2. Conectar el proyecto

1. En la carpeta del proyecto, la misma del `pom.xml`, copia el archivo `.env.example` y ponle de nombre **`.env`**.
2. Llénalo con los datos de la cadena del paso anterior, separados así:

   ```properties
   DB_URL=jdbc:postgresql://aws-0-sa-east-1.pooler.supabase.com:5432/postgres?sslmode=require
   DB_USER=postgres.abcdxyz
   DB_PASSWORD=la-contrasena-que-guardaste
   ```

   - `DB_URL`: todo lo que va antes del `?user=`, más `?sslmode=require` al final.
   - `DB_USER`: lo que dice después de `user=`. Incluye el punto y la referencia del proyecto.
   - `DB_PASSWORD`: la contraseña del paso 1, sin corchetes.

> El archivo `.env` tiene la contraseña: está en el `.gitignore` y **no se sube a GitHub**.

## 3. Abrirlo en Spring Tools

1. Descomprime la carpeta `enbuenasmanos` en tu workspace.
2. Ve a **File > Import > Maven > Existing Maven Projects**, elige la carpeta y dale **Finish**. Espera a que descargue las dependencias.
3. Clic derecho en el proyecto > **Run As > Spring Boot App**.
4. En la consola verás que Flyway aplicó las migraciones. Si las tablas ya estaban creadas en Supabase, las marca como aplicadas (*baseline*) y no las vuelve a crear.
5. Abre **http://localhost:8080**.

La primera vez la aplicación llena la base con datos de prueba. Para verlos, entra a Supabase > **Table Editor**.

Para empezar de cero:

1. En Supabase > **SQL Editor**, ejecuta `drop schema public cascade; create schema public;`.
2. Vuelve a correr la aplicación.

## 4. Usuarios de prueba (datos ficticios)

Contraseña de todos: `Prueba2026*`. En la pantalla de inicio de sesión puedes tocar un usuario para llenar el correo.

| Correo | Rol | Para probar |
|---|---|---|
| familiar@enbuenasmanos.co | Familiar | Ver la bitácora en vivo, pedir y cancelar turnos, ver alertas, calificar y reportar un pago Nequi. PIN de la ficha de Rosa: `1234` |
| sandra@enbuenasmanos.co | Cuidadora | Tiene un turno **en curso**: escribir en la bitácora (también una novedad urgente) y registrar la salida |
| jorge@enbuenasmanos.co | Cuidador | Tiene un turno **asignado** por confirmar. Tiene una calificación de 2 estrellas: está **en revisión** |
| coordinador@enbuenasmanos.co | Coordinador | Asignar turnos, verificar cuidadores, atender alertas, verificar pagos y revisar a Jorge |
| admin@enbuenasmanos.co | Administrador | Reportes, tarifas, usuarios y auditoría |
| cuidador@enbuenasmanos.co | Cuidador | Perfil pendiente, todavía sin documentos |

**Prueba del tiempo real:**

1. Abre dos ventanas: una normal con `familiar@` y otra de incógnito con `sandra@`.
2. Sandra escribe en la bitácora.
3. A los pocos segundos la página de la familia se actualiza sola y aparece la entrada.

**Prueba de la alerta urgente:**

1. Con `sandra@`, en el turno en curso, elige **Novedad**, marca **Es urgente** y registra.
2. Con `coordinador@`, el menú muestra el contador rojo en **Alertas**. Atiéndela con una nota.
3. Con `familiar@`, la alerta aparece en **Alertas** y en el detalle del turno, ya atendida.

## 5. Historias de usuario

### Sprint 3 (nuevas)

| HU | Qué hace | Dónde |
|---|---|---|
| HU-14 | Si una dosis no se registra 30 minutos después de su hora, se crea una alerta para la familia y la coordinación (se revisa cada minuto) | `tareas/RevisionDosis` · `/coordinador/alertas` |
| HU-15 | El cuidador marca una novedad como urgente y la alerta llega de inmediato con el contacto de emergencia | Bitácora del cuidador · `/familiar/alertas` |
| HU-16 | La familia califica al cuidador de 1 a 5 una vez por turno finalizado; con menos de 3 debe comentar. Si el promedio de las últimas 5 es menor que 3, pasa a revisión | Detalle del turno · `/coordinador/revisiones` |
| HU-17 | Pago por Nequi (la familia reporta la referencia y el Coordinador la verifica) o en efectivo (lo registra el Coordinador) | Detalle del turno · `/coordinador/pagos` |
| HU-18 | Reportes por periodo y manejo de usuarios internos y tarifas | `/admin/reportes` · `/admin/usuarios` · `/admin/tarifas` |

### Sprint 2

| HU | Qué hace | Dónde |
|---|---|---|
| HU-08 | La familia solicita un turno de 4, 8 o 12 horas | `/familiar/turnos/nuevo` |
| HU-09 | El coordinador asigna un cuidador verificado, sin cruces y con 8 horas de descanso. La tabla muestra quién está libre y con qué turno choca cada uno | `/coordinador/turnos` |
| HU-10 | El cuidador confirma el turno, registra su llegada (desde 30 minutos antes) y su salida | `/cuidador/turnos` |
| HU-11 | El cuidador escribe en la bitácora: medicamento de la lista programada, comida, estado de ánimo o novedad. Las correcciones son entradas nuevas | Detalle del turno del cuidador |
| HU-12 | La familia ve la bitácora casi en tiempo real: la página se recarga sola cada 5 segundos mientras el turno está activo | `/familiar/turnos/{id}` |
| HU-13 | La familia cancela un turno. Es sin costo hasta 24 horas antes y con costo después | Detalle del turno de la familia |

### Sprint 1

| HU | Qué hace | Dónde |
|---|---|---|
| HU-01 | El familiar se registra y acepta el tratamiento de datos sensibles | `/registro` |
| HU-02 | Iniciar y cerrar sesión con correo y contraseña (BCrypt) | `/login` |
| HU-03 | Cada rol ve solo su menú y sus páginas | `SecurityConfig` |
| HU-04 | Ficha del adulto mayor | `/familiar/adultos` |
| HU-05 | Medicamentos con dosis y horas | Detalle de la ficha |
| HU-06 | El cuidador sube cédula, certificado y referencias | `/cuidador/perfil` |
| HU-07 | El coordinador verifica, rechaza o suspende cuidadores | `/coordinador/cuidadores` |

## 6. Reglas de negocio

- **RN-01:** solo se asignan turnos a cuidadores en estado VERIFICADO.
- **RN-02:** un cuidador no puede tener dos turnos cruzados y debe descansar al menos 8 horas entre uno y otro. Para que dos coordinadores no puedan asignarle turnos cruzados al mismo tiempo, la validación y la asignación se hacen en una sola transacción con la fila del cuidador bloqueada (`SELECT … FOR UPDATE`). Esto corresponde al ADR-003.
- **RN-03:** el turno avanza SOLICITADO → ASIGNADO → CONFIRMADO → EN_CURSO → FINALIZADO. Solo pasa a CANCELADO antes de iniciar.
- **RN-04:** solo el cuidador asignado escribe en la bitácora, y solo con el turno EN_CURSO.
- **RN-06:** la bitácora es inalterable, y está protegida en tres niveles:
  - El repositorio no tiene métodos para editar ni borrar.
  - La entidad es `@Immutable`.
  - Un **trigger en PostgreSQL** rechaza cualquier `UPDATE` o `DELETE`, incluso si alguien entra directo a Supabase.

  Cada entrada guarda la hora del servidor. Esto corresponde al ADR-002.
- **RN-05:** dosis sin registrar 30 minutos después de su hora → alerta (una sola por dosis; un índice único en la base lo garantiza).
- **RN-07:** una novedad urgente avisa de inmediato a la familia y a la coordinación, con el contacto de emergencia.
- **RN-08:** una calificación por turno finalizado, de 1 a 5. Promedio de las últimas 5 menor que 3 → revisión del Coordinador.
- **RN-09:** la familia cancela sin costo hasta 24 horas antes; después se cobra el 50 %. El pago es por Nequi (referencia verificada) o en efectivo.
- **RN-10:** el cuidador ve las condiciones, las alergias y los medicamentos solo con el turno en curso. La familia solo ve los turnos de sus adultos mayores.

Los valores (8 horas, 24 horas, 30 minutos, 5 segundos, 3 estrellas, 50 %) se cambian en `application.properties`, en la sección `ebm.reglas`.

## 7. Seguridad de la base

- La migración `V3` activa **Row Level Security** en todas las tablas y no crea ninguna política, así que solo la aplicación (conectada directo a PostgreSQL) puede leer y escribir los datos.
- Las contraseñas de los usuarios se guardan cifradas con BCrypt.

## 8. Pruebas automáticas

Clic derecho en `src/test/java` > **Run As > JUnit Test**, o en consola:

```
mvn test
```

Como las reglas viven en las entidades, las pruebas no necesitan base de datos ni mocks (19 pruebas):

- `TurnoTest`: duración de 4, 8 o 12 horas, anticipación, solo cuidadores verificados, cancelación con y sin costo, flujo confirmar → llegada → salida y RN-04.
- `Sprint3Test`: horas de las dosis, alerta con contacto de emergencia, solo una novedad es urgente, medicamento de la lista, calificación de 1 a 5 con comentario si es baja, cobro del 50 % y verificación de Nequi.
- `FichaYCuidadorTest`: PIN de la ficha y requisitos para verificar al cuidador.

## 9. Estructura

```
.env.example                          plantilla de las credenciales (copiar como .env)
src/main/java/com/enbuenasmanos
├── config/
│   ├── ReglasNegocio.java            valores de las reglas (ebm.reglas.*)
│   ├── RelojConfig.java              hora de Colombia (en las pruebas se usa un reloj fijo)
│   ├── WebConfig.java                fechas en español
│   └── DataSeeder.java               datos de prueba
├── controller/                       un controlador por rol (coordinan repositorios y entidades)
├── dto/                              formularios
├── excepcion/                        ReglaNegocioException
├── model/                            entidades con sus reglas (Alerta, Calificacion, Pago y Tarifa son nuevas)
├── repository/                       Spring Data JPA
├── security/                         inicio de sesión y permisos por rol
└── tareas/                           RevisionDosis: revisa cada minuto las dosis pendientes (RN-05)
src/main/resources
├── application.properties            configuración por secciones
├── db/migration/                     V1 tablas Sprint 1 · V2 turnos y bitácora · V3 seguridad · V4 PIN y hoja de vida · V5 alertas, calificaciones, pagos y tarifas
├── templates/                        vistas Thymeleaf por rol
└── static/                           css/estilos.css · js/bitacora-form.js
src/test/java/…/model/                pruebas de las reglas (TurnoTest, Sprint3Test, FichaYCuidadorTest)
```

## Problemas comunes

| Mensaje en la consola | Qué hacer |
|---|---|
| `Could not resolve placeholder 'DB_URL'` | No encontró el `.env`. Debe estar en la misma carpeta del `pom.xml` y llamarse exactamente `.env`, no `.env.txt` |
| `password authentication failed` | Revisa `DB_USER`: debe ser `postgres.tu-referencia`, no solo `postgres`. Si olvidaste la contraseña, cámbiala en Supabase > Project Settings > Database |
| `Connection refused` o `timeout` | Usa la cadena del **Session pooler**, no la de *Direct connection* |
| `Validate failed: Migrations have failed validation` | Cambiaste un script de `db/migration` que ya se había ejecutado. No se editan: se crea uno nuevo (`V5__...`) |
