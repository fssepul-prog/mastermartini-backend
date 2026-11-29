package cl.duoc.mastermartini.pedidos.repository;

import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.model.Pedido;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

  List<Pedido> findByUsuarioIdOrderByFechaDesc(Long usuarioId);

  List<Pedido> findAllByOrderByFechaDesc();

  List<Pedido> findByEstadoOrderByFechaDesc(EstadoPedido estado);

  long countByUsuarioIdAndEstadoIn(Long usuarioId, Collection<EstadoPedido> estados);

  List<Pedido> findByFechaGreaterThanEqualAndFechaLessThan(LocalDateTime desde, LocalDateTime hasta);
}
