package cl.duoc.mastermartini.contenidos.config;

import cl.duoc.mastermartini.contenidos.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

// Los contenidos son públicos; los cambios exigen el JWT de un administrador (firmado por ms-usuarios).
@Configuration
public class SecurityConfig {

  @Bean
  SecurityFilterChain filterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
    http
        .csrf(csrf -> csrf.disable())
        .httpBasic(basic -> basic.disable())
        .formLogin(form -> form.disable())
        .sessionManagement(sesion -> sesion.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
        .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.GET, "/api/v1/estado", "/api/v1/contenidos/**").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/v1/contenidos/*/visitas").permitAll()
            // Spring reenvía los errores a /error: si exigiera sesión, un 403 terminaría llegando como 401.
            .requestMatchers("/error").permitAll()
            .requestMatchers("/api/v1/contenidos/**").hasRole("ADMIN")
            .anyRequest().authenticated());
    return http.build();
  }

  // Los usuarios viven en ms-usuarios: aquí no hay usuarios locales con contraseña.
  @Bean
  UserDetailsService sinUsuariosLocales() {
    return correo -> {
      throw new UsernameNotFoundException(correo);
    };
  }
}
