package cl.duoc.mastermartini.usuarios.config;

import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

// Crea el administrador por defecto si todavía no hay ninguno. La contraseña viene de ADMIN_PASSWORD:
// si falta, no se crea la cuenta, para que nunca exista una contraseña conocida por todos.
@Component
public class DatosIniciales implements ApplicationRunner {

  static final String CORREO_ADMIN = "admin@mastermartini.local";
  private static final Logger LOG = LoggerFactory.getLogger(DatosIniciales.class);

  private final UsuarioRepository usuarios;
  private final PasswordEncoder encoder;
  private final String claveAdmin;

  public DatosIniciales(
      UsuarioRepository usuarios, PasswordEncoder encoder, @Value("${app.admin.password:}") String claveAdmin) {
    this.usuarios = usuarios;
    this.encoder = encoder;
    this.claveAdmin = claveAdmin;
  }

  @Override
  public void run(ApplicationArguments args) {
    if (usuarios.countByRol(Rol.ADMIN) > 0) {
      return;
    }
    if (claveAdmin.isBlank()) {
      LOG.warn("No se creó el administrador por defecto: falta la variable de entorno ADMIN_PASSWORD");
      return;
    }
    Usuario admin = new Usuario();
    admin.setNombre("Administrador Master Martini");
    admin.setCorreo(CORREO_ADMIN);
    admin.setClave(encoder.encode(claveAdmin));
    admin.setRol(Rol.ADMIN);
    usuarios.save(admin);
    LOG.info("Administrador por defecto creado: {}", CORREO_ADMIN);
  }
}
