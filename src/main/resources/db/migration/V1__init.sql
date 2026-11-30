CREATE TABLE codigos_qr (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    inscripcion_id BIGINT NOT NULL,
    codigo_hash VARCHAR(255) NOT NULL UNIQUE,
    qr_imagen_base64_url LONGTEXT,
    fecha_generacion DATETIME NOT NULL,
    fecha_expiracion DATETIME NOT NULL,
    fue_usado BIT NOT NULL DEFAULT 0,
    ultima_fecha_uso DATETIME NULL,           
    estatus INT NOT NULL DEFAULT 1              
);
CREATE INDEX idx_qr_inscripcion ON codigos_qr(inscripcion_id);