package itch.eventotch.qr.service;

import itch.eventotch.qr.dto.CodigoQrDto;

public interface CodigoQrService {
	CodigoQrDto generarQr(Long inscripcionId, int horasValidez);

	CodigoQrDto verificarQr(String codigoHash);

	CodigoQrDto getQrById(Long id);

	CodigoQrDto getQrByInscripcion(Long inscripcionId);
	
	boolean esDuenoDelQr(Long usuarioId, Long inscripcionId);
}