package cl.duoc.mastermartini.catalogo.repository;

import cl.duoc.mastermartini.catalogo.model.Producto;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<Producto, Long> {

  Optional<Producto> findByCodigoIgnoreCase(String codigo);

  boolean existsByCodigoIgnoreCase(String codigo);

  List<Producto> findAllByOrderByCodigoAsc();
}
