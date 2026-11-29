package cl.duoc.mastermartini.usuarios.controller;

import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.dto.Solicitudes;
import cl.duoc.mastermartini.usuarios.service.CuentaService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Rutas /me: la cuenta de quien inició sesión. El resto es exclusivo del administrador (ver SecurityConfig).
@RestController
@RequestMapping("/api/v1/usuarios")
public class CuentaController {

  private final CuentaService cuentas;

  public CuentaController(CuentaService cuentas) {
    this.cuentas = cuentas;
  }

  @GetMapping("/me")
  public Respuestas.Cuenta miPerfil(Principal usuario) {
    return cuentas.perfil(usuario.getName());
  }

  @PutMapping("/me/despacho")
  public Respuestas.Cuenta guardarDespacho(Principal usuario, @Valid @RequestBody Solicitudes.Despacho datos) {
    return cuentas.guardarDespacho(usuario.getName(), datos);
  }

  @PostMapping("/me/eliminacion")
  public Respuestas.Cuenta programarMiEliminacion(
      Principal usuario,
      @Valid @RequestBody Solicitudes.ConfirmarEliminacion datos,
      @RequestHeader("Authorization") String autorizacion) {
    return cuentas.programarEliminacionPropia(usuario.getName(), datos.correo(), autorizacion);
  }

  @DeleteMapping("/me/eliminacion")
  public Respuestas.Cuenta cancelarMiEliminacion(Principal usuario) {
    return cuentas.cancelarEliminacionPropia(usuario.getName());
  }

  @GetMapping
  public List<Respuestas.Cuenta> listar() {
    return cuentas.listar();
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public Respuestas.Cuenta crear(@Valid @RequestBody Solicitudes.CrearCuenta datos) {
    return cuentas.crear(datos);
  }

  @PutMapping("/{id}/rol")
  public Respuestas.Cuenta cambiarRol(
      @PathVariable Long id, @Valid @RequestBody Solicitudes.CambiarRol datos, Principal admin) {
    return cuentas.cambiarRol(id, datos.rol(), admin.getName());
  }

  @PostMapping("/{id}/eliminacion")
  public Respuestas.Cuenta programarEliminacion(
      @PathVariable Long id, Principal admin, @RequestHeader("Authorization") String autorizacion) {
    return cuentas.programarEliminacionPorAdmin(id, admin.getName(), autorizacion);
  }

  @DeleteMapping("/{id}/eliminacion")
  public Respuestas.Cuenta cancelarEliminacion(@PathVariable Long id) {
    return cuentas.cancelarEliminacionPorAdmin(id);
  }
}
