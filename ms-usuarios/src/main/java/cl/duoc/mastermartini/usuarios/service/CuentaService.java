package cl.duoc.mastermartini.usuarios.service;

import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.dto.Solicitudes;
import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import cl.duoc.mastermartini.usuarios.model.EstadoCuenta;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.model.Usuario;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

// Gestión de cuentas: perfil propio, administración por rol y eliminación programada a 12 días.
@Service
public class CuentaService {

  public static final int DIAS_PARA_ELIMINAR = 12;

  private final UsuarioRepository usuarios;
  private final PasswordEncoder encoder;
  private final PedidosCliente pedidos;
  private final Clock reloj;

  public CuentaService(UsuarioRepository usuarios, PasswordEncoder encoder, PedidosCliente pedidos, Clock reloj) {
    this.usuarios = usuarios;
    this.encoder = encoder;
    this.pedidos = pedidos;
    this.reloj = reloj;
  }

  public Respuestas.Cuenta perfil(String correo) {
    return Respuestas.Cuenta.de(porCorreo(correo));
  }

  public Respuestas.Cuenta guardarDespacho(String correo, Solicitudes.Despacho datos) {
    Usuario u = porCorreo(correo);
    u.setDireccion(datos.direccion().trim());
    u.setComuna(datos.comuna().trim());
    u.setRegion(datos.region().trim());
    return Respuestas.Cuenta.de(usuarios.save(u));
  }

  public List<Respuestas.Cuenta> listar() {
    return usuarios.findAll().stream().map(Respuestas.Cuenta::de).toList();
  }

  public Respuestas.Cuenta crear(Solicitudes.CrearCuenta datos) {
    String correo = datos.correo().trim().toLowerCase();
    if (usuarios.existsByCorreoIgnoreCase(correo)) {
      throw ErrorApi.conflicto("Ya existe una cuenta con ese correo");
    }
    Usuario u = new Usuario();
    u.setNombre(datos.nombre().trim());
    u.setCorreo(correo);
    u.setClave(encoder.encode(datos.clave()));
    u.setTelefono(datos.telefono());
    u.setRutEmpresa(datos.rutEmpresa());
    u.setTipoNegocio(datos.tipoNegocio());
    u.setRol(datos.rol());
    return Respuestas.Cuenta.de(usuarios.save(u));
  }

  public Respuestas.Cuenta cambiarRol(Long id, Rol nuevoRol, String correoAdmin) {
    Usuario u = porId(id);
    if (u.getCorreo().equalsIgnoreCase(correoAdmin)) {
      throw ErrorApi.reglaDeNegocio("No puedes cambiar tu propio rol");
    }
    if (u.getRol() == Rol.ADMIN && nuevoRol != Rol.ADMIN && usuarios.countByRol(Rol.ADMIN) <= 1) {
      throw ErrorApi.reglaDeNegocio("Debe quedar al menos un administrador");
    }
    u.setRol(nuevoRol);
    return Respuestas.Cuenta.de(usuarios.save(u));
  }

  // El cliente confirma escribiendo su correo; mientras corre el plazo puede volver y cancelar.
  public Respuestas.Cuenta programarEliminacionPropia(String correo, String confirmacion, String autorizacion) {
    Usuario u = porCorreo(correo);
    if (!u.getCorreo().equalsIgnoreCase(confirmacion.trim())) {
      throw ErrorApi.reglaDeNegocio("El correo no coincide con tu cuenta");
    }
    return programar(u, false, autorizacion);
  }

  // Programada por un administrador: la cuenta queda suspendida hasta que se borre.
  public Respuestas.Cuenta programarEliminacionPorAdmin(Long id, String correoAdmin, String autorizacion) {
    Usuario u = porId(id);
    if (u.getCorreo().equalsIgnoreCase(correoAdmin)) {
      throw ErrorApi.reglaDeNegocio("No puedes eliminar tu propia cuenta");
    }
    return programar(u, true, autorizacion);
  }

  public Respuestas.Cuenta cancelarEliminacionPropia(String correo) {
    return cancelar(porCorreo(correo));
  }

  public Respuestas.Cuenta cancelarEliminacionPorAdmin(Long id) {
    return cancelar(porId(id));
  }

  // Todos los días a las 03:00 borra las cuentas cuyo plazo de 12 días ya venció.
  @Scheduled(cron = "0 0 3 * * *")
  public int ejecutarEliminacionesVencidas() {
    List<Usuario> vencidas = usuarios.findByEstadoAndEliminacionProgramadaParaLessThanEqual(
        EstadoCuenta.ELIMINACION_PROGRAMADA, LocalDate.now(reloj));
    usuarios.deleteAll(vencidas);
    return vencidas.size();
  }

  private Respuestas.Cuenta programar(Usuario u, boolean porAdmin, String autorizacion) {
    if (u.getRol() == Rol.CLIENTE) {
      long pendientes = pedidos.pendientesDe(u.getId(), autorizacion);
      if (pendientes > 0) {
        throw ErrorApi.conflicto("Tiene " + pendientes + " pedido(s) pendiente(s). "
            + "Para eliminar la cuenta, espera a que se resuelvan o cancélalos.");
      }
    }
    u.programarEliminacion(LocalDate.now(reloj).plusDays(DIAS_PARA_ELIMINAR), porAdmin);
    return Respuestas.Cuenta.de(usuarios.save(u));
  }

  private Respuestas.Cuenta cancelar(Usuario u) {
    u.cancelarEliminacion();
    return Respuestas.Cuenta.de(usuarios.save(u));
  }

  private Usuario porCorreo(String correo) {
    return usuarios.findByCorreoIgnoreCase(correo)
        .orElseThrow(() -> ErrorApi.noEncontrado("No encontramos la cuenta"));
  }

  private Usuario porId(Long id) {
    return usuarios.findById(id).orElseThrow(() -> ErrorApi.noEncontrado("No encontramos la cuenta"));
  }
}
