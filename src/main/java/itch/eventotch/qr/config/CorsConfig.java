package itch.eventotch.qr.config;

import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

// Permite que el front (React) llame a este microservicio desde el navegador.
// SecurityConfig usa http.cors(Customizer.withDefaults()), que busca este bean.
// CORS_ORIGENES: direcciones del front separadas por coma (en la nube, la URL de Vercel).
@Configuration
public class CorsConfig {

	@Bean
	public CorsConfigurationSource corsConfigurationSource(
			@Value("${cors.origenes:http://localhost:5173}") String origenes) {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOriginPatterns(
				Arrays.stream(origenes.split(",")).map(String::trim).filter(o -> !o.isEmpty()).toList());
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		config.setMaxAge(3600L);
		UrlBasedCorsConfigurationSource fuente = new UrlBasedCorsConfigurationSource();
		fuente.registerCorsConfiguration("/**", config);
		return fuente;
	}
}
