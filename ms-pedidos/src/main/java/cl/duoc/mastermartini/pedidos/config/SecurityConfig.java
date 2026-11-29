package cl.duoc.mastermartini.pedidos.config;

import cl.duoc.mastermartini.pedidos.security.JwtAuthenticationFilter;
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

// API sin sesión: cada petición se autentica con el JWT emitido por ms-usuarios.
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
            .requestMatchers(HttpMethod.GET, "/api/v1/estado").permitAll()
            // Spring reenvía los errores a /error: si exigiera sesión, un 403 terminaría llegando como 401.
            .requestMatchers("/error").permitAll()
            .requestMatchers(HttpMethod.POST, "/api/v1/pedidos").hasRole("CLIENTE")
            .requestMatchers(HttpMethod.GET, "/api/v1/pedidos/mios").hasRole("CLIENTE")
            .requestMatchers(HttpMethod.PUT, "/api/v1/pedidos/*/cancelacion").hasRole("CLIENTE")
            .requestMatchers(HttpMethod.PUT, "/api/v1/pedidos/*/estado").hasAnyRole("VENDEDOR", "ADMIN")
            .requestMatchers(HttpMethod.GET, "/api/v1/pedidos").hasAnyRole("VENDEDOR", "ADMIN")
            .requestMatchers("/api/v1/reportes/**").hasRole("ADMIN")
            // El resto (detalle de un pedido y pendientes) revisa en el servicio si el pedido es de quien pregunta.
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
