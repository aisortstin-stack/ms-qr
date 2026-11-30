package itch.eventotch.qr.dto;

import lombok.Data;

@Data
public class InscripcionExternaDto {
    private Long id;
    private Long eventoId;
    private Long estudianteId;
    private String estado;
}