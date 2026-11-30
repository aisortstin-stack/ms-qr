package itch.eventotch.qr.client;

import itch.eventotch.qr.dto.InscripcionExternaDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "ms-inscripciones")
public interface InscripcionesClient {
    @GetMapping("/api/v1/inscripciones/{id}")
    InscripcionExternaDto getInscripcionById(@PathVariable("id") Long id);
}