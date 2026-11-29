package cl.duoc.mastermartini.contenidos.security;

// Quién hace la petición, según su JWT firmado por ms-usuarios.
public record UsuarioToken(Long id, String correo, String rol) {

  public boolean esAdmin() {
    return "ADMIN".equals(rol);
  }
}
