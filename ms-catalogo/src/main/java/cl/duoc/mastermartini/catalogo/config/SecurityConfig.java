package cl.duoc.mastermartini.catalogo.config;

import cl.duoc.mastermartini.catalogo.security.JwtAuthenticationFilter;
import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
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
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

// El catálogo y sus imágenes son públicos; los cambios exigen el JWT de un administrador (firmado por ms-usuarios).
@Configuration
public class SecurityConfig implements WebMvcConfigurer {

  private final String carpetaImagenes;

  public SecurityConfig(@Value("${app.imagenes.dir}") String carpetaImagenes) {
    this.carpetaImagenes = carpetaImagenes;
  }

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
            .requestMatchers(HttpMethod.GET, "/api/v1/estado", "/api/v1/productos/**", "/api/v1/categorias", "/imagenes/**")
            .permitAll()
            // Spring reenvía los errores a /error: si exigiera sesión, un 403 terminaría llegando como 401.
            .requestMatchers("/error").permitAll()
            .requestMatchers("/api/v1/productos/**").hasRole("ADMIN")
            .anyRequest().authenticated());
    return http.build();
  }

  // Sirve las fotos de la carpeta de imágenes en /imagenes/<archivo>.
  @Override
  public void addResourceHandlers(ResourceHandlerRegistry registry) {
    registry.addResourceHandler("/imagenes/**")
        .addResourceLocations(Path.of(carpetaImagenes).toAbsolutePath().toUri().toString());
  }

  // Los usuarios viven en ms-usuarios: aquí no hay usuarios locales con contraseña.
  @Bean
  UserDetailsService sinUsuariosLocales() {
    return correo -> {
      throw new UsernameNotFoundException(correo);
    };
  }
}
