package cl.duoc.mastermartini.pedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.pedidos.dto.Respuestas.PedidoDto;
import cl.duoc.mastermartini.pedidos.dto.Solicitudes;
import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import cl.duoc.mastermartini.pedidos.model.Documento;
import cl.duoc.mastermartini.pedidos.model.Entrega;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.model.ItemPedido;
import cl.duoc.mastermartini.pedidos.model.Pedido;
import cl.duoc.mastermartini.pedidos.repository.PedidoRepository;
import cl.duoc.mastermartini.pedidos.security.UsuarioToken;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class PedidoServiceTest {

  static final Clock RELOJ = Clock.fixed(Instant.parse("2026-11-30T13:00:00Z"), ZoneId.of("UTC"));

  private final PedidoRepository repo = mock(PedidoRepository.class);
  private final CatalogoCliente catalogo = mock(CatalogoCliente.class);
  private final UsuariosCliente usuarios = mock(UsuariosCliente.class);
  private final PedidoService servicio = new PedidoService(repo, catalogo, usuarios, RELOJ);

  private final UsuarioToken ana = new UsuarioToken(2L, "ana@correo.cl", "CLIENTE");
  private final UsuarioToken vendedor = new UsuarioToken(3L, "v@mastermartini.cl", "VENDEDOR");

  @BeforeEach
  void preparar() {
    when(repo.save(any(Pedido.class))).thenAnswer(i -> i.getArgument(0));
    when(usuarios.cuenta("Bearer t")).thenReturn(
        new UsuariosCliente.Cuenta(2L, "Ana Pérez", "ana@correo.cl", "912345678", "76.123.456-0", "Pastelería"));
    when(catalogo.producto("MAR-01")).thenReturn(
        new CatalogoCliente.Producto("MAR-01", "Gran Master Hoja", "20 x 1 kg", List.of("PP", "FS"), 95990));
    when(catalogo.producto("CRE-01")).thenReturn(
        new CatalogoCliente.Producto("CRE-01", "OraSì Crema", "12 x 1 L", List.of(), 54990));
  }

  private static Solicitudes.NuevoPedido pedido(Entrega entrega, Documento documento, String razon, Solicitudes.Item... items) {
    return new Solicitudes.NuevoPedido(List.of(items), entrega, " Av. Matta 123 ", "Santiago", "Metropolitana", documento, razon);
  }

  static Pedido guardado(long id, long usuarioId, EstadoPedido estado, Entrega entrega) {
    Pedido p = new Pedido();
    p.setId(id);
    p.setUsuarioId(usuarioId);
    p.setEstado(estado);
    p.setEntrega(entrega);
    p.setDocumento(Documento.BOLETA);
    p.setFecha(LocalDateTime.now(RELOJ));
    return p;
  }

  private static void esperarError(Runnable accion, HttpStatus estado, String mensaje) {
    assertThatThrownBy(accion::run).isInstanceOfSatisfying(ErrorApi.class, e -> {
      assertThat(e.getEstado()).isEqualTo(estado);
      assertThat(e.getMessage()).isEqualTo(mensaje);
    });
  }

  @Test
  void creaElPedidoConLosPreciosDelCatalogoYLosDatosDelCliente() {
    PedidoDto p = servicio.crear(ana, pedido(Entrega.DESPACHO, Documento.FACTURA, " Pastelería Ana SpA ",
        new Solicitudes.Item("mar-01", 2), new Solicitudes.Item("CRE-01", 1), new Solicitudes.Item("MAR-01", 1)), "Bearer t");

    assertThat(p.items()).containsExactly(
        new ItemPedido("MAR-01", "Gran Master Hoja", "20 x 1 kg", "PP", 95990, 3),
        new ItemPedido("CRE-01", "OraSì Crema", "12 x 1 L", null, 54990, 1));
    assertThat(p.total()).isEqualTo(3 * 95990 + 54990);
    assertThat(p.clienteNombre()).isEqualTo("Ana Pérez");
    assertThat(p.tipoNegocio()).isEqualTo("Pastelería");
    assertThat(p.direccion()).isEqualTo("Av. Matta 123");
    assertThat(p.razonSocial()).isEqualTo("Pastelería Ana SpA");
    assertThat(p.estado()).isEqualTo(EstadoPedido.PENDIENTE);
    assertThat(p.fecha()).isEqualTo(LocalDateTime.of(2026, 11, 30, 13, 0));
  }

  @Test
  void conRetiroYBoletaNoGuardaDireccionNiRazonSocial() {
    PedidoDto p = servicio.crear(ana, pedido(Entrega.RETIRO, Documento.BOLETA, "Ignorada", new Solicitudes.Item("MAR-01", 1)), "Bearer t");

    assertThat(p.direccion()).isNull();
    assertThat(p.comuna()).isNull();
    assertThat(p.razonSocial()).isNull();
  }

  @Test
  void validaDespachoFacturaYCantidadAntesDeConsultarOtrosServicios() {
    Solicitudes.Item item = new Solicitudes.Item("MAR-01", 1);
    esperarError(() -> servicio.crear(ana, new Solicitudes.NuevoPedido(List.of(item), Entrega.DESPACHO, "Av. Matta 1", " ", null,
        Documento.BOLETA, null), "Bearer t"), HttpStatus.UNPROCESSABLE_CONTENT, "Ingresa la dirección, la comuna y la región para el despacho");
    esperarError(() -> servicio.crear(ana, pedido(Entrega.RETIRO, Documento.FACTURA, " ", item), "Bearer t"),
        HttpStatus.UNPROCESSABLE_CONTENT, "Ingresa la razón social para la factura");
    esperarError(() -> servicio.crear(ana, pedido(Entrega.RETIRO, Documento.BOLETA, null,
        new Solicitudes.Item("MAR-01", 150), new Solicitudes.Item("MAR-01", 51)), "Bearer t"),
        HttpStatus.UNPROCESSABLE_CONTENT, "La cantidad máxima por producto es 200");
    verify(usuarios, never()).cuenta(any());
    verify(repo, never()).save(any());
  }

  @Test
  void listaPorClienteYPorEstado() {
    Pedido p = guardado(7, 2, EstadoPedido.PENDIENTE, Entrega.RETIRO);
    when(repo.findByUsuarioIdOrderByFechaDesc(2L)).thenReturn(List.of(p));
    when(repo.findAllByOrderByFechaDesc()).thenReturn(List.of(p));
    when(repo.findByEstadoOrderByFechaDesc(EstadoPedido.CONFIRMADO)).thenReturn(List.of());

    assertThat(servicio.mios(2L)).extracting(PedidoDto::id).containsExactly(7L);
    assertThat(servicio.listar(null)).hasSize(1);
    assertThat(servicio.listar(EstadoPedido.CONFIRMADO)).isEmpty();
  }

  @Test
  void elDetalleLoVeSuDuenoOQuienGestionaVentas() {
    when(repo.findById(7L)).thenReturn(Optional.of(guardado(7, 2, EstadoPedido.PENDIENTE, Entrega.RETIRO)));

    assertThat(servicio.obtener(7L, ana).id()).isEqualTo(7L);
    assertThat(servicio.obtener(7L, vendedor).id()).isEqualTo(7L);
    esperarError(() -> servicio.obtener(7L, new UsuarioToken(9L, "otro@correo.cl", "CLIENTE")), HttpStatus.FORBIDDEN, "Este pedido no es tuyo");
    esperarError(() -> servicio.obtener(99L, ana), HttpStatus.NOT_FOUND, "No encontramos el pedido 99");
  }

  @Test
  void elEstadoAvanzaSoloPorElCaminoPermitido() {
    Pedido despacho = guardado(7, 2, EstadoPedido.PENDIENTE, Entrega.DESPACHO);
    when(repo.findById(7L)).thenReturn(Optional.of(despacho));

    assertThat(servicio.cambiarEstado(7L, EstadoPedido.CONFIRMADO).estado()).isEqualTo(EstadoPedido.CONFIRMADO);
    esperarError(() -> servicio.cambiarEstado(7L, EstadoPedido.LISTO_RETIRO), HttpStatus.UNPROCESSABLE_CONTENT,
        "Un pedido confirmado no puede pasar a listo retiro");
    assertThat(servicio.cambiarEstado(7L, EstadoPedido.DESPACHADO).estado()).isEqualTo(EstadoPedido.DESPACHADO);
    assertThat(servicio.cambiarEstado(7L, EstadoPedido.ENTREGADO).estado()).isEqualTo(EstadoPedido.ENTREGADO);
    assertThat(despacho.getActualizado()).isEqualTo(LocalDateTime.of(2026, 11, 30, 13, 0));
    esperarError(() -> servicio.cambiarEstado(7L, EstadoPedido.CANCELADO), HttpStatus.UNPROCESSABLE_CONTENT,
        "Un pedido entregado no puede pasar a cancelado");
  }

  @Test
  void lasReglasDeTransicionCubrenRetiroYEstadosFinales() {
    assertThat(EstadoPedido.CONFIRMADO.puedePasarA(EstadoPedido.LISTO_RETIRO, Entrega.RETIRO)).isTrue();
    assertThat(EstadoPedido.CONFIRMADO.puedePasarA(EstadoPedido.DESPACHADO, Entrega.RETIRO)).isFalse();
    assertThat(EstadoPedido.CONFIRMADO.puedePasarA(EstadoPedido.CANCELADO, Entrega.RETIRO)).isTrue();
    assertThat(EstadoPedido.LISTO_RETIRO.puedePasarA(EstadoPedido.ENTREGADO, Entrega.RETIRO)).isTrue();
    assertThat(EstadoPedido.PENDIENTE.puedePasarA(EstadoPedido.ENTREGADO, Entrega.RETIRO)).isFalse();
    assertThat(EstadoPedido.CANCELADO.puedePasarA(EstadoPedido.PENDIENTE, Entrega.RETIRO)).isFalse();
  }

  @Test
  void elClienteCancelaSoloSuPedidoPendiente() {
    Pedido p = guardado(7, 2, EstadoPedido.PENDIENTE, Entrega.RETIRO);
    when(repo.findById(7L)).thenReturn(Optional.of(p));

    esperarError(() -> servicio.cancelarPropio(7L, new UsuarioToken(9L, "otro@correo.cl", "CLIENTE")), HttpStatus.FORBIDDEN, "Este pedido no es tuyo");
    assertThat(servicio.cancelarPropio(7L, ana).estado()).isEqualTo(EstadoPedido.CANCELADO);
    esperarError(() -> servicio.cancelarPropio(7L, ana), HttpStatus.UNPROCESSABLE_CONTENT, "Solo puedes cancelar un pedido pendiente");
  }

  @Test
  void cuentaComoPendientesLosPedidosQueAunNoTerminan() {
    when(repo.countByUsuarioIdAndEstadoIn(2L, EstadoPedido.ABIERTOS)).thenReturn(2L);
    assertThat(servicio.pendientes(2L)).isEqualTo(2L);
  }
}
