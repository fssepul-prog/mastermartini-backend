package cl.duoc.mastermartini.contenidos.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class SeguridadTest {

  private static final String SECRETO = "c2VjcmV0by1kZS1wcnVlYmEtcGFyYS1tYXN0ZXItbWFydGluaS0zMmJ5dGVz";
  private final JwtVerificador verificador = new JwtVerificador(SECRETO, "mastermartini-usuarios");

  // Token igual a los que firma ms-usuarios.
  private static String token(String emisor) {
    return Jwts.builder().subject("ana@correo.cl").issuer(emisor).claim("id", 2L).claim("rol", "CLIENTE")
        .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRETO))).compact();
  }

  @AfterEach
  void limpiar() {
    SecurityContextHolder.clearContext();
  }

  @Test
  void leeElUsuarioDeUnTokenDeMsUsuarios() {
    UsuarioToken usuario = verificador.verificar(token("mastermartini-usuarios"));

    assertThat(usuario).isEqualTo(new UsuarioToken(2L, "ana@correo.cl", "CLIENTE"));
    assertThat(usuario.esAdmin()).isFalse();
  }

  @Test
  void rechazaTokensDeOtroEmisorOSinSecreto() {
    assertThatThrownBy(() -> verificador.verificar(token("otro"))).isInstanceOf(JwtException.class);
    assertThatThrownBy(() -> new JwtVerificador("", "x")).isInstanceOf(IllegalStateException.class);
  }

  private Authentication filtrar(String cabecera) throws Exception {
    MockHttpServletRequest peticion = new MockHttpServletRequest();
    if (cabecera != null) peticion.addHeader("Authorization", cabecera);
    new JwtAuthenticationFilter(verificador).doFilter(peticion, new MockHttpServletResponse(), new MockFilterChain());
    return SecurityContextHolder.getContext().getAuthentication();
  }

  @Test
  void elFiltroAutenticaSoloConUnTokenValido() throws Exception {
    Authentication auth = filtrar("Bearer " + token("mastermartini-usuarios"));
    assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_CLIENTE");

    SecurityContextHolder.clearContext();
    assertThat(filtrar("Bearer invalido")).isNull();
    assertThat(filtrar(null)).isNull();
  }
}
