package itch.eventotch.qr.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import itch.eventotch.qr.config.UsuarioAutenticado;
import itch.eventotch.qr.dto.CodigoQrDto;
import itch.eventotch.qr.service.CodigoQrService;
import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/api/v1/qr")
public class CodigoQrController {

	private CodigoQrService codigoQrService;

	@PostMapping("/generar/{inscripcionId}")
	public ResponseEntity<CodigoQrDto> generar(@PathVariable Long inscripcionId,
			@RequestParam(defaultValue = "24") int horasValidez, @AuthenticationPrincipal UsuarioAutenticado yo) {
		if (!yo.esAdministrador() && !"ORGANIZADOR".equals(yo.rol())
				&& !codigoQrService.esDuenoDelQr(yo.usuarioId(), inscripcionId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No es tu inscripción");
		}
		CodigoQrDto dto = codigoQrService.generarQr(inscripcionId, horasValidez);
		return new ResponseEntity<>(dto, HttpStatus.CREATED);
	}

	@PostMapping("/verificar")
	public ResponseEntity<CodigoQrDto> verificar(@RequestParam String codigoHash) {
		return ResponseEntity.ok(codigoQrService.verificarQr(codigoHash));
	}

	@GetMapping("/{id}")
	public ResponseEntity<CodigoQrDto> getById(@PathVariable Long id, @AuthenticationPrincipal UsuarioAutenticado yo) {
		CodigoQrDto dto = codigoQrService.getQrById(id);
		if (!yo.esAdministrador() && !"ORGANIZADOR".equals(yo.rol())
				&& !codigoQrService.esDuenoDelQr(yo.usuarioId(), dto.getInscripcionId())) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No es tu QR");
		}
		return ResponseEntity.ok(dto);
	}

	@GetMapping("/inscripcion/{inscripcionId}")
	public ResponseEntity<CodigoQrDto> getByInscripcion(@PathVariable Long inscripcionId,
			@AuthenticationPrincipal UsuarioAutenticado yo) {
		if (!yo.esAdministrador() && !"ORGANIZADOR".equals(yo.rol())
				&& !codigoQrService.esDuenoDelQr(yo.usuarioId(), inscripcionId)) {
			throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No es tu QR");
		}
		return ResponseEntity.ok(codigoQrService.getQrByInscripcion(inscripcionId));
	}
}