package cl.duoc.mastermartini.usuarios.repository;

import cl.duoc.mastermartini.usuarios.model.EstadoCuenta;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

  Optional<Usuario> findByCorreoIgnoreCase(String correo);

  boolean existsByCorreoIgnoreCase(String correo);

  long countByRol(Rol rol);

  List<Usuario> findByEstadoAndEliminacionProgramadaParaLessThanEqual(EstadoCuenta estado, LocalDate fecha);
}
