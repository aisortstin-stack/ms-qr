package itch.eventotch.qr;

import java.util.TimeZone;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

@SpringBootApplication
@EnableFeignClients
public class MsQrApplication {
    public static void main(String[] args) {
        // Los servidores de la nube usan UTC; las reglas de horario (QR, inscripciones) son con hora de Mexico
        TimeZone.setDefault(TimeZone.getTimeZone("America/Mexico_City"));
        SpringApplication.run(MsQrApplication.class, args);
    }
}
