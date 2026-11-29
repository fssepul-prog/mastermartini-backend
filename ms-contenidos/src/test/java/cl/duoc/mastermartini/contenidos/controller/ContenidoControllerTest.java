package cl.duoc.mastermartini.contenidos.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.contenidos.config.SecurityConfig;
import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDto;
import cl.duoc.mastermartini.contenidos.dto.Datos.Video;
import cl.duoc.mastermartini.contenidos.model.TipoContenido;
import cl.duoc.mastermartini.contenidos.security.JwtVerificador;
import cl.duoc.mastermartini.contenidos.security.UsuarioToken;
import cl.duoc.mastermartini.contenidos.service.ContenidoService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(ContenidoController.class)
@Import(SecurityConfig.class)
class ContenidoControllerTest {

  private static final String NUEVO = """
      {"tipo":"VIDEO","categoria":"Chocolatería","linea":"PP","titulo":"Templado","detalle":"4 min",
       "descripcion":"Temperaturas del chocolate","video":{"titulo":"Templado","videoId":"GSh0k8sJ4ro"},
       "insumos":["CHO-04"]}""";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private ContenidoService service;

  @MockitoBean
  private JwtVerificador verificador;

  private final ContenidoDto templado = new ContenidoDto(2L, TipoContenido.VIDEO, "Chocolatería", "PP", "Templado",
      "4 min", "Temperaturas", "video_templado", new Video("Templado", "GSh0k8sJ4ro"), null, List.of("CHO-04"), false, 3,
      List.of());

  private static RequestPostProcessor como(String rol) {
    return authentication(new UsernamePasswordAuthenticationToken(
        new UsuarioToken(1L, "a@b.cl", rol), null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
  }

  @Test
  void cualquieraPuedeVerLosContenidosYLosPopulares() throws Exception {
    when(service.listar(TipoContenido.VIDEO, null, null)).thenReturn(List.of(templado));
    when(service.populares(4)).thenReturn(List.of(templado));
    when(service.obtener(2L)).thenReturn(templado);

    mvc.perform(get("/api/v1/contenidos").param("tipo", "VIDEO")).andExpect(jsonPath("$[0].insumos[0]").value("CHO-04"));
    mvc.perform(get("/api/v1/contenidos/populares")).andExpect(jsonPath("$[0].visitas").value(3));
    mvc.perform(get("/api/v1/contenidos/2")).andExpect(jsonPath("$.video.videoId").value("GSh0k8sJ4ro"));
  }

  @Test
  void abrirUnContenidoSumaUnaVisitaSinIniciarSesion() throws Exception {
    when(service.registrarVisita(2L)).thenReturn(4L);

    mvc.perform(post("/api/v1/contenidos/2/visitas")).andExpect(status().isOk()).andExpect(jsonPath("$.visitas").value(4));
  }

  @Test
  void elAdministradorCreaEditaDestacaYElimina() throws Exception {
    when(service.crear(any())).thenReturn(templado);
    when(service.actualizar(eq(2L), any())).thenReturn(templado);
    when(service.destacar(2L, true)).thenReturn(templado);

    mvc.perform(post("/api/v1/contenidos").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(NUEVO))
        .andExpect(status().isCreated());
    mvc.perform(put("/api/v1/contenidos/2").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(NUEVO))
        .andExpect(status().isOk());
    mvc.perform(put("/api/v1/contenidos/2/destacado").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON)
        .content("{\"destacado\":true}")).andExpect(status().isOk());
    mvc.perform(delete("/api/v1/contenidos/2").with(como("ADMIN"))).andExpect(status().isNoContent());
    verify(service).eliminar(2L);
  }

  @Test
  void losDatosInvalidosRespondenElErrorDeCadaCampo() throws Exception {
    mvc.perform(post("/api/v1/contenidos").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"tipo\":\"RECETA\",\"linea\":\"XX\",\"insumos\":[\"cho4\"]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.linea").value("La línea debe ser PP, FS, GE o RT"))
        .andExpect(jsonPath("$.campos.titulo").value("Ingresa el título"))
        .andExpect(jsonPath("$.campos['insumos[0]']").value("Código de producto no válido"));
  }

  @Test
  void soloElAdministradorPuedeCambiarContenidos() throws Exception {
    mvc.perform(delete("/api/v1/contenidos/2")).andExpect(status().isUnauthorized());
    mvc.perform(delete("/api/v1/contenidos/2").with(como("CLIENTE"))).andExpect(status().isForbidden());
    mvc.perform(put("/api/v1/contenidos/2/destacado").with(como("VENDEDOR")).contentType(MediaType.APPLICATION_JSON)
        .content("{\"destacado\":true}")).andExpect(status().isForbidden());
  }
}
