package itch.eventotch.qr.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;

@Component
public class RevisionLlaves {
    @Value("${jwt.secret:}")
    private String jwtSecret;

    @Value("${qr.hmac-secret:}")
    private String qrSecret;

    @PostConstruct
    void revisar() {
        exigir("JWT_SECRET", jwtSecret, 32);
        exigir("QR_HMAC_SECRET", qrSecret, 32);
        if (qrSecret.equals(jwtSecret)) {
            throw new IllegalStateException("QR_HMAC_SECRET debe ser distinta de JWT_SECRET");
        }
    }

    private static void exigir(String nombre, String llave, int minimo) {
        if (llave == null || llave.isBlank()) {
            throw new IllegalStateException("Falta la variable de entorno " + nombre);
        }
        if (llave.length() < minimo || llave.chars().distinct().count() < 12) {
            throw new IllegalStateException(nombre + " es muy debil: usa " + minimo + "+ caracteres al azar");
        }
    }
}