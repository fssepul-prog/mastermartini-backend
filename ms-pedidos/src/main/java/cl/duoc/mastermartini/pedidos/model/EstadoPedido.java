package cl.duoc.mastermartini.pedidos.model;

import java.util.Set;

// Ciclo de un pedido. Cada estado sabe a cuáles puede pasar; ENTREGADO y CANCELADO son finales.
public enum EstadoPedido {
  PENDIENTE, CONFIRMADO, DESPACHADO, LISTO_RETIRO, ENTREGADO, CANCELADO;

  public static final Set<EstadoPedido> ABIERTOS = Set.of(PENDIENTE, CONFIRMADO, DESPACHADO, LISTO_RETIRO);

  public boolean puedePasarA(EstadoPedido siguiente, Entrega entrega) {
    return switch (this) {
      case PENDIENTE -> siguiente == CONFIRMADO || siguiente == CANCELADO;
      case CONFIRMADO -> siguiente == CANCELADO
          || siguiente == (entrega == Entrega.DESPACHO ? DESPACHADO : LISTO_RETIRO);
      case DESPACHADO, LISTO_RETIRO -> siguiente == ENTREGADO;
      case ENTREGADO, CANCELADO -> false;
    };
  }
}
