package cl.duoc.mastermartini.contenidos.controller;

import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Permite comprobar que el microservicio está encendido, sin iniciar sesión.
@RestController
@RequestMapping("/api/v1/estado")
public class EstadoController {

  private final String servicio;

  public EstadoController(@Value("${spring.application.name}") String servicio) {
    this.servicio = servicio;
  }

  @GetMapping
  public Map<String, String> estado() {
    return Map.of("servicio", servicio, "estado", "activo");
  }
}
