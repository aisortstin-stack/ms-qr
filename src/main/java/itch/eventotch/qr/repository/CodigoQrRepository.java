package itch.eventotch.qr.repository;

import itch.eventotch.qr.entity.CodigoQr;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CodigoQrRepository extends JpaRepository<CodigoQr, Long> {
	Optional<CodigoQr> findByCodigoHashAndEstatus(String codigoHash, Integer estatus);

	Optional<CodigoQr> findByInscripcionIdAndEstatus(Long inscripcionId, Integer estatus);
}