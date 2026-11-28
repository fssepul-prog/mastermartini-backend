package cl.duoc.mastermartini.pedidos.controller;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.pedidos.config.SecurityConfig;
import cl.duoc.mastermartini.pedidos.security.JwtVerificador;
import cl.duoc.mastermartini.pedidos.security.UsuarioToken;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

@WebMvcTest(PedidoController.class)
@Import(SecurityConfig.class)
class PedidoControllerTest {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private JwtVerificador verificador;

  private static RequestPostProcessor como(long id, String rol) {
    UsuarioToken usuario = new UsuarioToken(id, "u" + id + "@correo.cl", rol);
    return authentication(new UsernamePasswordAuthenticationToken(
        usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
  }

  @Test
  void elClienteConsultaSusPropiosPedidosPendientes() throws Exception {
    mvc.perform(get("/api/v1/pedidos/pendientes/cantidad").param("usuarioId", "2").with(como(2, "CLIENTE")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cantidad").value(0));
  }

  @Test
  void elAdministradorPuedeConsultarPorCualquierCliente() throws Exception {
    mvc.perform(get("/api/v1/pedidos/pendientes/cantidad").param("usuarioId", "2").with(como(1, "ADMIN")))
        .andExpect(status().isOk());
  }

  @Test
  void unClienteNoPuedeConsultarLosPedidosDeOtro() throws Exception {
    mvc.perform(get("/api/v1/pedidos/pendientes/cantidad").param("usuarioId", "3").with(como(2, "CLIENTE")))
        .andExpect(status().isForbidden());
  }

  @Test
  void sinTokenResponde401() throws Exception {
    mvc.perform(get("/api/v1/pedidos/pendientes/cantidad").param("usuarioId", "2"))
        .andExpect(status().isUnauthorized());
  }
}
