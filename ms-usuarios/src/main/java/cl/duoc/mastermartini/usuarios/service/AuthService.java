package cl.duoc.mastermartini.usuarios.service;

import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.dto.Solicitudes;
import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import cl.duoc.mastermartini.usuarios.security.JwtService;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

  // Mismas opciones que el campo "Tipo de negocio" del registro en la app.
  public static final List<String> TIPOS_DE_NEGOCIO =
      List.of("Pastelería", "Panadería", "Chocolatería", "Heladería", "Restaurante o casino", "Otro");

  private final UsuarioRepository usuarios;
  private final PasswordEncoder encoder;
  private final JwtService jwt;

  public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
    this.usuarios = usuarios;
    this.encoder = encoder;
    this.jwt = jwt;
  }

  // Desde la app solo se crean cuentas de cliente.
  public Respuestas.Sesion registrar(Solicitudes.Registro datos) {
    if (!TIPOS_DE_NEGOCIO.contains(datos.tipoNegocio())) {
      throw ErrorApi.reglaDeNegocio("Elige el tipo de negocio");
    }
    String correo = datos.correo().trim().toLowerCase();
    if (usuarios.existsByCorreoIgnoreCase(correo)) {
      throw ErrorApi.conflicto("Ya existe una cuenta con ese correo");
    }
    Usuario u = new Usuario();
    u.setNombre(datos.nombre().trim());
    u.setCorreo(correo);
    u.setClave(encoder.encode(datos.clave()));
    u.setTelefono(datos.telefono().trim());
    u.setRutEmpresa(datos.rutEmpresa().trim());
    u.setTipoNegocio(datos.tipoNegocio());
    u.setRol(Rol.CLIENTE);
    Usuario guardado = usuarios.save(u);
    return new Respuestas.Sesion(jwt.generar(guardado), Respuestas.Cuenta.de(guardado));
  }

  public Respuestas.Sesion iniciarSesion(Solicitudes.Login datos) {
    Usuario u = usuarios.findByCorreoIgnoreCase(datos.correo().trim())
        .filter(encontrado -> encoder.matches(datos.clave(), encontrado.getClave()))
        .orElseThrow(() -> ErrorApi.noAutorizado("Correo o contraseña incorrectos"));
    if (u.suspendida()) {
      throw ErrorApi.prohibido(
          "Tu cuenta fue suspendida por un administrador y se eliminará el " + u.getEliminacionProgramadaPara());
    }
    return new Respuestas.Sesion(jwt.generar(u), Respuestas.Cuenta.de(u));
  }
}
