package cl.duoc.mastermartini.contenidos.security;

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
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

  private final JwtVerificador verificador;

  public JwtAuthenticationFilter(JwtVerificador verificador) {
    this.verificador = verificador;
  }

  @Override
  protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
      throws ServletException, IOException {
    String cabecera = request.getHeader("Authorization");
    if (cabecera != null && cabecera.startsWith("Bearer ")) {
      try {
        UsuarioToken usuario = verificador.verificar(cabecera.substring(7));
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
            usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + usuario.rol()))));
      } catch (JwtException | IllegalArgumentException e) {
        // Token inválido: la petición sigue sin autenticar y las rutas protegidas responden 401.
      }
    }
    chain.doFilter(request, response);
  }
}
