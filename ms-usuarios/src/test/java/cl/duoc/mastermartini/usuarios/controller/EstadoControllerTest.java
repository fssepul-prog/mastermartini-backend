package cl.duoc.mastermartini.usuarios.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.usuarios.config.SecurityConfig;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import cl.duoc.mastermartini.usuarios.security.JwtService;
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
  private JwtService jwtService;

  @MockitoBean
  private UsuarioRepository usuarios;

  @Test
  void estadoEsPublicoYRespondeConElNombreDelServicio() throws Exception {
    mockMvc.perform(get("/api/v1/estado"))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.servicio").value("ms-usuarios"))
        .andExpect(jsonPath("$.estado").value("activo"));
  }

  @Test
  void rutaProtegidaSinTokenResponde401() throws Exception {
    mockMvc.perform(get("/api/v1/privado")).andExpect(status().isUnauthorized());
  }
}
