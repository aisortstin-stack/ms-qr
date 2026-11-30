package itch.eventotch.qr.service.impl;

import feign.FeignException;
import itch.eventotch.qr.client.AgendaClient;
import itch.eventotch.qr.client.AsistenciaClient;
import itch.eventotch.qr.client.InscripcionesClient;
import itch.eventotch.qr.dto.*;
import itch.eventotch.qr.entity.CodigoQr;
import itch.eventotch.qr.mapper.CodigoQrMapper;
import itch.eventotch.qr.repository.CodigoQrRepository;
import itch.eventotch.qr.service.CodigoQrService;
import itch.eventotch.qr.util.QrGeneratorUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HexFormat;
import java.util.List;

@Slf4j
@Service
public class CodigoQrServiceImpl implements CodigoQrService {

	private final CodigoQrRepository codigoQrRepository;
	private final AgendaClient agendaClient;
	private final InscripcionesClient inscripcionesClient;
	private final AsistenciaClient asistenciaClient;
	private final String hmacSecret;

	public CodigoQrServiceImpl(CodigoQrRepository codigoQrRepository, AgendaClient agendaClient,
			InscripcionesClient inscripcionesClient, AsistenciaClient asistenciaClient,
			@Value("${qr.hmac-secret}") String hmacSecret) {
		if (hmacSecret == null || hmacSecret.isBlank()) {
			throw new IllegalStateException("qr.hmac-secret no está configurado");
		}
		this.codigoQrRepository = codigoQrRepository;
		this.agendaClient = agendaClient;
		this.inscripcionesClient = inscripcionesClient;
		this.asistenciaClient = asistenciaClient;
		this.hmacSecret = hmacSecret;
	}

	// ============================================================
	// GENERAR QR
	// ============================================================

	@Override
	public CodigoQrDto generarQr(Long inscripcionId, int horasValidez) {
		log.info(">>> [QR] Intentando generar QR para la inscripción: {}", inscripcionId);

		// 1) Validaciones remotas FUERA de la transacción
		InscripcionExternaDto inscripcion = obtenerInscripcion(inscripcionId);

		if (esCancelada(inscripcion)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"No se puede generar QR de una inscripción cancelada");
		}

		LocalDateTime fechaExpiracionReal = calcularFechaExpiracion(inscripcion.getEventoId());

		// 2) Si horasValidez > 0, aplicarlo como tope máximo (opcional)
		if (horasValidez > 0) {
			LocalDateTime topePorHoras = LocalDateTime.now().plusHours(horasValidez);
			if (topePorHoras.isBefore(fechaExpiracionReal)) {
				fechaExpiracionReal = topePorHoras;
			}
		}

		// 3) Persistencia transaccional
		return persistirQr(inscripcionId, fechaExpiracionReal);
	}

	@Transactional
	protected CodigoQrDto persistirQr(Long inscripcionId, LocalDateTime fechaExpiracionReal) {
		var existente = codigoQrRepository.findByInscripcionIdAndEstatus(inscripcionId, 1);

		if (existente.isPresent()) {
			CodigoQr qrExistente = existente.get();
			if (fechaExpiracionReal.isAfter(qrExistente.getFechaExpiracion())) {
				qrExistente.setFechaExpiracion(fechaExpiracionReal);
				codigoQrRepository.save(qrExistente);
				log.info(">>> [QR] QR existente extendido hasta {}", fechaExpiracionReal);
			} else {
				log.info(">>> [QR] Devolviendo QR existente sin cambios.");
			}
			return CodigoQrMapper.mapToDto(qrExistente);
		}

		LocalDateTime ahora = LocalDateTime.now();
		String payload = inscripcionId + "|" + ahora + "|" + System.nanoTime();
		String hash = hmacSha256(payload);
		String base64Image = QrGeneratorUtil.generarBase64(hash, 250, 250);

		CodigoQr qr = new CodigoQr(null, inscripcionId, hash, base64Image, ahora, fechaExpiracionReal, false, null, 1);
		CodigoQr guardado = codigoQrRepository.save(qr);
		log.info(">>> [QR] Nuevo QR generado ID={} expira={}", guardado.getId(), fechaExpiracionReal);
		return CodigoQrMapper.mapToDto(guardado);
	}

	// ============================================================
	// VERIFICAR QR (escaneo)
	// ============================================================

	@Override
	public CodigoQrDto verificarQr(String codigoHash) {
		log.info(">>> [QR] Verificando escaneo de QR...");

		CodigoQr qr = codigoQrRepository.findByCodigoHashAndEstatus(codigoHash, 1)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Código QR no encontrado"));

		LocalDateTime ahora = LocalDateTime.now();
		LocalDate hoy = ahora.toLocalDate();

		// 1) QR no expirado
		if (ahora.isAfter(qr.getFechaExpiracion())) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "El código QR ha expirado (el evento terminó)");
		}

		// 2) No escaneado hoy
		if (qr.getUltimaFechaUso() != null && qr.getUltimaFechaUso().toLocalDate().equals(hoy)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El código QR ya fue escaneado hoy. Vuelve mañana si el evento continúa.");
		}

		// 3) Inscripción vigente
		InscripcionExternaDto inscripcion = obtenerInscripcion(qr.getInscripcionId());
		if (esCancelada(inscripcion)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"La inscripción está cancelada. No se puede registrar asistencia.");
		}

		// 4) Agenda del evento
		List<ReservaExternaDto> reservasEvento = obtenerReservas(inscripcion.getEventoId());

		List<LocalDate> fechasUnicas = reservasEvento.stream().filter(r -> "RESERVADA".equalsIgnoreCase(r.getEstado()))
				.map(ReservaExternaDto::getFecha).distinct().sorted().toList();

		if (fechasUnicas.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El evento no tiene fechas reservadas en la agenda.");
		}

		// 5) Reserva de HOY y validación de horario
		ReservaExternaDto reservaHoy = reservasEvento.stream()
				.filter(r -> "RESERVADA".equalsIgnoreCase(r.getEstado()) && hoy.equals(r.getFecha())).findFirst()
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT,
						"No hay ninguna reserva de este evento para el día de hoy."));

		validarHorario(reservaHoy, ahora);

		// 6) Registrar asistencia (sin mandar totalDiasEvento: lo calcula
		// ms-asistencia)
		RegistroAsistenciaRequestDto request = RegistroAsistenciaRequestDto.builder()
				.inscripcionId(qr.getInscripcionId()).eventoId(inscripcion.getEventoId())
				.estudianteId(inscripcion.getEstudianteId()).metodoValidacion("QR").build();

		registrarAsistencia(request);

		// 7) Marcar QR como usado
		qr.setFueUsado(true);
		qr.setUltimaFechaUso(ahora);
		return CodigoQrMapper.mapToDto(codigoQrRepository.save(qr));
	}

	// ============================================================
	// CONSULTAS
	// ============================================================

	@Override
	public CodigoQrDto getQrById(Long id) {
		CodigoQr q = codigoQrRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "QR no encontrado con ID: " + id));
		return CodigoQrMapper.mapToDto(q);
	}

	@Override
	public CodigoQrDto getQrByInscripcion(Long inscripcionId) {
		CodigoQr q = codigoQrRepository.findByInscripcionIdAndEstatus(inscripcionId, 1)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "QR no encontrado"));
		return CodigoQrMapper.mapToDto(q);
	}

	@Override
	public boolean esDuenoDelQr(Long usuarioId, Long inscripcionId) {
		if (usuarioId == null || inscripcionId == null) {
			return false;
		}
		try {
			InscripcionExternaDto inscripcion = inscripcionesClient.getInscripcionById(inscripcionId);
			return usuarioId.equals(inscripcion.getEstudianteId());
		} catch (FeignException.NotFound e) {
			return false;
		} catch (FeignException e) {
			log.error("❌ [QR] Error consultando ms-inscripciones en esDuenoDelQr: {}", e.getMessage());
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No se pudo validar la inscripción con ms-inscripciones");
		}
	}

	// ============================================================
	// HELPERS
	// ============================================================

	private InscripcionExternaDto obtenerInscripcion(Long inscripcionId) {
		try {
			log.info(">>> [QR] Consultando a ms-inscripciones: GET /api/v1/inscripciones/{}", inscripcionId);
			InscripcionExternaDto inscripcion = inscripcionesClient.getInscripcionById(inscripcionId);
			log.info(">>> [QR] Inscripción recibida. EventoId: {} Estado: {}", inscripcion.getEventoId(),
					inscripcion.getEstado());
			return inscripcion;
		} catch (FeignException.NotFound e) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"Inscripción no encontrada con ID: " + inscripcionId);
		} catch (Exception e) {
			log.error("❌ [QR] Error consultando ms-inscripciones: {}", e.getMessage());
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No se pudo validar la inscripción con ms-inscripciones.");
		}
	}

	private List<ReservaExternaDto> obtenerReservas(Long eventoId) {
		try {
			log.info(">>> [QR] Consultando a ms-agenda: GET /api/v1/reservas/evento/{}", eventoId);
			List<ReservaExternaDto> reservas = agendaClient.getReservasByEvento(eventoId);
			log.info(">>> [QR] Agenda devolvió {} reservas.", reservas == null ? 0 : reservas.size());
			return reservas == null ? List.of() : reservas;
		} catch (Exception e) {
			log.error("❌ [QR] Error consultando ms-agenda: {}", e.getMessage());
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No se pudo consultar la agenda para el evento " + eventoId);
		}
	}

	private LocalDateTime calcularFechaExpiracion(Long eventoId) {
		List<ReservaExternaDto> reservas = obtenerReservas(eventoId);

		List<LocalDate> fechasUnicas = reservas.stream().filter(r -> "RESERVADA".equalsIgnoreCase(r.getEstado()))
				.map(ReservaExternaDto::getFecha).distinct().sorted().toList();

		if (fechasUnicas.isEmpty()) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El evento no tiene ninguna fecha reservada en la agenda. No se puede generar el QR.");
		}

		LocalDate ultimoDia = fechasUnicas.get(fechasUnicas.size() - 1);
		LocalDateTime expiracion = ultimoDia.atTime(LocalTime.MAX);
		log.info(">>> [QR] Fecha de expiración calculada: {}", expiracion);
		return expiracion;
	}

	private void validarHorario(ReservaExternaDto reservaHoy, LocalDateTime ahora) {
		LocalTime horaInicio = reservaHoy.getHoraInicio();
		LocalTime horaFin = reservaHoy.getHoraFin();

		if (horaInicio == null || horaFin == null) {
			throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
					"La reserva de hoy no tiene horario completo.");
		}

		LocalTime horaMinima = horaInicio.minusMinutes(30);
		LocalTime horaActual = ahora.toLocalTime();

		if (horaActual.isBefore(horaMinima)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT, "Es muy temprano. El evento comienza a las "
					+ horaInicio + " y no puedes registrar asistencia antes de las " + horaMinima);
		}
		if (horaActual.isAfter(horaFin)) {
			throw new ResponseStatusException(HttpStatus.CONFLICT,
					"El evento de hoy ya terminó (finalizó a las " + horaFin + ").");
		}
	}

	private void registrarAsistencia(RegistroAsistenciaRequestDto request) {
		try {
			log.info(">>> [QR] Consultando a ms-asistencia para registrar entrada...");
			asistenciaClient.registrarAsistencia(request);
			log.info(">>> [QR] Asistencia registrada automáticamente.");
		} catch (FeignException e) {
			log.error("❌ [QR] ms-asistencia respondió {}: {}", e.status(), e.contentUTF8());
			if (e.status() == 409) {
				throw new ResponseStatusException(HttpStatus.CONFLICT, e.contentUTF8());
			}
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No se pudo contactar a ms-asistencia para registrar la asistencia.");
		} catch (Exception e) {
			log.error("❌ [QR] Error contactando ms-asistencia: {}", e.getMessage());
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No se pudo contactar a ms-asistencia para registrar la asistencia.");
		}
	}

	private boolean esCancelada(InscripcionExternaDto inscripcion) {
		return "CANCELADO".equalsIgnoreCase(inscripcion.getEstado());
	}

	private String hmacSha256(String data) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(hmacSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
		} catch (Exception e) {
			throw new IllegalStateException("Error generando HMAC", e);
		}
	}
}