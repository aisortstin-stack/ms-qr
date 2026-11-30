package itch.eventotch.qr.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class CodigoQrDto {
	private Long id;
	private Long inscripcionId;
	private String codigoHash;
	private String qrImagenBase64Url;
	private LocalDateTime fechaGeneracion;
	private LocalDateTime fechaExpiracion;
	private Boolean fueUsado;
	private LocalDateTime ultimaFechaUso;
}