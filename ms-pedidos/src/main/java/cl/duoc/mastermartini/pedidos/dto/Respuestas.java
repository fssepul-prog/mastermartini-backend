package cl.duoc.mastermartini.pedidos.dto;

import cl.duoc.mastermartini.pedidos.model.Documento;
import cl.duoc.mastermartini.pedidos.model.Entrega;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.model.ItemPedido;
import cl.duoc.mastermartini.pedidos.model.Pedido;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class Respuestas {

  private Respuestas() {}

  public record PedidoDto(
      Long id, Long usuarioId, String clienteNombre, String clienteCorreo, String clienteTelefono, String rutEmpresa,
      String tipoNegocio, Entrega entrega, String direccion, String comuna, String region, Documento documento,
      String razonSocial, EstadoPedido estado, List<ItemPedido> items, long total, LocalDateTime fecha) {

    public static PedidoDto de(Pedido p) {
      return new PedidoDto(
          p.getId(), p.getUsuarioId(), p.getClienteNombre(), p.getClienteCorreo(), p.getClienteTelefono(),
          p.getRutEmpresa(), p.getTipoNegocio(), p.getEntrega(), p.getDireccion(), p.getComuna(), p.getRegion(),
          p.getDocumento(), p.getRazonSocial(), p.getEstado(), List.copyOf(p.getItems()), p.getTotal(), p.getFecha());
    }
  }

  public record ProductoVendido(String codigo, String nombre, long unidades, long monto) {}

  // Reporte del período: los pedidos cancelados cuentan en "porEstado" pero no en lo vendido.
  public record ReporteVentas(
      String desde, String hasta, long totalVendido, long cantidadPedidos, long ticketPromedio,
      Map<EstadoPedido, Long> porEstado, List<ProductoVendido> topProductos,
      Map<String, Long> porLinea, Map<String, Long> porTipoNegocio) {}
}
