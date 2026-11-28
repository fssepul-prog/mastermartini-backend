package cl.duoc.mastermartini.usuarios.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.usuarios.Fabrica;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

class JwtAuthenticationFilterTest {

  private final JwtService jwt = new JwtService(Fabrica.SECRETO, "mastermartini-usuarios", Fabrica.RELOJ);
  private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
  private final JwtAuthenticationFilter filtro = new JwtAuthenticationFilter(jwt, usuarios);

  @AfterEach
  void limpiar() {
    SecurityContextHolder.clearContext();
  }

  private Authentication filtrar(String cabecera) throws Exception {
    MockHttpServletRequest peticion = new MockHttpServletRequest();
    if (cabecera != null) peticion.addHeader("Authorization", cabecera);
    filtro.doFilter(peticion, new MockHttpServletResponse(), new MockFilterChain());
    return SecurityContextHolder.getContext().getAuthentication();
  }

  @Test
  void conTokenValidoQuedaAutenticadoConSuRol() throws Exception {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE);
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    Authentication auth = filtrar("Bearer " + jwt.generar(ana));

    assertThat(auth.getName()).isEqualTo("ana@correo.cl");
    assertThat(auth.getAuthorities()).extracting("authority").containsExactly("ROLE_CLIENTE");
  }

  @Test
  void sinCabeceraNoAutentica() throws Exception {
    assertThat(filtrar(null)).isNull();
  }

  @Test
  void conTokenInvalidoNoAutentica() throws Exception {
    assertThat(filtrar("Bearer no-es-un-token")).isNull();
  }

  @Test
  void unaCuentaSuspendidaNoPuedeUsarSuTokenAnterior() throws Exception {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE);
    String token = jwt.generar(ana);
    ana.programarEliminacion(LocalDate.now(Fabrica.RELOJ).plusDays(12), true);
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    assertThat(filtrar("Bearer " + token)).isNull();
  }

  @Test
  void siCambioDeRolElTokenAnteriorDejaDeServir() throws Exception {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.ADMIN);
    String token = jwt.generar(ana);
    ana.setRol(Rol.CLIENTE);
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    assertThat(filtrar("Bearer " + token)).isNull();
  }
}
