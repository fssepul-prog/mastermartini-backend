package cl.duoc.mastermartini.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.usuarios.Fabrica;
import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.dto.Solicitudes;
import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import cl.duoc.mastermartini.usuarios.model.EstadoCuenta;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

class CuentaServiceTest {

  private static final LocalDate HOY = LocalDate.now(Fabrica.RELOJ);
  private static final String TOKEN = "Bearer token";

  private final UsuarioRepository usuarios = mock(UsuarioRepository.class);
  private final PedidosCliente pedidos = mock(PedidosCliente.class);
  private final CuentaService cuentas =
      new CuentaService(usuarios, new BCryptPasswordEncoder(4), pedidos, Fabrica.RELOJ);

  private final Usuario admin = Fabrica.usuario(1L, "admin@mastermartini.local", Rol.ADMIN);
  private final Usuario ana = Fabrica.usuario(2L, "ana@correo.cl", Rol.CLIENTE);

  @BeforeEach
  void preparar() {
    when(usuarios.save(any(Usuario.class))).thenAnswer(i -> i.getArgument(0));
    when(usuarios.findById(1L)).thenReturn(Optional.of(admin));
    when(usuarios.findById(2L)).thenReturn(Optional.of(ana));
    when(usuarios.findByCorreoIgnoreCase("ana@correo.cl")).thenReturn(Optional.of(ana));
  }

  private static void esperarError(Runnable accion, HttpStatus estado) {
    assertThatThrownBy(accion::run)
        .isInstanceOfSatisfying(ErrorApi.class, e -> assertThat(e.getEstado()).isEqualTo(estado));
  }

  @Test
  void perfilYListadoDevuelvenLasCuentasSinLaClave() {
    when(usuarios.findAll()).thenReturn(List.of(admin, ana));

    assertThat(cuentas.perfil("ana@correo.cl").correo()).isEqualTo("ana@correo.cl");
    assertThat(cuentas.listar()).extracting(Respuestas.Cuenta::rol).containsExactly(Rol.ADMIN, Rol.CLIENTE);
  }

  @Test
  void guardaLaDireccionDeDespachoSinEspaciosSobrantes() {
    Respuestas.Cuenta c = cuentas.guardarDespacho("ana@correo.cl", new Solicitudes.Despacho(" Av. Matta 123 ", "Santiago ", " Metropolitana"));

    assertThat(c.direccion()).isEqualTo("Av. Matta 123");
    assertThat(c.comuna()).isEqualTo("Santiago");
    assertThat(c.region()).isEqualTo("Metropolitana");
  }

  @Test
  void unaCuentaQueNoExisteResponde404() {
    esperarError(() -> cuentas.perfil("nadie@correo.cl"), HttpStatus.NOT_FOUND);
    esperarError(() -> cuentas.cancelarEliminacionPorAdmin(99L), HttpStatus.NOT_FOUND);
  }

  @Test
  void elAdministradorCreaCuentasConElRolElegido() {
    Respuestas.Cuenta creada = cuentas.crear(new Solicitudes.CrearCuenta(
        "Pedro Soto", " Pedro@Mastermartini.cl ", null, null, null, "clave-segura", Rol.VENDEDOR));

    assertThat(creada.rol()).isEqualTo(Rol.VENDEDOR);
    assertThat(creada.correo()).isEqualTo("pedro@mastermartini.cl");
  }

  @Test
  void noSePuedeCrearUnaCuentaConUnCorreoRepetido() {
    when(usuarios.existsByCorreoIgnoreCase("ana@correo.cl")).thenReturn(true);

    esperarError(() -> cuentas.crear(new Solicitudes.CrearCuenta(
        "Ana", "ana@correo.cl", null, null, null, "clave-segura", Rol.CLIENTE)), HttpStatus.CONFLICT);
  }

  @Test
  void cambiarElRolDeOtraCuenta() {
    assertThat(cuentas.cambiarRol(2L, Rol.VENDEDOR, "admin@mastermartini.local").rol()).isEqualTo(Rol.VENDEDOR);
  }

  @Test
  void elAdministradorNoPuedeCambiarSuPropioRol() {
    esperarError(() -> cuentas.cambiarRol(1L, Rol.CLIENTE, "admin@mastermartini.local"),
        HttpStatus.UNPROCESSABLE_CONTENT);
  }

  @Test
  void noSePuedeDegradarAlUltimoAdministrador() {
    Usuario otroAdmin = Fabrica.usuario(3L, "otro@mastermartini.local", Rol.ADMIN);
    when(usuarios.findById(3L)).thenReturn(Optional.of(otroAdmin));
    when(usuarios.countByRol(Rol.ADMIN)).thenReturn(1L);

    esperarError(() -> cuentas.cambiarRol(3L, Rol.CLIENTE, "admin@mastermartini.local"),
        HttpStatus.UNPROCESSABLE_CONTENT);

    when(usuarios.countByRol(Rol.ADMIN)).thenReturn(2L);
    assertThat(cuentas.cambiarRol(3L, Rol.CLIENTE, "admin@mastermartini.local").rol()).isEqualTo(Rol.CLIENTE);
  }

  @Test
  void elClienteProgramaSuEliminacionParaDentroDe12Dias() {
    Respuestas.Cuenta cuenta = cuentas.programarEliminacionPropia("ana@correo.cl", " ANA@correo.cl ", TOKEN);

    assertThat(cuenta.estado()).isEqualTo(EstadoCuenta.ELIMINACION_PROGRAMADA);
    assertThat(cuenta.eliminacionProgramadaPara()).isEqualTo(HOY.plusDays(12));
    assertThat(cuenta.eliminacionPorAdmin()).isFalse();
    verify(pedidos).pendientesDe(2L, TOKEN);
  }

  @Test
  void siElCorreoNoCoincideNoSeProgramaLaEliminacion() {
    esperarError(() -> cuentas.programarEliminacionPropia("ana@correo.cl", "otro@correo.cl", TOKEN),
        HttpStatus.UNPROCESSABLE_CONTENT);
    verify(usuarios, never()).save(any());
  }

  @Test
  void conPedidosPendientesLaEliminacionSeBloquea() {
    when(pedidos.pendientesDe(2L, TOKEN)).thenReturn(2L);

    assertThatThrownBy(() -> cuentas.programarEliminacionPropia("ana@correo.cl", "ana@correo.cl", TOKEN))
        .isInstanceOfSatisfying(ErrorApi.class, e -> {
          assertThat(e.getEstado()).isEqualTo(HttpStatus.CONFLICT);
          assertThat(e.getMessage()).contains("2 pedido(s) pendiente(s)");
        });
    assertThat(ana.getEstado()).isEqualTo(EstadoCuenta.ACTIVA);
  }

  @Test
  void elAdministradorProgramaLaEliminacionYLaCuentaQuedaSuspendida() {
    Respuestas.Cuenta cuenta = cuentas.programarEliminacionPorAdmin(2L, "admin@mastermartini.local", TOKEN);

    assertThat(cuenta.eliminacionPorAdmin()).isTrue();
    assertThat(cuenta.eliminacionProgramadaPara()).isEqualTo(HOY.plusDays(12));
    assertThat(ana.suspendida()).isTrue();
  }

  @Test
  void lasCuentasDelPersonalNoConsultanPedidos() {
    Usuario vendedor = Fabrica.usuario(4L, "vendedor@mastermartini.cl", Rol.VENDEDOR);
    when(usuarios.findById(4L)).thenReturn(Optional.of(vendedor));

    cuentas.programarEliminacionPorAdmin(4L, "admin@mastermartini.local", TOKEN);

    verify(pedidos, never()).pendientesDe(anyLong(), anyString());
  }

  @Test
  void elAdministradorNoPuedeEliminarSuPropiaCuenta() {
    esperarError(() -> cuentas.programarEliminacionPorAdmin(1L, "admin@mastermartini.local", TOKEN),
        HttpStatus.UNPROCESSABLE_CONTENT);
  }

  @Test
  void cancelarDevuelveLaCuentaAlEstadoActivo() {
    ana.programarEliminacion(HOY.plusDays(12), false);
    assertThat(cuentas.cancelarEliminacionPropia("ana@correo.cl").estado()).isEqualTo(EstadoCuenta.ACTIVA);

    ana.programarEliminacion(HOY.plusDays(12), true);
    Respuestas.Cuenta cuenta = cuentas.cancelarEliminacionPorAdmin(2L);
    assertThat(cuenta.estado()).isEqualTo(EstadoCuenta.ACTIVA);
    assertThat(cuenta.eliminacionProgramadaPara()).isNull();
    assertThat(cuenta.eliminacionPorAdmin()).isFalse();
  }

  @Test
  void laTareaDiariaBorraSoloLasCuentasConElPlazoVencido() {
    when(usuarios.findByEstadoAndEliminacionProgramadaParaLessThanEqual(EstadoCuenta.ELIMINACION_PROGRAMADA, HOY))
        .thenReturn(List.of(ana));

    assertThat(cuentas.ejecutarEliminacionesVencidas()).isEqualTo(1);
    verify(usuarios).deleteAll(List.of(ana));
  }
}
