package cl.duoc.mastermartini.contenidos.controller;

import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDatos;
import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDto;
import cl.duoc.mastermartini.contenidos.dto.Datos.Destacar;
import cl.duoc.mastermartini.contenidos.model.TipoContenido;
import cl.duoc.mastermartini.contenidos.service.ContenidoService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Ver contenidos y sumar visitas es público (el login es opcional); crear, editar, destacar y eliminar es del administrador.
@RestController
@RequestMapping("/api/v1/contenidos")
public class ContenidoController {

  private final ContenidoService service;

  public ContenidoController(ContenidoService service) {
    this.service = service;
  }

  @GetMapping
  public List<ContenidoDto> listar(
      @RequestParam(required = false) TipoContenido tipo,
      @RequestParam(required = false) String categoria,
      @RequestParam(required = false) String linea) {
    return service.listar(tipo, categoria, linea);
  }

  @GetMapping("/populares")
  public List<ContenidoDto> populares(@RequestParam(defaultValue = "4") int limite) {
    return service.populares(limite);
  }

  @GetMapping("/{id}")
  public ContenidoDto obtener(@PathVariable Long id) {
    return service.obtener(id);
  }

  @PostMapping("/{id}/visitas")
  public Map<String, Long> registrarVisita(@PathVariable Long id) {
    return Map.of("visitas", service.registrarVisita(id));
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public ContenidoDto crear(@Valid @RequestBody ContenidoDatos datos) {
    return service.crear(datos);
  }

  @PutMapping("/{id}")
  public ContenidoDto actualizar(@PathVariable Long id, @Valid @RequestBody ContenidoDatos datos) {
    return service.actualizar(id, datos);
  }

  @PutMapping("/{id}/destacado")
  public ContenidoDto destacar(@PathVariable Long id, @RequestBody Destacar datos) {
    return service.destacar(id, datos.destacado());
  }

  @DeleteMapping("/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void eliminar(@PathVariable Long id) {
    service.eliminar(id);
  }
}
