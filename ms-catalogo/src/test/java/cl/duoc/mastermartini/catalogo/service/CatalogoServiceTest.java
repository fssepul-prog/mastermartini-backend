package cl.duoc.mastermartini.catalogo.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.catalogo.dto.ProductoSolicitud;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.Categoria;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.ProductoDto;
import cl.duoc.mastermartini.catalogo.exception.ErrorApi;
import cl.duoc.mastermartini.catalogo.model.Producto;
import cl.duoc.mastermartini.catalogo.repository.ProductoRepository;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

class CatalogoServiceTest {

  @TempDir
  Path carpeta;

  private ProductoRepository repo;
  private CatalogoService service;

  static Producto producto(String codigo, String nombre, String categoria, List<String> sellos, List<String> lineas) {
    Producto p = new Producto();
    p.setCodigo(codigo);
    p.setNombre(nombre);
    p.setCategoria(categoria);
    p.setFormato("12 x 1 L");
    p.setSellos(sellos);
    p.setLineas(lineas);
    p.setPrecio(54990);
    return p;
  }

  static ProductoSolicitud solicitud(String codigo, List<String> lineas) {
    return new ProductoSolicitud(codigo, " Crema nueva ", "Cremas", "12 x 1 L", List.of(" Plant Based "), lineas, " ",
        49990, null);
  }

  private final Producto crema = producto("CRE-01", "Monna Lisa Pró", "Cremas", List.of("Plant Based"), List.of("PP", "RT"));
  private final Producto cafe = producto("CAF-01", "Must Arabica", "Café", List.of(), List.of("FS"));

  @BeforeEach
  void preparar() {
    repo = mock(ProductoRepository.class);
    service = new CatalogoService(repo, carpeta.toString());
    when(repo.findAllByOrderByCodigoAsc()).thenReturn(List.of(cafe, crema));
    when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
    when(repo.findByCodigoIgnoreCase("CRE-01")).thenReturn(Optional.of(crema));
  }

  @Test
  void listaConCadaFiltro() {
    assertThat(service.listar(null, null, null, null)).extracting(ProductoDto::codigo).containsExactly("CAF-01", "CRE-01");
    assertThat(service.listar("cremas", null, null, null)).extracting(ProductoDto::codigo).containsExactly("CRE-01");
    assertThat(service.listar(null, "plant based", null, null)).extracting(ProductoDto::codigo).containsExactly("CRE-01");
    assertThat(service.listar(null, null, "fs", null)).extracting(ProductoDto::codigo).containsExactly("CAF-01");
    assertThat(service.listar(" ", "", null, " monna ")).extracting(ProductoDto::codigo).containsExactly("CRE-01");
    assertThat(service.listar(null, null, null, "PRO")).extracting(ProductoDto::codigo).containsExactly("CRE-01");
    assertThat(service.listar(null, null, null, "caf-01")).extracting(ProductoDto::codigo).containsExactly("CAF-01");
  }

  @Test
  void cuentaLosProductosPorCategoria() {
    assertThat(service.categorias()).containsExactly(new Categoria("Café", 1), new Categoria("Cremas", 1));
  }

  @Test
  void obtieneUnProductoOAvisaQueNoExiste() {
    assertThat(service.obtener("CRE-01").precio()).isEqualTo(54990);
    assertThatThrownBy(() -> service.obtener("XXX-99")).isInstanceOf(ErrorApi.class)
        .hasMessage("No encontramos el producto XXX-99")
        .extracting("estado").isEqualTo(HttpStatus.NOT_FOUND);
  }

  @Test
  void creaUnProductoLimpiandoLosDatos() {
    ProductoDto creado = service.crear(solicitud("CRE-17", List.of("pp", "PP", "rt")));

    assertThat(creado.nombre()).isEqualTo("Crema nueva");
    assertThat(creado.lineas()).containsExactly("PP", "RT");
    assertThat(creado.sellos()).containsExactly("Plant Based");
    assertThat(creado.imagen()).isNull();
  }

  @Test
  void noCreaCodigosRepetidosNiLineasInventadas() {
    when(repo.existsByCodigoIgnoreCase("CRE-01")).thenReturn(true);
    assertThatThrownBy(() -> service.crear(solicitud("CRE-01", List.of("PP"))))
        .extracting("estado").isEqualTo(HttpStatus.CONFLICT);
    assertThatThrownBy(() -> service.crear(solicitud("CRE-18", List.of("XX"))))
        .hasMessage("Las líneas de negocio válidas son PP, FS, GE y RT");
  }

  @Test
  void actualizaElProductoPeroNoSuCodigo() {
    ProductoSolicitud cambio = new ProductoSolicitud("CRE-01", "Monna Lisa Pro", "Cremas", "6 x 1 L", null, List.of("FS"),
        "https://img/crema.jpg", 30990, "Foto de prueba");

    ProductoDto actualizado = service.actualizar("CRE-01", cambio);

    assertThat(actualizado.precio()).isEqualTo(30990);
    assertThat(actualizado.sellos()).isEmpty();
    assertThat(actualizado.credito()).isEqualTo("Foto de prueba");
    assertThatThrownBy(() -> service.actualizar("CRE-01", solicitud("CRE-02", List.of("PP"))))
        .extracting("estado").isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
  }

  @Test
  void eliminaElProducto() {
    service.eliminar("CRE-01");
    verify(repo).delete(crema);
  }

  @Test
  void guardaLaImagenSubidaComoCodigoPuntoExtension() throws IOException {
    crema.setCredito("crédito anterior");
    ProductoDto conFoto = service.guardarImagen("CRE-01",
        new MockMultipartFile("archivo", "foto.png", "image/png", new byte[] {1, 2, 3}));

    assertThat(conFoto.imagen()).isEqualTo("/imagenes/CRE-01.png");
    assertThat(conFoto.credito()).isNull();
    assertThat(Files.readAllBytes(carpeta.resolve("CRE-01.png"))).containsExactly(1, 2, 3);
  }

  @Test
  void rechazaArchivosQueNoSonImagenesOVacios() {
    assertThatThrownBy(() -> service.guardarImagen("CRE-01",
        new MockMultipartFile("archivo", "a.pdf", "application/pdf", new byte[] {1})))
        .hasMessage("Sube una imagen JPG o PNG");
    assertThatThrownBy(() -> service.guardarImagen("CRE-01",
        new MockMultipartFile("archivo", "a.jpg", "image/jpeg", new byte[0])))
        .hasMessage("Sube una imagen JPG o PNG");
  }

  @Test
  void siNoSePuedeGuardarLaImagenAvisa() throws IOException {
    MultipartFile roto = mock(MultipartFile.class);
    when(roto.getContentType()).thenReturn("image/jpeg");
    when(roto.getInputStream()).thenThrow(new IOException("disco lleno"));

    assertThatThrownBy(() -> service.guardarImagen("CRE-01", roto))
        .extracting("estado").isEqualTo(HttpStatus.SERVICE_UNAVAILABLE);
  }

  @Test
  void laCarpetaDeImagenesSeCreaSiNoExiste() throws IOException {
    service = new CatalogoService(repo, carpeta.resolve("nueva").toString());
    service.guardarImagen("CRE-01", new MockMultipartFile("archivo", "f.jpg", "image/jpeg", new byte[] {9}));
    assertThat(carpeta.resolve("nueva/CRE-01.jpg")).exists();
  }
}
