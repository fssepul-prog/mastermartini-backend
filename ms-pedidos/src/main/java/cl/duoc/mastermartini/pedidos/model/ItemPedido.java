package cl.duoc.mastermartini.pedidos.model;

import jakarta.persistence.Embeddable;

// Copia del producto al momento de comprar: si después cambia el precio en el catálogo, el pedido no cambia.
// La línea es la principal del producto (la primera) y se usa en el reporte de ventas por línea de negocio.
@Embeddable
public record ItemPedido(String codigo, String nombre, String formato, String linea, int precio, int cantidad) {

  public long subtotal() {
    return (long) precio * cantidad;
  }
}
