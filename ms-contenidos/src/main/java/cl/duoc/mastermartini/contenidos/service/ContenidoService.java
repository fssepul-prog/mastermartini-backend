package cl.duoc.mastermartini.contenidos.service;

import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDatos;
import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDto;
import cl.duoc.mastermartini.contenidos.dto.Datos.IngredienteDato;
import cl.duoc.mastermartini.contenidos.dto.Datos.ModuloDato;
import cl.duoc.mastermartini.contenidos.dto.Datos.Receta;
import cl.duoc.mastermartini.contenidos.dto.Datos.Video;
import cl.duoc.mastermartini.contenidos.exception.ErrorApi;
import cl.duoc.mastermartini.contenidos.model.Contenido;
import cl.duoc.mastermartini.contenidos.model.Ingrediente;
import cl.duoc.mastermartini.contenidos.model.Modulo;
import cl.duoc.mastermartini.contenidos.model.TipoContenido;
import cl.duoc.mastermartini.contenidos.repository.ContenidoRepository;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ContenidoService {

  // Primero los destacados por el administrador, después los más vistos.
  private static final Comparator<Contenido> POPULARIDAD = Comparator.comparing(Contenido::isDestacado).reversed()
      .thenComparing(Comparator.comparingLong(Contenido::getVisitas).reversed())
      .thenComparing(Contenido::getId);

  private final ContenidoRepository repo;

  public ContenidoService(ContenidoRepository repo) {
    this.repo = repo;
  }

  @Transactional(readOnly = true)
  public List<ContenidoDto> listar(TipoContenido tipo, String categoria, String linea) {
    return repo.findAllByOrderByIdAsc().stream()
        .filter(c -> tipo == null || c.getTipo() == tipo)
        .filter(c -> vacio(categoria) || c.getCategoria().equalsIgnoreCase(categoria))
        .filter(c -> vacio(linea) || c.getLinea().equalsIgnoreCase(linea))
        .map(ContenidoService::aDto)
        .toList();
  }

  @Transactional(readOnly = true)
  public List<ContenidoDto> populares(int limite) {
    return repo.findAll().stream().sorted(POPULARIDAD).limit(Math.max(1, limite)).map(ContenidoService::aDto).toList();
  }

  @Transactional(readOnly = true)
  public ContenidoDto obtener(Long id) {
    return aDto(buscar(id));
  }

  // La app la llama cada vez que alguien abre el detalle: alimenta el ranking de populares.
  @Transactional
  public long registrarVisita(Long id) {
    Contenido c = buscar(id);
    c.setVisitas(c.getVisitas() + 1);
    return c.getVisitas();
  }

  @Transactional
  public ContenidoDto crear(ContenidoDatos datos) {
    return aDto(repo.save(copiar(datos, new Contenido())));
  }

  @Transactional
  public ContenidoDto actualizar(Long id, ContenidoDatos datos) {
    return aDto(repo.save(copiar(datos, buscar(id))));
  }

  @Transactional
  public ContenidoDto destacar(Long id, boolean destacado) {
    Contenido c = buscar(id);
    c.setDestacado(destacado);
    return aDto(c);
  }

  @Transactional
  public void eliminar(Long id) {
    repo.delete(buscar(id));
  }

  private Contenido buscar(Long id) {
    return repo.findById(id).orElseThrow(() -> ErrorApi.noEncontrado("No encontramos el contenido " + id));
  }

  private static Contenido copiar(ContenidoDatos d, Contenido c) {
    List<ModuloDato> modulos = lista(d.modulos());
    if (d.tipo() == TipoContenido.CURSO && modulos.isEmpty()) {
      throw ErrorApi.reglaDeNegocio("Un curso necesita al menos un módulo");
    }
    if (d.tipo() != TipoContenido.CURSO && d.video() == null) {
      throw ErrorApi.reglaDeNegocio("Una receta o un video necesita su video de YouTube");
    }
    c.setTipo(d.tipo());
    c.setCategoria(d.categoria().trim());
    c.setLinea(d.linea());
    c.setTitulo(d.titulo().trim());
    c.setDetalle(d.detalle().trim());
    c.setDescripcion(d.descripcion().trim());
    c.setImagen(vacio(d.imagen()) ? null : d.imagen().trim());
    c.setVideoTitulo(d.video() == null ? null : d.video().titulo());
    c.setVideoId(d.video() == null ? null : d.video().videoId());
    c.setDestacado(Boolean.TRUE.equals(d.destacado()));
    Receta r = d.receta() == null ? new Receta(null, null, null) : d.receta();
    reemplazar(c.getIngredientes(), lista(r.ingredientes()).stream().map(i -> new Ingrediente(i.nombre(), i.cantidad())).toList());
    reemplazar(c.getImplementos(), lista(r.implementos()));
    reemplazar(c.getResumen(), lista(r.resumen()));
    reemplazar(c.getInsumos(), lista(d.insumos()));
    reemplazar(c.getModulos(), modulos.stream().map(ContenidoService::aModulo).toList());
    return c;
  }

  private static Modulo aModulo(ModuloDato d) {
    Modulo m = new Modulo();
    m.setTitulo(d.titulo().trim());
    m.setDetalle(d.detalle().trim());
    m.setVideoTitulo(d.video().titulo());
    m.setVideoId(d.video().videoId());
    Receta r = d.receta() == null ? new Receta(null, null, null) : d.receta();
    m.setIngredientes(new ArrayList<>(lista(r.ingredientes()).stream().map(i -> new Ingrediente(i.nombre(), i.cantidad())).toList()));
    m.setImplementos(new ArrayList<>(lista(r.implementos())));
    m.setResumen(new ArrayList<>(lista(r.resumen())));
    m.setInsumos(new ArrayList<>(lista(d.insumos())));
    return m;
  }

  static ContenidoDto aDto(Contenido c) {
    Video video = c.getVideoId() == null ? null : new Video(c.getVideoTitulo(), c.getVideoId());
    return new ContenidoDto(c.getId(), c.getTipo(), c.getCategoria(), c.getLinea(), c.getTitulo(), c.getDetalle(),
        c.getDescripcion(), c.getImagen(), video, receta(c.getIngredientes(), c.getImplementos(), c.getResumen()),
        List.copyOf(c.getInsumos()), c.isDestacado(), c.getVisitas(),
        c.getModulos().stream().map(m -> new ModuloDato(m.getTitulo(), m.getDetalle(),
            new Video(m.getVideoTitulo(), m.getVideoId()), receta(m.getIngredientes(), m.getImplementos(), m.getResumen()),
            List.copyOf(m.getInsumos()))).toList());
  }

  // Sin ingredientes, implementos ni pasos no hay receta: la app oculta esas secciones.
  private static Receta receta(List<Ingrediente> ingredientes, List<String> implementos, List<String> resumen) {
    if (ingredientes.isEmpty() && implementos.isEmpty() && resumen.isEmpty()) {
      return null;
    }
    return new Receta(ingredientes.stream().map(i -> new IngredienteDato(i.nombre(), i.cantidad())).toList(),
        List.copyOf(implementos), List.copyOf(resumen));
  }

  private static <T> void reemplazar(List<T> actual, List<T> nueva) {
    actual.clear();
    actual.addAll(nueva);
  }

  private static <T> List<T> lista(List<T> lista) {
    return lista == null ? List.of() : lista;
  }

  private static boolean vacio(String texto) {
    return texto == null || texto.isBlank();
  }
}
