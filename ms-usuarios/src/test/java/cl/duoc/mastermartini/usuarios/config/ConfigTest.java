package cl.duoc.mastermartini.usuarios.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.usuarios.Fabrica;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class ConfigTest {

  private final UsuarioRepository usuarios = mock(UsuarioRepository.class);

  @Test
  void creaElAdministradorPorDefectoSoloSiNoHayNingunoYHayContrasena() {
    BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(4);
    new DatosIniciales(usuarios, encoder, "Clave-Admin-1").run(null);

    verify(usuarios).save(org.mockito.ArgumentMatchers.argThat(u ->
        u.getCorreo().equals(DatosIniciales.CORREO_ADMIN) && u.getRol() == Rol.ADMIN
            && encoder.matches("Clave-Admin-1", u.getClave())));
  }

  @Test
  void siYaExisteUnAdministradorNoCreaOtro() {
    when(usuarios.countByRol(Rol.ADMIN)).thenReturn(1L);

    new DatosIniciales(usuarios, new BCryptPasswordEncoder(4), "Clave-Admin-1").run(null);

    verify(usuarios, never()).save(any());
  }

  @Test
  void sinAdminPasswordNoCreaLaCuenta() {
    new DatosIniciales(usuarios, new BCryptPasswordEncoder(4), "").run(null);

    verify(usuarios, never()).save(any());
  }

  @Test
  void losUsuariosDeSpringSeBuscanEnLaBase() {
    UserDetailsService servicio = new SecurityConfig().userDetailsService(usuarios);
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl"))
        .thenReturn(Optional.of(Fabrica.usuario(1L, "ana@correo.cl", Rol.VENDEDOR)));

    assertThat(servicio.loadUserByUsername("ana@correo.cl").getAuthorities())
        .extracting("authority").containsExactly("ROLE_VENDEDOR");
    assertThatThrownBy(() -> servicio.loadUserByUsername("nadie@correo.cl"))
        .isInstanceOf(UsernameNotFoundException.class);
  }

  @Test
  void elRelojYElCodificadorEstanDisponibles() {
    assertThat(new TiempoConfig().reloj()).isNotNull();
    assertThat(new SecurityConfig().passwordEncoder().matches("x", new BCryptPasswordEncoder().encode("x"))).isTrue();
  }
}
