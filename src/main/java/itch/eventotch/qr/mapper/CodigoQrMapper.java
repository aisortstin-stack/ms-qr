package itch.eventotch.qr.mapper;

import itch.eventotch.qr.dto.CodigoQrDto;
import itch.eventotch.qr.entity.CodigoQr;

public class CodigoQrMapper {

    public static CodigoQrDto mapToDto(CodigoQr q) {
        return new CodigoQrDto(
            q.getId(), 
            q.getInscripcionId(), 
            q.getCodigoHash(),
            q.getQrImagenBase64Url(), 
            q.getFechaGeneracion(),
            q.getFechaExpiracion(), 
            q.getFueUsado(),
            q.getUltimaFechaUso()
        );
    }

    public static CodigoQr mapToEntity(CodigoQrDto d) {
        return new CodigoQr(
            d.getId(), 
            d.getInscripcionId(), 
            d.getCodigoHash(),
            d.getQrImagenBase64Url(), 
            d.getFechaGeneracion(),
            d.getFechaExpiracion(), 
            d.getFueUsado(),
            d.getUltimaFechaUso(),
            1
        );
    }
}