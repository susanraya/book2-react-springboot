package app.security;

import app.model.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

/**
 * Lets every request through Spring Security itself; session validity is enforced by {@link
 * SessionAuthenticationFilter}, which rejects a request whose token is missing, revoked or expired
 * before it reaches a controller.
 */
@Configuration
public class SecurityConfig {

  @Bean
  SessionAuthenticationFilter sessionAuthenticationFilter(
      SessionRepository sessionRepository, RequestMappingHandlerMapping handlerMapping) {
    SessionAuthenticationFilter filter = new SessionAuthenticationFilter(sessionRepository);
    filter.setHandlerMapping(handlerMapping);
    return filter;
  }

  @Bean
  SecurityFilterChain securityFilterChain(
      HttpSecurity http, SessionAuthenticationFilter sessionAuthenticationFilter) throws Exception {
    return http.csrf(csrf -> csrf.disable())
        .sessionManagement(
            session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(requests -> requests.anyRequest().permitAll())
        .addFilterBefore(sessionAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
        .build();
  }
}
