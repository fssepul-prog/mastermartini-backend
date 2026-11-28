package cl.duoc.mastermartini.usuarios.controller;

import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.dto.Solicitudes;
import cl.duoc.mastermartini.usuarios.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  @PostMapping("/registro")
  @ResponseStatus(HttpStatus.CREATED)
  public Respuestas.Sesion registrar(@Valid @RequestBody Solicitudes.Registro datos) {
    return auth.registrar(datos);
  }

  @PostMapping("/login")
  public Respuestas.Sesion iniciarSesion(@Valid @RequestBody Solicitudes.Login datos) {
    return auth.iniciarSesion(datos);
  }
}
