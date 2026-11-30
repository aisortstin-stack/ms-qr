package itch.eventotch.qr.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "codigos_qr")
public class CodigoQr {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "inscripcion_id", nullable = false)
	private Long inscripcionId;

	@Column(name = "codigo_hash", nullable = false, unique = true)
	private String codigoHash;

	@Column(name = "qr_imagen_base64_url", columnDefinition = "LONGTEXT")
	private String qrImagenBase64Url;

	@Column(name = "fecha_generacion", nullable = false)
	private LocalDateTime fechaGeneracion;

	@Column(name = "fecha_expiracion", nullable = false)
	private LocalDateTime fechaExpiracion;

	@Column(name = "fue_usado", nullable = false)
	private Boolean fueUsado;
	
	@Column(name = "ultima_fecha_uso")
	private LocalDateTime ultimaFechaUso;

	@Column(name = "estatus", nullable = false)
	private Integer estatus;
}