package cl.duoc.mastermartini.contenidos.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.contenidos.config.SecurityConfig;
import cl.duoc.mastermartini.contenidos.security.JwtVerificador;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Solo carga la capa web: no necesita MySQL.
@WebMvcTest(EstadoController.class)
@Import(SecurityConfig.class)
class EstadoControllerTest {

  @Autowired
  private MockMvc mockMvc;

  @MockitoBean
  private JwtVerificador verificador;

  @Test
  void estadoEsPublicoYRespondeConElNombreDelServicio() throws Exception {
    mockMvc.perform(get("/api/v1/estado"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.servicio").value("ms-contenidos"))
        .andExpect(jsonPath("$.estado").value("activo"));
  }

  @Test
  void rutaProtegidaSinTokenResponde401() throws Exception {
    mockMvc.perform(get("/api/v1/privado")).andExpect(status().isUnauthorized());
  }
}
