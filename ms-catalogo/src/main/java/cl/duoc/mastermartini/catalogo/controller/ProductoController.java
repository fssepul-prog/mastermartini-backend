package cl.duoc.mastermartini.catalogo.controller;

import cl.duoc.mastermartini.catalogo.dto.ProductoSolicitud;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.Categoria;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.ProductoDto;
import cl.duoc.mastermartini.catalogo.service.CatalogoService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

// Consultar el catálogo es público; crear, editar, eliminar y subir imágenes es solo del administrador.
@RestController
@RequestMapping("/api/v1")
public class ProductoController {

  private final CatalogoService service;

  public ProductoController(CatalogoService service) {
    this.service = service;
  }

  @GetMapping("/productos")
  public List<ProductoDto> listar(
      @RequestParam(required = false) String categoria,
      @RequestParam(required = false) String sello,
      @RequestParam(required = false) String linea,
      @RequestParam(required = false) String texto) {
    return service.listar(categoria, sello, linea, texto);
  }

  @GetMapping("/productos/{codigo}")
  public ProductoDto obtener(@PathVariable String codigo) {
    return service.obtener(codigo);
  }

  @GetMapping("/categorias")
  public List<Categoria> categorias() {
    return service.categorias();
  }

  @PostMapping("/productos")
  @ResponseStatus(HttpStatus.CREATED)
  public ProductoDto crear(@Valid @RequestBody ProductoSolicitud datos) {
    return service.crear(datos);
  }

  @PutMapping("/productos/{codigo}")
  public ProductoDto actualizar(@PathVariable String codigo, @Valid @RequestBody ProductoSolicitud datos) {
    return service.actualizar(codigo, datos);
  }

  @DeleteMapping("/productos/{codigo}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void eliminar(@PathVariable String codigo) {
    service.eliminar(codigo);
  }

  @PostMapping("/productos/{codigo}/imagen")
  public ProductoDto subirImagen(@PathVariable String codigo, @RequestPart("archivo") MultipartFile archivo) {
    return service.guardarImagen(codigo, archivo);
  }
}
