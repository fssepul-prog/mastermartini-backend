package cl.duoc.mastermartini.pedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.pedidos.dto.Respuestas.ProductoVendido;
import cl.duoc.mastermartini.pedidos.dto.Respuestas.ReporteVentas;
import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import cl.duoc.mastermartini.pedidos.model.Entrega;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.model.ItemPedido;
import cl.duoc.mastermartini.pedidos.model.Pedido;
import cl.duoc.mastermartini.pedidos.repository.PedidoRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.junit.jupiter.api.Test;

class ReporteServiceTest {

  private final PedidoRepository repo = mock(PedidoRepository.class);
  private final ReporteService servicio = new ReporteService(repo, PedidoServiceTest.RELOJ);

  private static Pedido pedido(EstadoPedido estado, String tipo, ItemPedido... items) {
    Pedido p = PedidoServiceTest.guardado(1, 2, estado, Entrega.RETIRO);
    p.setTipoNegocio(tipo);
    p.setItems(List.of(items));
    p.setTotal(List.of(items).stream().mapToLong(ItemPedido::subtotal).sum());
    return p;
  }

  private static ItemPedido item(String codigo, String linea, int precio, int cantidad) {
    return new ItemPedido(codigo, "Producto " + codigo, "1 x 1 kg", linea, precio, cantidad);
  }

  @Test
  void calculaLosSeisReportesSinContarLosCancelados() {
    when(repo.findByFechaGreaterThanEqualAndFechaLessThan(
        LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0))).thenReturn(List.of(
        pedido(EstadoPedido.PENDIENTE, "Pastelería", item("MAR-01", "PP", 1000, 3), item("GEL-01", "GE", 500, 2)),
        pedido(EstadoPedido.ENTREGADO, "Heladería", item("GEL-01", "GE", 500, 4)),
        pedido(EstadoPedido.CONFIRMADO, " ", item("CRE-01", null, 2000, 1)),
        pedido(EstadoPedido.CANCELADO, "Pastelería", item("MAR-01", "PP", 1000, 50))));

    ReporteVentas r = servicio.ventas(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30));

    assertThat(r.totalVendido()).isEqualTo(4000 + 2000 + 2000);
    assertThat(r.cantidadPedidos()).isEqualTo(3);
    assertThat(r.ticketPromedio()).isEqualTo(8000 / 3);
    assertThat(r.porEstado()).containsEntry(EstadoPedido.PENDIENTE, 1L).containsEntry(EstadoPedido.CANCELADO, 1L)
        .containsEntry(EstadoPedido.DESPACHADO, 0L);
    assertThat(r.topProductos()).containsExactly(
        new ProductoVendido("GEL-01", "Producto GEL-01", 6, 3000),
        new ProductoVendido("MAR-01", "Producto MAR-01", 3, 3000),
        new ProductoVendido("CRE-01", "Producto CRE-01", 1, 2000));
    assertThat(r.porLinea()).containsExactly(
        java.util.Map.entry("GE", 3000L), java.util.Map.entry("PP", 3000L), java.util.Map.entry("Sin dato", 2000L));
    assertThat(r.porTipoNegocio()).containsExactly(
        java.util.Map.entry("Pastelería", 4000L), java.util.Map.entry("Heladería", 2000L), java.util.Map.entry("Sin dato", 2000L));
    assertThat(r.desde()).isEqualTo("2026-11-01");
  }

  @Test
  void sinFechasUsaLosUltimos30DiasYSinVentasElPromedioEsCero() {
    when(repo.findByFechaGreaterThanEqualAndFechaLessThan(
        LocalDateTime.of(2026, 11, 1, 0, 0), LocalDateTime.of(2026, 12, 1, 0, 0))).thenReturn(List.of());

    ReporteVentas r = servicio.ventas(null, null);

    assertThat(r.desde()).isEqualTo("2026-11-01");
    assertThat(r.hasta()).isEqualTo("2026-11-30");
    assertThat(r.ticketPromedio()).isZero();
    assertThat(r.topProductos()).isEmpty();
  }

  @Test
  void elInicioNoPuedeSerPosteriorAlTermino() {
    assertThatThrownBy(() -> servicio.ventas(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1)))
        .isInstanceOf(ErrorApi.class)
        .hasMessage("La fecha de inicio debe ser anterior a la de término");
  }
}
