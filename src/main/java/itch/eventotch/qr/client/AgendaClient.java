package itch.eventotch.qr.client;

import itch.eventotch.qr.dto.ReservaExternaDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import java.util.List;

@FeignClient(name = "ms-agenda", url = "${agenda.url:}")
public interface AgendaClient {
    
    @GetMapping("/api/v1/reservas/evento/{eventoId}")
    List<ReservaExternaDto> getReservasByEvento(@PathVariable("eventoId") Long eventoId);
}