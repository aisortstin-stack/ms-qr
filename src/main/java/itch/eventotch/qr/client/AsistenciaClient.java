package itch.eventotch.qr.client;

import itch.eventotch.qr.dto.RegistroAsistenciaRequestDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "ms-asistencia")
public interface AsistenciaClient {
	
	@PostMapping("/api/v1/asistencias")
	void registrarAsistencia(@RequestBody RegistroAsistenciaRequestDto request);
}