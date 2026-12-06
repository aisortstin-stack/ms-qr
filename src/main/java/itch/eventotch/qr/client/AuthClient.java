package itch.eventotch.qr.client;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class AuthClient {
	// Tokens que ms-autenticacion ya dio por validos -> hasta cuando (System.nanoTime) no se le vuelve a preguntar.
	// Asi no se le pregunta en cada peticion (Clever solo tiene 2 conexiones a su base). Un logout se nota en
	// maximo 30 s; la firma y la expiracion del JWT se siguen revisando en cada peticion (JwtService).
	private static final long VIGENCIA_NANOS = 30_000_000_000L;
	private static final int MAXIMO_TOKENS = 2000;
	private final Map<String, Long> validos = new ConcurrentHashMap<>();
	private final RestClient restClient;

	public AuthClient(@Value("${auth.url}") String authUrl) {
		HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
		JdkClientHttpRequestFactory fabrica = new JdkClientHttpRequestFactory(http);
		fabrica.setReadTimeout(Duration.ofSeconds(10));
		this.restClient = RestClient.builder().baseUrl(authUrl).requestFactory(fabrica).build();
	}

	// null = la sesion sigue activa; si no, el motivo para el 401
	public String revisarSesion(String authorization) {
		Long vence = validos.get(authorization);
		if (vence != null && vence - System.nanoTime() > 0) {
			return null;
		}
		String motivo = preguntar(authorization);
		if (motivo == null) {
			if (validos.size() > MAXIMO_TOKENS) {
				validos.clear();
			}
			validos.put(authorization, System.nanoTime() + VIGENCIA_NANOS);
		} else {
			validos.remove(authorization);
		}
		return motivo;
	}

	@SuppressWarnings("unchecked")
	private String preguntar(String authorization) {
		try {
			restClient.get().uri("/api/v1/auth/validar").header(HttpHeaders.AUTHORIZATION, authorization).retrieve()
					.toBodilessEntity();
			return null;
		} catch (RestClientResponseException e) {
			if (e.getStatusCode().value() == 401) {
				try {
					Map<String, Object> cuerpo = e.getResponseBodyAs(Map.class);
					if (cuerpo != null && cuerpo.get("message") != null) {
						return cuerpo.get("message").toString();
					}
				} catch (RuntimeException ignorada) {
				}
				return "La sesión ya no es valida, inicia sesión de nuevo";
			}
			return "No se pudo validar la sesión: ms-autenticacion respondió " + e.getStatusCode().value();
		} catch (RestClientException e) {
			return "No se pudo validar la sesión: ms-autenticacion no responde";
		}
	}
}
