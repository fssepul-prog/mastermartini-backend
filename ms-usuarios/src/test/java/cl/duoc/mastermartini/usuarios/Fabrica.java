package cl.duoc.mastermartini.usuarios;

import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

// Datos de prueba comunes.
public final class Fabrica {

  public static final String SECRETO = "c2VjcmV0by1kZS1wcnVlYmEtcGFyYS1tYXN0ZXItbWFydGluaS0zMmJ5dGVz";
  public static final Clock RELOJ = Clock.fixed(Instant.parse("2026-12-01T12:00:00Z"), ZoneId.of("UTC"));

  private Fabrica() {}

  public static Usuario usuario(Long id, String correo, Rol rol) {
    Usuario u = new Usuario();
    u.setId(id);
    u.setNombre("Usuario " + id);
    u.setCorreo(correo);
    u.setClave("hash");
    u.setRol(rol);
    return u;
  }
}
