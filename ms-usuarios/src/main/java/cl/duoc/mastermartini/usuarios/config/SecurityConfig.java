package cl.duoc.mastermartini.usuarios.config;

import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import cl.duoc.mastermartini.usuarios.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

// API sin sesión: cada petición se autentica con su JWT. Sin token responde 401; con un rol sin permiso, 403.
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
            .requestMatchers(HttpMethod.POST, "/api/v1/auth/registro", "/api/v1/auth/login").permitAll()
            // Solo un cliente puede programar o cancelar la eliminación de su propia cuenta.
            .requestMatchers("/api/v1/usuarios/me/eliminacion").hasRole("CLIENTE")
            .requestMatchers("/api/v1/usuarios/me/despacho").hasRole("CLIENTE")
            .requestMatchers("/api/v1/usuarios/me").authenticated()
            .requestMatchers("/api/v1/usuarios/**").hasRole("ADMIN")
            .anyRequest().authenticated());
    return http.build();
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  // Reemplaza al usuario en memoria con contraseña generada que Spring crearía por defecto.
  @Bean
  UserDetailsService userDetailsService(UsuarioRepository usuarios) {
    return correo -> usuarios.findByCorreoIgnoreCase(correo)
        .map(u -> User.withUsername(u.getCorreo()).password(u.getClave()).roles(u.getRol().name()).build())
        .orElseThrow(() -> new UsernameNotFoundException(correo));
  }
}
