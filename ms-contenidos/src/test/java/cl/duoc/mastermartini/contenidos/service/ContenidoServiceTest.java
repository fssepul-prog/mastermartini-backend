package cl.duoc.mastermartini.contenidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDatos;
import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDto;
import cl.duoc.mastermartini.contenidos.dto.Datos.IngredienteDato;
import cl.duoc.mastermartini.contenidos.dto.Datos.ModuloDato;
import cl.duoc.mastermartini.contenidos.dto.Datos.Receta;
import cl.duoc.mastermartini.contenidos.dto.Datos.Video;
import cl.duoc.mastermartini.contenidos.exception.ErrorApi;
import cl.duoc.mastermartini.contenidos.model.Contenido;
import cl.duoc.mastermartini.contenidos.model.TipoContenido;
import cl.duoc.mastermartini.contenidos.repository.ContenidoRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ContenidoServiceTest {

  private ContenidoRepository repo;
  private ContenidoService service;

  static ContenidoDatos receta(String titulo, boolean destacado) {
    return new ContenidoDatos(TipoContenido.RECETA, " Bollería ", "PP", " " + titulo + " ", "Video de 19 min", "Descripción",
        "receta_croissant", new Video("Croissant", "2n9IwTcRQSk"),
        new Receta(List.of(new IngredienteDato("Harina", "285 g")), List.of("Rodillo"), List.of("Amasa")),
        List.of("MAR-01"), destacado, null);
  }

  static ContenidoDatos curso(List<ModuloDato> modulos) {
    return new ContenidoDatos(TipoContenido.CURSO, "Pastelería", "PP", "Vitrina", "6 módulos", "Curso", null, null, null,
        null, false, modulos);
  }

  // Crea el contenido con el servicio y devuelve la entidad que guardó, con id y visitas de prueba.
  private Contenido guardado(ContenidoDatos datos, long id, long visitas) {
    service.crear(datos);
    var captor = org.mockito.ArgumentCaptor.forClass(Contenido.class);
    verify(repo, org.mockito.Mockito.atLeastOnce()).save(captor.capture());
    Contenido c = captor.getValue();
    c.setId(id);
    c.setVisitas(visitas);
    return c;
  }

  @BeforeEach
  void preparar() {
    repo = mock(ContenidoRepository.class);
    service = new ContenidoService(repo);
    when(repo.save(any())).thenAnswer(i -> i.getArgument(0));
  }

  @Test
  void creaUnaRecetaConSuVideoInsumosYReceta() {
    ContenidoDto creado = service.crear(receta("Croissant casero", true));

    assertThat(creado.titulo()).isEqualTo("Croissant casero");
    assertThat(creado.categoria()).isEqualTo("Bollería");
    assertThat(creado.video().videoId()).isEqualTo("2n9IwTcRQSk");
    assertThat(creado.receta().ingredientes()).containsExactly(new IngredienteDato("Harina", "285 g"));
    assertThat(creado.insumos()).containsExactly("MAR-01");
    assertThat(creado.destacado()).isTrue();
    assertThat(creado.modulos()).isEmpty();
  }

  @Test
  void unCursoGuardaSusModulosYSinRecetaQuedaNula() {
    ModuloDato modulo = new ModuloDato("Bizcochuelo", "13 min", new Video("Bizcochuelo", "SIN622PrRQg"), null,
        List.of("PRE-01"));

    ContenidoDto creado = service.crear(curso(List.of(modulo)));

    assertThat(creado.receta()).isNull();
    assertThat(creado.video()).isNull();
    assertThat(creado.modulos()).hasSize(1);
    assertThat(creado.modulos().get(0).insumos()).containsExactly("PRE-01");
    assertThat(creado.modulos().get(0).receta()).isNull();
  }

  @Test
  void validaLasReglasDeCadaTipo() {
    assertThatThrownBy(() -> service.crear(curso(List.of()))).hasMessage("Un curso necesita al menos un módulo");
    ContenidoDatos sinVideo = new ContenidoDatos(TipoContenido.VIDEO, "Chocolatería", "PP", "Templado", "4 min", "x",
        null, null, null, null, false, null);
    assertThatThrownBy(() -> service.crear(sinVideo))
        .isInstanceOf(ErrorApi.class)
        .extracting("estado").isEqualTo(HttpStatus.UNPROCESSABLE_CONTENT);
  }

  @Test
  void listaConFiltrosYPopularesPrimeroLosDestacados() {
    Contenido croissant = guardado(receta("Croissant", false), 1, 2);
    Contenido galletas = guardado(receta("Galletas", false), 2, 9);
    Contenido destacado = guardado(receta("Destacado", true), 3, 0);
    galletas.setCategoria("Galletería");
    when(repo.findAllByOrderByIdAsc()).thenReturn(List.of(croissant, galletas, destacado));
    when(repo.findAll()).thenReturn(List.of(croissant, galletas, destacado));

    assertThat(service.listar(null, null, null)).hasSize(3);
    assertThat(service.listar(TipoContenido.RECETA, "galletería", "pp")).extracting(ContenidoDto::id).containsExactly(2L);
    assertThat(service.listar(TipoContenido.CURSO, " ", "")).isEmpty();
    assertThat(service.populares(2)).extracting(ContenidoDto::id).containsExactly(3L, 2L);
    assertThat(service.populares(0)).hasSize(1);
  }

  @Test
  void obtenerSumarVisitasDestacarYEliminar() {
    Contenido c = guardado(receta("Croissant", false), 1, 5);
    when(repo.findById(1L)).thenReturn(Optional.of(c));

    assertThat(service.obtener(1L).visitas()).isEqualTo(5);
    assertThat(service.registrarVisita(1L)).isEqualTo(6);
    assertThat(service.destacar(1L, true).destacado()).isTrue();
    service.eliminar(1L);
    verify(repo).delete(c);
  }

  @Test
  void actualizaReemplazandoLasListas() {
    Contenido c = guardado(receta("Croissant", false), 1, 0);
    when(repo.findById(1L)).thenReturn(Optional.of(c));
    ContenidoDatos cambio = new ContenidoDatos(TipoContenido.VIDEO, "Bollería", "FS", "Croissant 2", "5 min", "Nueva",
        " ", new Video("Otro", "abcdef123"), null, List.of("MAR-03"), false, null);

    ContenidoDto actualizado = service.actualizar(1L, cambio);

    assertThat(actualizado.receta()).isNull();
    assertThat(actualizado.insumos()).containsExactly("MAR-03");
    assertThat(actualizado.imagen()).isNull();
    assertThat(actualizado.linea()).isEqualTo("FS");
  }

  @Test
  void unContenidoQueNoExisteResponde404() {
    when(repo.findById(9L)).thenReturn(Optional.empty());
    assertThatThrownBy(() -> service.obtener(9L)).hasMessage("No encontramos el contenido 9")
        .extracting("estado").isEqualTo(HttpStatus.NOT_FOUND);
  }
}
