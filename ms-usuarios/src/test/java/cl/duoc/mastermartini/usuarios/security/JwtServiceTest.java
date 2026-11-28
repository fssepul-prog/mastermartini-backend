package cl.duoc.mastermartini.usuarios.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cl.duoc.mastermartini.usuarios.Fabrica;
import cl.duoc.mastermartini.usuarios.model.Rol;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import java.time.Clock;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

  private final JwtService jwt = new JwtService(Fabrica.SECRETO, "mastermartini-usuarios", Fabrica.RELOJ);

  @Test
  void elTokenLlevaCorreoRolIdYNombre() {
    Claims datos = jwt.validar(jwt.generar(Fabrica.usuario(7L, "ana@correo.cl", Rol.VENDEDOR)));

    assertThat(datos.getSubject()).isEqualTo("ana@correo.cl");
    assertThat(datos.get("rol", String.class)).isEqualTo("VENDEDOR");
    assertThat(datos.get("id", Long.class)).isEqualTo(7L);
    assertThat(datos.get("nombre", String.class)).isEqualTo("Usuario 7");
  }

  @Test
  void unTokenAlteradoSeRechaza() {
    String token = jwt.generar(Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE));

    assertThatThrownBy(() -> jwt.validar(token + "x")).isInstanceOf(JwtException.class);
  }

  @Test
  void unTokenVencidoSeRechaza() {
    String token = jwt.generar(Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE));
    Clock dosHorasDespues = Clock.offset(Fabrica.RELOJ, JwtService.VIGENCIA.plusHours(1));
    JwtService masTarde = new JwtService(Fabrica.SECRETO, "mastermartini-usuarios", dosHorasDespues);

    assertThatThrownBy(() -> masTarde.validar(token)).isInstanceOf(JwtException.class);
  }

  @Test
  void unTokenDeOtroEmisorSeRechaza() {
    String token = new JwtService(Fabrica.SECRETO, "otro-sistema", Fabrica.RELOJ)
        .generar(Fabrica.usuario(1L, "ana@correo.cl", Rol.ADMIN));

    assertThatThrownBy(() -> jwt.validar(token)).isInstanceOf(JwtException.class);
  }

  @Test
  void sinSecretoElServicioNoArranca() {
    assertThatThrownBy(() -> new JwtService(" ", "mastermartini-usuarios", Clock.system(ZoneId.of("UTC"))))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("JWT_SECRET");
  }
}
