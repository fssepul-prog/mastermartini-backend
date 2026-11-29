package cl.duoc.mastermartini.catalogo.service;

import cl.duoc.mastermartini.catalogo.dto.ProductoSolicitud;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.Categoria;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.ProductoDto;
import cl.duoc.mastermartini.catalogo.exception.ErrorApi;
import cl.duoc.mastermartini.catalogo.model.Producto;
import cl.duoc.mastermartini.catalogo.repository.ProductoRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

@Service
public class CatalogoService {

  public static final Set<String> LINEAS = Set.of("PP", "FS", "GE", "RT");
  private static final Map<String, String> EXTENSIONES = Map.of("image/jpeg", "jpg", "image/png", "png");

  private final ProductoRepository repo;
  private final Path carpetaImagenes;

  public CatalogoService(ProductoRepository repo, @Value("${app.imagenes.dir}") String carpetaImagenes) {
    this.repo = repo;
    this.carpetaImagenes = Path.of(carpetaImagenes).toAbsolutePath();
  }

  // Filtros opcionales: categoría, sello, línea de negocio y texto en el nombre o el código.
  @Transactional(readOnly = true)
  public List<ProductoDto> listar(String categoria, String sello, String linea, String texto) {
    return repo.findAllByOrderByCodigoAsc().stream()
        .filter(p -> vacio(categoria) || p.getCategoria().equalsIgnoreCase(categoria))
        .filter(p -> vacio(sello) || p.getSellos().stream().anyMatch(s -> s.equalsIgnoreCase(sello)))
        .filter(p -> vacio(linea) || p.getLineas().stream().anyMatch(l -> l.equalsIgnoreCase(linea)))
        .filter(p -> vacio(texto) || normalizar(p.getNombre() + " " + p.getCodigo()).contains(normalizar(texto.trim())))
        .map(ProductoDto::de)
        .toList();
  }

  // Categorías en el orden de los códigos, con cuántos productos tiene cada una.
  @Transactional(readOnly = true)
  public List<Categoria> categorias() {
    Map<String, Long> conteo = new LinkedHashMap<>();
    repo.findAllByOrderByCodigoAsc().forEach(p -> conteo.merge(p.getCategoria(), 1L, Long::sum));
    return conteo.entrySet().stream().map(e -> new Categoria(e.getKey(), e.getValue())).toList();
  }

  @Transactional(readOnly = true)
  public ProductoDto obtener(String codigo) {
    return ProductoDto.de(buscar(codigo));
  }

  @Transactional
  public ProductoDto crear(ProductoSolicitud datos) {
    if (repo.existsByCodigoIgnoreCase(datos.codigo())) {
      throw ErrorApi.conflicto("Ya existe un producto con el código " + datos.codigo());
    }
    Producto p = new Producto();
    p.setCodigo(datos.codigo());
    return ProductoDto.de(repo.save(copiar(datos, p)));
  }

  @Transactional
  public ProductoDto actualizar(String codigo, ProductoSolicitud datos) {
    Producto p = buscar(codigo);
    if (!p.getCodigo().equalsIgnoreCase(datos.codigo())) {
      throw ErrorApi.reglaDeNegocio("El código de un producto no se puede cambiar");
    }
    return ProductoDto.de(repo.save(copiar(datos, p)));
  }

  @Transactional
  public void eliminar(String codigo) {
    repo.delete(buscar(codigo));
  }

  // Guarda la foto en la carpeta de imágenes como <código>.jpg o .png y la deja como imagen del producto.
  @Transactional
  public ProductoDto guardarImagen(String codigo, MultipartFile archivo) {
    Producto p = buscar(codigo);
    String extension = EXTENSIONES.get(archivo.getContentType());
    if (archivo.isEmpty() || extension == null) {
      throw ErrorApi.reglaDeNegocio("Sube una imagen JPG o PNG");
    }
    String nombre = p.getCodigo() + "." + extension;
    try (InputStream entrada = archivo.getInputStream()) {
      Files.createDirectories(carpetaImagenes);
      Files.copy(entrada, carpetaImagenes.resolve(nombre), StandardCopyOption.REPLACE_EXISTING);
    } catch (IOException e) {
      throw ErrorApi.servicioNoDisponible("No pudimos guardar la imagen. Intenta de nuevo.");
    }
    p.setImagen("/imagenes/" + nombre);
    p.setCredito(null);
    return ProductoDto.de(repo.save(p));
  }

  private Producto buscar(String codigo) {
    return repo.findByCodigoIgnoreCase(codigo)
        .orElseThrow(() -> ErrorApi.noEncontrado("No encontramos el producto " + codigo));
  }

  private static Producto copiar(ProductoSolicitud d, Producto p) {
    List<String> lineas = d.lineas().stream().map(String::trim).map(String::toUpperCase).distinct().toList();
    if (!LINEAS.containsAll(lineas)) {
      throw ErrorApi.reglaDeNegocio("Las líneas de negocio válidas son PP, FS, GE y RT");
    }
    p.setNombre(d.nombre().trim());
    p.setCategoria(d.categoria().trim());
    p.setFormato(d.formato().trim());
    p.setSellos(d.sellos() == null ? new ArrayList<>() : new ArrayList<>(d.sellos().stream().map(String::trim).toList()));
    p.setLineas(new ArrayList<>(lineas));
    p.setImagen(vacio(d.imagen()) ? null : d.imagen().trim());
    p.setPrecio(d.precio());
    p.setCredito(vacio(d.credito()) ? null : d.credito().trim());
    return p;
  }

  // "OraSì" y "orasi" deben coincidir: sin mayúsculas ni tildes.
  private static String normalizar(String texto) {
    return Normalizer.normalize(texto, Normalizer.Form.NFD).replaceAll("\\p{M}", "").toLowerCase();
  }

  private static boolean vacio(String texto) {
    return texto == null || texto.isBlank();
  }
}
