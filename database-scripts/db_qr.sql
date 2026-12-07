-- =====================================================================
-- ms-qr · Script DDL de la base de datos
-- Motor: MySQL 8.4 (InnoDB, utf8mb4) · en la nube: Aiven for MySQL
--
-- Es el mismo esquema que Flyway crea al arrancar el micro
-- (src/main/resources/db/migration/V1__init.sql).
-- Si se ejecuta este script a mano, Flyway detecta la tabla y no la vuelve a crear.
--
-- Llaves foraneas: cada microservicio tiene su propia base de datos
-- (patron "una base por servicio"). La inscripcion vive en la base de
-- ms-inscripciones, por eso inscripcion_id es una llave foranea LOGICA:
-- se valida llamando a ms-inscripciones por REST (Feign) y no con
-- FOREIGN KEY de MySQL, que no puede cruzar bases.
-- =====================================================================

CREATE DATABASE IF NOT EXISTS db_qr
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE db_qr;

-- Pase QR de una inscripcion.
-- codigo_hash: codigo firmado con HMAC (QR_HMAC_SECRET); es lo que lee el escaner
-- qr_imagen_base64_url: imagen PNG del QR en base64 (data URL)
-- estatus: 1 = activo, 0 = borrado logico
CREATE TABLE IF NOT EXISTS codigos_qr (
    id                   BIGINT        NOT NULL AUTO_INCREMENT,
    inscripcion_id       BIGINT        NOT NULL COMMENT 'FK logica -> ms-inscripciones.inscripciones.id',
    codigo_hash          VARCHAR(255)  NOT NULL,
    qr_imagen_base64_url LONGTEXT      NULL,
    fecha_generacion     DATETIME      NOT NULL,
    fecha_expiracion     DATETIME      NOT NULL,
    fue_usado            BIT           NOT NULL DEFAULT 0,
    ultima_fecha_uso     DATETIME      NULL,
    estatus              INT           NOT NULL DEFAULT 1,
    CONSTRAINT pk_codigos_qr PRIMARY KEY (id),
    CONSTRAINT uq_codigos_qr_hash UNIQUE (codigo_hash)
) ENGINE = InnoDB;

CREATE INDEX idx_qr_inscripcion ON codigos_qr (inscripcion_id);
