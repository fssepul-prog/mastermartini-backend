package cl.duoc.mastermartini.pedidos.config;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

class SecurityConfigTest {

  @Test
  void noHayUsuariosLocalesConContrasena() {
    assertThatThrownBy(() -> new SecurityConfig().sinUsuariosLocales().loadUserByUsername("ana@correo.cl"))
        .isInstanceOf(UsernameNotFoundException.class);
  }
}
