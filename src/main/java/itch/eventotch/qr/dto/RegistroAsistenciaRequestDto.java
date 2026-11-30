package itch.eventotch.qr.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegistroAsistenciaRequestDto {
	private Long inscripcionId;
	private Long eventoId;
	private Long estudianteId;
	private String metodoValidacion;
	private Integer totalDiasEvento;
}