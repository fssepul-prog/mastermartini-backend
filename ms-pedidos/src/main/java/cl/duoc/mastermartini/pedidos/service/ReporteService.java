package cl.duoc.mastermartini.pedidos.service;

import cl.duoc.mastermartini.pedidos.dto.Respuestas.ProductoVendido;
import cl.duoc.mastermartini.pedidos.dto.Respuestas.ReporteVentas;
import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.model.ItemPedido;
import cl.duoc.mastermartini.pedidos.model.Pedido;
import cl.duoc.mastermartini.pedidos.repository.PedidoRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.ToLongFunction;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// Reportes de ventas para el administrador. Lo vendido excluye los pedidos cancelados.
@Service
public class ReporteService {

  public static final int DIAS_POR_DEFECTO = 30;
  static final String SIN_DATO = "Sin dato";

  private final PedidoRepository pedidos;
  private final Clock reloj;

  public ReporteService(PedidoRepository pedidos, Clock reloj) {
    this.pedidos = pedidos;
    this.reloj = reloj;
  }

  // Sin fechas muestra los últimos 30 días. Ambas fechas se incluyen completas.
  @Transactional(readOnly = true)
  public ReporteVentas ventas(LocalDate desde, LocalDate hasta) {
    LocalDate fin = hasta != null ? hasta : LocalDate.now(reloj);
    LocalDate inicio = desde != null ? desde : fin.minusDays(DIAS_POR_DEFECTO - 1L);
    if (inicio.isAfter(fin)) {
      throw ErrorApi.reglaDeNegocio("La fecha de inicio debe ser anterior a la de término");
    }
    List<Pedido> delPeriodo =
        pedidos.findByFechaGreaterThanEqualAndFechaLessThan(inicio.atStartOfDay(), fin.plusDays(1).atStartOfDay());
    List<Pedido> vendidos = delPeriodo.stream().filter(p -> p.getEstado() != EstadoPedido.CANCELADO).toList();

    long total = vendidos.stream().mapToLong(Pedido::getTotal).sum();
    long cantidad = vendidos.size();

    Map<EstadoPedido, Long> porEstado = new EnumMap<>(EstadoPedido.class);
    for (EstadoPedido e : EstadoPedido.values()) {
      porEstado.put(e, 0L);
    }
    delPeriodo.forEach(p -> porEstado.merge(p.getEstado(), 1L, Long::sum));

    List<ItemPedido> items = vendidos.stream().flatMap(p -> p.getItems().stream()).toList();
    List<ProductoVendido> top = items.stream()
        .collect(Collectors.groupingBy(ItemPedido::codigo, LinkedHashMap::new, Collectors.toList()))
        .values().stream()
        .map(lista -> new ProductoVendido(lista.get(0).codigo(), lista.get(0).nombre(),
            lista.stream().mapToLong(ItemPedido::cantidad).sum(), lista.stream().mapToLong(ItemPedido::subtotal).sum()))
        .sorted(Comparator.comparingLong(ProductoVendido::unidades).reversed().thenComparing(ProductoVendido::codigo))
        .limit(5)
        .toList();

    return new ReporteVentas(inicio.toString(), fin.toString(), total, cantidad, cantidad == 0 ? 0 : total / cantidad,
        porEstado, top,
        sumarPor(items, ItemPedido::linea, ItemPedido::subtotal),
        sumarPor(vendidos, Pedido::getTipoNegocio, Pedido::getTotal));
  }

  // Suma montos por grupo, de mayor a menor, para mostrarlos como barras ordenadas.
  private static <T> Map<String, Long> sumarPor(List<T> datos, Function<T, String> grupo, ToLongFunction<T> monto) {
    Map<String, Long> sumas = datos.stream().collect(Collectors.groupingBy(
        d -> {
          String g = grupo.apply(d);
          return g == null || g.isBlank() ? SIN_DATO : g;
        },
        Collectors.summingLong(monto)));
    return sumas.entrySet().stream()
        .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
  }
}
