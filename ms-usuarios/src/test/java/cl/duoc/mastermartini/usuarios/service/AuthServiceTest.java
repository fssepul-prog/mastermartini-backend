package cl.duoc.mastermartini.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.usuarios.Fabrica;
import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.dto.Solicitudes;
import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import cl.duoc.mastermartini.usuarios.security.JwtService;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

class AuthServiceTest {

  private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
  private final PasswordEncoder encoder = new BCryptPasswordEncoder(4);
  private final JwtService jwt = new JwtService(Fabrica.SECRETO, "mastermartini-usuarios", Fabrica.RELOJ);
  private final AuthService auth = new AuthService(usuarios, encoder, jwt);

  private Solicitudes.Registro registro(String tipoNegocio) {
    return new Solicitudes.Registro(
        " Ana Pérez ", " Ana@Correo.cl ", "912345678", "76.123.456-0", tipoNegocio, "secreta123", true);
  }

  @Test
  void registrarCreaUnClienteConLaClaveCifradaYDevuelveSuToken() {
    when(usuarios.save(any(Usuario.class))).thenAnswer(i -> {
      Usuario u = i.getArgument(0);
      u.setId(5L);
      return u;
    });

    Respuestas.Sesion sesion = auth.registrar(registro("Pastelería"));

    assertThat(sesion.cuenta().rol()).isEqualTo(Rol.CLIENTE);
    assertThat(sesion.cuenta().nombre()).isEqualTo("Ana Pérez");
    assertThat(sesion.cuenta().correo()).isEqualTo("ana@correo.cl");
    assertThat(jwt.validar(sesion.token()).getSubject()).isEqualTo("ana@correo.cl");
    verify(usuarios).save(org.mockito.ArgumentMatchers.argThat(u -> encoder.matches("secreta123", u.getClave())));
  }

  @Test
  void registrarConUnTipoDeNegocioDesconocidoSeRechaza() {
    assertThatThrownBy(() -> auth.registrar(registro("Ferretería")))
        .isInstanceOfSatisfying(ErrorApi.class, e -> assertThat(e.getEstado()).isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT));
    verify(usuarios, never()).save(any());
  }

  @Test
  void registrarUnCorreoRepetidoResponde409() {
    when(usuarios.existsByCorreoIgnoreCase("ana@correo.cl")).thenReturn(true);

    assertThatThrownBy(() -> auth.registrar(registro("Pastelería")))
        .isInstanceOfSatisfying(ErrorApi.class, e -> assertThat(e.getEstado()).isEqualTo(HttpStatus.CONFLICT));
  }

  @Test
  void iniciarSesionConLaClaveCorrectaDevuelveElToken() {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE);
    ana.setClave(encoder.encode("secreta123"));
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    Respuestas.Sesion sesion = auth.iniciarSesion(new Solicitudes.Login("ana@correo.cl", "secreta123"));

    assertThat(jwt.validar(sesion.token()).get("rol", String.class)).isEqualTo("CLIENTE");
  }

  @Test
  void unaClaveIncorrectaOUnCorreoDesconocidoResponden401() {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE);
    ana.setClave(encoder.encode("secreta123"));
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    assertThatThrownBy(() -> auth.iniciarSesion(new Solicitudes.Login("ana@correo.cl", "otra-clave")))
        .isInstanceOfSatisfying(ErrorApi.class, e -> assertThat(e.getEstado()).isEqualTo(HttpStatus.UNAUTHORIZED));
    assertThatThrownBy(() -> auth.iniciarSesion(new Solicitudes.Login("nadie@correo.cl", "secreta123")))
        .isInstanceOfSatisfying(ErrorApi.class, e -> assertThat(e.getEstado()).isEqualTo(HttpStatus.UNAUTHORIZED));
  }

  @Test
  void unaCuentaSuspendidaPorElAdministradorNoPuedeIniciarSesion() {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE);
    ana.setClave(encoder.encode("secreta123"));
    ana.programarEliminacion(LocalDate.of(2026, 12, 13), true);
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    assertThatThrownBy(() -> auth.iniciarSesion(new Solicitudes.Login("ana@correo.cl", "secreta123")))
        .isInstanceOfSatisfying(ErrorApi.class, e -> {
          assertThat(e.getEstado()).isEqualTo(HttpStatus.FORBIDDEN);
          assertThat(e.getMessage()).contains("2026-12-13");
        });
  }

  @Test
  void siElClienteProgramoSuEliminacionPuedeEntrarParaCancelarla() {
    Usuario ana = Fabrica.usuario(1L, "ana@correo.cl", Rol.CLIENTE);
    ana.setClave(encoder.encode("secreta123"));
    ana.programarEliminacion(LocalDate.of(2026, 12, 13), false);
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));

    Respuestas.Sesion sesion = auth.iniciarSesion(new Solicitudes.Login("ana@correo.cl", "secreta123"));

    assertThat(sesion.cuenta().eliminacionProgramadaPara()).isEqualTo(LocalDate.of(2026, 12, 13));
  }
}
