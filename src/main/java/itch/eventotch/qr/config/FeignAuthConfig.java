package itch.eventotch.qr.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Configuration
public class FeignAuthConfig {

	@Bean
	public RequestInterceptor bearerRelayInterceptor() {
		return template -> {
			var attrs = RequestContextHolder.getRequestAttributes();
			if (attrs instanceof ServletRequestAttributes sra) {
				String auth = sra.getRequest().getHeader("Authorization");
				if (auth != null)
					template.header("Authorization", auth);
			}
		};
	}
}
