package itch.eventotch.qr.dto;

import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;

@Data
public class ReservaExternaDto {
    private Long id;
    private Long eventoId;
    private Long espacioId;
    private LocalDate fecha; 
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private String estado; 
}