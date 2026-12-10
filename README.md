# ms-qr · EventoITCH

Microservicio de **pases QR** del sistema EventoITCH (ITCH). Genera el código QR de cada inscripción y lo valida cuando se escanea en el pase de lista.

- **Producción:** https://ms-qr-1d90.onrender.com (Render, Docker)
- **Health:** https://ms-qr-1d90.onrender.com/actuator/health
- **Eureka:** se registra como `MS-QR` en https://eventoitch-eureka.onrender.com

> En el plan gratis de Render el servicio se duerme tras 15 minutos sin uso y tarda alrededor de un minuto en despertar. Abre el health antes de pasar lista.

## Qué hace

- Genera un **pase QR por inscripción**. Si ya existe, regresa el mismo. Vale hasta el último día del evento.
- El código va **firmado con HMAC-SHA256** (`QR_HMAC_SECRET`), así que no se puede inventar uno válido.
- Al escanear, revisa que el QR no haya expirado, que no se haya usado ese día, que la inscripción siga vigente y que sea uno de los días del evento, desde 30 minutos antes de la hora de inicio.
- Si todo está bien, registra la entrada en ms-asistencia con método `QR`.
- Solo el dueño de la inscripción, un organizador o un administrador pueden ver o generar el QR.

## Stack

| Tecnología | Versión |
| --- | --- |
| Java | 21 (compila con nivel 17) |
| Spring Boot | 3.3.4 |
| Spring Cloud (Eureka Client, OpenFeign) | 2023.0.3 |
| Spring Security + JJWT | 0.12.6 |
| Spring Data JPA + Hibernate | incluida en Spring Boot |
| Flyway | incluida en Spring Boot |
| ZXing (imagen del QR) | 3.5.3 |
| MySQL | 8.4 (Aiven) |
| Docker | imagen `eclipse-temurin:21-jre` |

## Estructura

```
src/main/java/itch/eventotch/qr/
├── controller/   endpoints REST (/api/v1/qr)
├── service/      generar y verificar el QR
├── repository/   acceso a MySQL con Spring Data JPA
├── entity/       CodigoQr
├── dto/          objetos de entrada y salida
├── mapper/       entity <-> dto
├── client/       Feign a ms-inscripciones, ms-asistencia, ms-agenda, ms-eventos, ms-usuarios, ms-autenticacion
├── config/       seguridad por rol, JWT, CORS, reenvío del token en Feign
├── util/         QrGeneratorUtil (dibuja la imagen con ZXing)
└── exception/    errores en JSON (status, error, message)
src/main/resources/
├── application.yml   configuración (lee variables de entorno)
└── db/migration/     scripts de Flyway
Dockerfile            compilación en dos etapas (Maven y luego JRE 21)
database-scripts/     script DDL completo de la base
```

## Base de datos

Base propia: `db_qr`, con la tabla `codigos_qr` (`codigo_hash` único). Flyway la crea sola al arrancar. El script completo está en [`database-scripts/db_qr.sql`](database-scripts/db_qr.sql).

`inscripcion_id` es una **llave foránea lógica** hacia la base de ms-inscripciones. Se valida llamando a ese micro por REST.

## Endpoints

Base: `/api/v1/qr`. Todas las rutas piden `Authorization: Bearer <token>` de ms-autenticacion.

| Método | Ruta | Descripción | Roles |
| --- | --- | --- | --- |
| POST | `/generar/{inscripcionId}?horasValidez=0` | Generar o recuperar el pase (`0` = hasta que termine el evento) | dueño (ESTUDIANTE, DOCENTE, INVITADO), ORGANIZADOR, ADMINISTRADOR |
| POST | `/verificar?codigoHash=...` | Escanear: valida el pase y registra la asistencia | ORGANIZADOR, ADMINISTRADOR |
| GET | `/{id}` | Un QR | dueño, ORGANIZADOR, ADMINISTRADOR |
| GET | `/inscripcion/{inscripcionId}` | El QR de una inscripción | dueño, ORGANIZADOR, ADMINISTRADOR |

`GET /actuator/health` es público.

## Variables de entorno

| Variable | Qué lleva |
| --- | --- |
| `PORT` | Puerto (local `8088`; Render lo asigna) |
| `DB_URL` | `jdbc:mysql://HOST:PUERTO/db_qr?sslMode=REQUIRED` |
| `DB_USERNAME` / `DB_PASSWORD` | Usuario y contraseña de la base (**secreto**) |
| `JWT_SECRET` | La misma llave que ms-autenticacion (**secreto**) |
| `QR_HMAC_SECRET` | Llave para firmar los QR, 32 caracteres o más y distinta de `JWT_SECRET` (**secreto**) |
| `EUREKA_ENABLED` | `true` para registrarse en Eureka |
| `EUREKA_URL` | `https://eventoitch-eureka.onrender.com/eureka` |
| `EUREKA_HOSTNAME` | Dominio público del micro, sin `https://` |
| `EUREKA_PREFER_IP` / `EUREKA_HTTP` / `EUREKA_HTTPS` | En la nube: `false` / `false` / `true` |
| `AUTH_URL` | URL de ms-autenticacion |
| `AGENDA_URL` | URL de ms-agenda. Vacía: se busca en Eureka |
| `CORS_ORIGENES` | Dominios del frontend separados por coma |

Los secretos **nunca** van en el código. En local se ponen en un archivo `local.properties` en la raíz del proyecto, que está en `.gitignore`:

```properties
DB_URL=jdbc:mysql://HOST:PUERTO/db_qr?sslMode=REQUIRED
DB_USERNAME=usuario
DB_PASSWORD=********
JWT_SECRET=********
QR_HMAC_SECRET=********
AUTH_URL=https://app-da385a8b-7643-44a4-bbcd-17e19d0061f3.cleverapps.io
AGENDA_URL=https://eventoitch-ms-agenda.onrender.com
```

## Cómo correrlo en local

Con Java 21:

```powershell
git clone https://github.com/aisortstin-stack/ms-qr.git
cd ms-qr
# crear local.properties con la plantilla de arriba
.\mvnw.cmd spring-boot:run
```

Con Docker:

```powershell
docker build -t ms-qr .
docker run -p 8088:8088 --env-file .env ms-qr
```

(`.env` con las mismas variables que `local.properties`; no se sube a GitHub.)

Revisa que responda `{"status":"UP"}` en http://localhost:8088/actuator/health.

## Despliegue en Render

1. New › Web Service › conecta el repo `ms-qr`. Render detecta el `Dockerfile` (lenguaje Docker, plan Free).
2. En Environment, captura las variables de la tabla.
3. Settings › Health Check Path: `/actuator/health`.
4. Copia la dirección `….onrender.com` a `EUREKA_HOSTNAME`. Render vuelve a desplegar en cada push a `main`.

## Parte de EventoITCH

Trabaja junto con [ms-inscripciones](https://github.com/aisortstin-stack/ms-inscripciones), que confirma cada inscripción, y [ms-asistencia](https://github.com/aisortstin-stack/ms-asistencia), donde registra las entradas.
