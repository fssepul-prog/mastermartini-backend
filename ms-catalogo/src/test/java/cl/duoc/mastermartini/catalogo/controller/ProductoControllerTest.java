package cl.duoc.mastermartini.catalogo.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.catalogo.config.SecurityConfig;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.Categoria;
import cl.duoc.mastermartini.catalogo.dto.Respuestas.ProductoDto;
import cl.duoc.mastermartini.catalogo.exception.ErrorApi;
import cl.duoc.mastermartini.catalogo.security.JwtVerificador;
import cl.duoc.mastermartini.catalogo.security.UsuarioToken;
import cl.duoc.mastermartini.catalogo.service.CatalogoService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(ProductoController.class)
@Import(SecurityConfig.class)
class ProductoControllerTest {

  private static final String NUEVO = """
      {"codigo":"CRE-17","nombre":"Crema nueva","categoria":"Cremas","formato":"12 x 1 L",
       "sellos":["Plant Based"],"lineas":["PP"],"precio":49990}""";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private CatalogoService service;

  @MockitoBean
  private JwtVerificador verificador;

  private final ProductoDto crema = new ProductoDto("CRE-01", "Monna Lisa Pro", "Cremas", "12 x 1 L",
      List.of("Plant Based"), List.of("PP"), "/imagenes/CRE-01.jpg", 77990, null);

  private static RequestPostProcessor como(String rol) {
    return authentication(new UsernamePasswordAuthenticationToken(
        new UsuarioToken(1L, "a@b.cl", rol), null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
  }

  @Test
  void cualquieraPuedeVerElCatalogoConFiltros() throws Exception {
    when(service.listar("Cremas", null, "PP", null)).thenReturn(List.of(crema));

    mvc.perform(get("/api/v1/productos").param("categoria", "Cremas").param("linea", "PP"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].codigo").value("CRE-01"))
        .andExpect(jsonPath("$[0].precio").value(77990));
  }

  @Test
  void cualquieraPuedeVerUnaFichaYLasCategorias() throws Exception {
    when(service.obtener("CRE-01")).thenReturn(crema);
    when(service.categorias()).thenReturn(List.of(new Categoria("Cremas", 16)));

    mvc.perform(get("/api/v1/productos/CRE-01")).andExpect(jsonPath("$.nombre").value("Monna Lisa Pro"));
    mvc.perform(get("/api/v1/categorias")).andExpect(jsonPath("$[0].cantidad").value(16));
  }

  @Test
  void unProductoQueNoExisteResponde404ConMensaje() throws Exception {
    when(service.obtener("XXX-01")).thenThrow(ErrorApi.noEncontrado("No encontramos el producto XXX-01"));

    mvc.perform(get("/api/v1/productos/XXX-01"))
        .andExpect(status().isNotFound())
        .andExpect(jsonPath("$.error").value("No encontramos el producto XXX-01"));
  }

  @Test
  void elAdministradorCreaEditaYEliminaProductos() throws Exception {
    when(service.crear(any())).thenReturn(crema);
    when(service.actualizar(eq("CRE-17"), any())).thenReturn(crema);

    mvc.perform(post("/api/v1/productos").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(NUEVO))
        .andExpect(status().isCreated());
    mvc.perform(put("/api/v1/productos/CRE-17").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON).content(NUEVO))
        .andExpect(status().isOk());
    mvc.perform(delete("/api/v1/productos/CRE-17").with(como("ADMIN"))).andExpect(status().isNoContent());
    verify(service).eliminar("CRE-17");
  }

  @Test
  void losDatosInvalidosRespondenElErrorDeCadaCampo() throws Exception {
    mvc.perform(post("/api/v1/productos").with(como("ADMIN")).contentType(MediaType.APPLICATION_JSON)
            .content("{\"codigo\":\"cre1\",\"formato\":\"una caja\",\"lineas\":[],\"precio\":10}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.codigo").value("Usa 3 letras, guion y número, ej: CRE-17"))
        .andExpect(jsonPath("$.campos.formato").value("Usa cantidad x medida, ej: 12 x 1 L"))
        .andExpect(jsonPath("$.campos.lineas").value("Elige al menos una línea de negocio"))
        .andExpect(jsonPath("$.campos.precio").value("El precio mínimo es $100"));
  }

  @Test
  void soloElAdministradorPuedeCambiarElCatalogo() throws Exception {
    mvc.perform(post("/api/v1/productos").contentType(MediaType.APPLICATION_JSON).content(NUEVO))
        .andExpect(status().isUnauthorized());
    mvc.perform(delete("/api/v1/productos/CRE-01").with(como("CLIENTE"))).andExpect(status().isForbidden());
    mvc.perform(delete("/api/v1/productos/CRE-01").with(como("VENDEDOR"))).andExpect(status().isForbidden());
  }

  @Test
  void elAdministradorSubeLaImagenDeUnProducto() throws Exception {
    MockMultipartFile foto = new MockMultipartFile("archivo", "f.jpg", "image/jpeg", new byte[] {1});
    when(service.guardarImagen(eq("CRE-01"), any())).thenReturn(crema);

    mvc.perform(multipart("/api/v1/productos/CRE-01/imagen").file(foto).with(como("ADMIN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.imagen").value("/imagenes/CRE-01.jpg"));
  }

  @Test
  void lasImagenesDelCatalogoSonPublicas() throws Exception {
    mvc.perform(get("/imagenes/CRE-13.jpg"))
        .andExpect(status().isOk())
        .andExpect(content().contentType(MediaType.IMAGE_JPEG));
  }
}
