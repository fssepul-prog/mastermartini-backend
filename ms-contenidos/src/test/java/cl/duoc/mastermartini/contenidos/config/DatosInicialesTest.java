package cl.duoc.mastermartini.contenidos.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDatos;
import cl.duoc.mastermartini.contenidos.repository.ContenidoRepository;
import cl.duoc.mastermartini.contenidos.service.ContenidoService;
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

  private final ContenidoRepository repo = mock(ContenidoRepository.class);
  private final ContenidoService service = mock(ContenidoService.class);
  private final JsonMapper json = JsonMapper.builder().build();

  @Test
  void conLaTablaVaciaCargaLos6ContenidosConDosDestacados() throws Exception {
    when(repo.count()).thenReturn(0L);

    new DatosIniciales(repo, service, json).run(null);

    ArgumentCaptor<ContenidoDatos> creados = ArgumentCaptor.forClass(ContenidoDatos.class);
    verify(service, times(6)).crear(creados.capture());
    assertThat(creados.getAllValues()).filteredOn(ContenidoDatos::destacado).extracting(ContenidoDatos::titulo)
        .containsExactly("Croissant casero", "Pastelería de vitrina");
  }

  @Test
  void siYaHayContenidosNoCargaNada() throws Exception {
    when(repo.count()).thenReturn(6L);
    new DatosIniciales(repo, service, json).run(null);
    verify(service, never()).crear(any());
  }

  @Test
  void losDatosInicialesCumplenLasValidaciones() throws Exception {
    Validator validador = Validation.buildDefaultValidatorFactory().getValidator();
    try (InputStream entrada = new ClassPathResource("datos/contenidos.json").getInputStream()) {
      List<ContenidoDatos> contenidos = json.readValue(entrada, new TypeReference<>() { });
      assertThat(contenidos).allSatisfy(c -> assertThat(validador.validate(c)).as(c.titulo()).isEmpty());
      assertThat(contenidos.get(2).modulos()).hasSize(6);
    }
  }
}
