package cl.duoc.mastermartini.catalogo.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.catalogo.dto.ProductoSolicitud;
import cl.duoc.mastermartini.catalogo.model.ListaTexto;
import cl.duoc.mastermartini.catalogo.repository.ProductoRepository;
import cl.duoc.mastermartini.catalogo.service.CatalogoService;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.io.InputStream;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

class DatosInicialesTest {

  private final ProductoRepository repo = mock(ProductoRepository.class);
  private final CatalogoService service = mock(CatalogoService.class);
  private final JsonMapper json = JsonMapper.builder().build();

  @Test
  void conLaTablaVaciaCargaLos150Productos() throws Exception {
    when(repo.count()).thenReturn(0L);

    new DatosIniciales(repo, service, json).run(null);

    ArgumentCaptor<ProductoSolicitud> creados = ArgumentCaptor.forClass(ProductoSolicitud.class);
    verify(service, times(150)).crear(creados.capture());
    assertThat(creados.getAllValues()).extracting(ProductoSolicitud::codigo).doesNotHaveDuplicates();
  }

  @Test
  void siYaHayProductosNoCargaNada() throws Exception {
    when(repo.count()).thenReturn(150L);
    new DatosIniciales(repo, service, json).run(null);
    verify(service, never()).crear(any());
  }

  // Los datos iniciales deben cumplir las mismas reglas que lo que crea el administrador.
  @Test
  void todosLosDatosInicialesSonValidosYTienenPrecio() throws Exception {
    Validator validador = Validation.buildDefaultValidatorFactory().getValidator();
    try (InputStream entrada = new ClassPathResource("datos/productos.json").getInputStream()) {
      List<ProductoSolicitud> productos = json.readValue(entrada, new TypeReference<>() { });
      assertThat(productos).hasSize(150).allSatisfy(p -> {
        assertThat(validador.validate(p)).as(p.codigo()).isEmpty();
        assertThat(CatalogoService.LINEAS).containsAll(p.lineas());
        if (p.imagen() != null) assertThat(p.imagen()).matches("(https://|/imagenes/).+");
      });
    }
  }

  @Test
  void lasListasSeGuardanEnUnaColumna() {
    ListaTexto conversor = new ListaTexto();
    assertThat(conversor.convertToDatabaseColumn(List.of("Plant Based", "Vegano"))).isEqualTo("Plant Based,Vegano");
    assertThat(conversor.convertToDatabaseColumn(null)).isEmpty();
    assertThat(conversor.convertToEntityAttribute("PP, FS")).containsExactly("PP", "FS");
    assertThat(conversor.convertToEntityAttribute(" ")).isEmpty();
    assertThat(conversor.convertToEntityAttribute(null)).isEmpty();
  }
}
