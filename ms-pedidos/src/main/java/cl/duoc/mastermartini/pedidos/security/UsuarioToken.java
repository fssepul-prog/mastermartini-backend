package cl.duoc.mastermartini.pedidos.security;

// Quién hace la petición, según su JWT firmado por ms-usuarios.
public record UsuarioToken(Long id, String correo, String rol) {

  public boolean esAdmin() {
    return "ADMIN".equals(rol);
  }

  // El vendedor y el administrador gestionan las ventas.
  public boolean gestionaVentas() {
    return esAdmin() || "VENDEDOR".equals(rol);
  }
}
