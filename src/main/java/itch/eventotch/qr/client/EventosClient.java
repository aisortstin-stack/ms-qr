package itch.eventotch.qr.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import itch.eventotch.qr.dto.EventoExternoDto;

@FeignClient(name = "ms-eventos")
public interface EventosClient {

    @GetMapping("/api/v1/eventos/{id}")
    EventoExternoDto getEventoById(@PathVariable("id") Long id);
}