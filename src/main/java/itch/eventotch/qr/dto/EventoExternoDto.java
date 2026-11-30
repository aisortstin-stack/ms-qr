package itch.eventotch.qr.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor
public class EventoExternoDto {
    private Long id;
    private String titulo;
    private Integer cupoMaximo;
    private String estado;
    private Boolean esAlAireLibre;
}
