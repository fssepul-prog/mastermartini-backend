package cl.duoc.mastermartini.usuarios.security;

import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

// Si la petición trae un token válido, deja autenticado al usuario con su rol.
// Además revisa la base: un token antiguo deja de servir si la cuenta se suspendió o cambió de rol.
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JwtService jwtService;
  private final UsuarioRepository usuarios;

  public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarios) {
    this.jwtService = jwtService;
    this.usuarios = usuarios;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String cabecera = request.getHeader("Authorization");
    if (cabecera != null && cabecera.startsWith("Bearer ")) {
      autenticar(cabecera.substring(7));
    }
    chain.doFilter(request, response);
  }

  private void autenticar(String token) {
    try {
      Claims datos = jwtService.validar(token);
      usuarios.findByCorreoIgnoreCase(datos.getSubject())
          .filter(u -> !u.suspendida() && u.getRol().name().equals(datos.get("rol", String.class)))
          .ifPresent(u -> SecurityContextHolder.getContext().setAuthentication(
              new UsernamePasswordAuthenticationToken(
                  u.getCorreo(), null, List.of(new SimpleGrantedAuthority("ROLE_" + u.getRol().name())))));
    } catch (JwtException | IllegalArgumentException e) {
      // Token inválido: la petición sigue sin autenticar y las rutas protegidas responden 401.
    }
  }
}
