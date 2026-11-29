package cl.duoc.mastermartini.usuarios.dto;

import cl.duoc.mastermartini.usuarios.model.EstadoCuenta;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import java.time.LocalDate;

// Lo que la API devuelve a la app. Nunca incluye la contraseña.
public final class Respuestas {

  private Respuestas() {}

  public record Cuenta(
      Long id,
      String nombre,
      String correo,
      String telefono,
      String rutEmpresa,
      String tipoNegocio,
      Rol rol,
      EstadoCuenta estado,
      LocalDate eliminacionProgramadaPara,
      boolean eliminacionPorAdmin,
      String direccion,
      String comuna,
      String region) {

    public static Cuenta de(Usuario u) {
      return new Cuenta(
          u.getId(), u.getNombre(), u.getCorreo(), u.getTelefono(), u.getRutEmpresa(), u.getTipoNegocio(),
          u.getRol(), u.getEstado(), u.getEliminacionProgramadaPara(), u.isEliminacionPorAdmin(),
          u.getDireccion(), u.getComuna(), u.getRegion());
    }
  }

  public record Sesion(String token, Cuenta cuenta) {}
}
