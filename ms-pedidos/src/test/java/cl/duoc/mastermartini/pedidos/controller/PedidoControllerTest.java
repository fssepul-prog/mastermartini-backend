package cl.duoc.mastermartini.pedidos.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.pedidos.config.SecurityConfig;
import cl.duoc.mastermartini.pedidos.dto.Respuestas.PedidoDto;
import cl.duoc.mastermartini.pedidos.dto.Respuestas.ReporteVentas;
import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import cl.duoc.mastermartini.pedidos.model.Documento;
import cl.duoc.mastermartini.pedidos.model.Entrega;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.security.JwtVerificador;
import cl.duoc.mastermartini.pedidos.security.UsuarioToken;
import cl.duoc.mastermartini.pedidos.service.PedidoService;
import cl.duoc.mastermartini.pedidos.service.ReporteService;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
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

// Rutas, validaciones y permisos por rol, con los servicios simulados.
@WebMvcTest({PedidoController.class, ReporteController.class})
@Import(SecurityConfig.class)
class PedidoControllerTest {

  private static final PedidoDto PEDIDO = new PedidoDto(
      7L, 2L, "Ana", "ana@correo.cl", "912345678", "76.123.456-0", "Pastelería", Entrega.RETIRO, null, null, null,
      Documento.BOLETA, null, EstadoPedido.PENDIENTE, List.of(), 95990, LocalDateTime.of(2026, 11, 30, 10, 0));
  private static final String PEDIDO_VALIDO = """
      {"items":[{"codigo":"MAR-01","cantidad":2}],"entrega":"RETIRO","documento":"BOLETA"}""";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private JwtVerificador verificador;

  @MockitoBean
  private PedidoService pedidos;

  @MockitoBean
  private ReporteService reportes;

  // El filtro JWT lee la cabecera Authorization: se simula qué usuario trae cada token de prueba.
  @BeforeEach
  void tokens() {
    when(verificador.verificar("t")).thenReturn(new UsuarioToken(2L, "u2@correo.cl", "CLIENTE"));
    when(verificador.verificar("v")).thenReturn(new UsuarioToken(3L, "u3@correo.cl", "VENDEDOR"));
  }

  private static RequestPostProcessor como(long id, String rol) {
    UsuarioToken usuario = new UsuarioToken(id, "u" + id + "@correo.cl", rol);
    return authentication(new UsernamePasswordAuthenticationToken(
        usuario, null, List.of(new SimpleGrantedAuthority("ROLE_" + rol))));
  }

  @Test
  void elClienteConsultaSusPropiosPedidosPendientes() throws Exception {
    when(pedidos.pendientes(2L)).thenReturn(1L);
    mvc.perform(get("/api/v1/pedidos/pendientes/cantidad").param("usuarioId", "2").with(como(2, "CLIENTE")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.cantidad").value(1));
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

  @Test
  void elClienteCreaUnPedidoReenviandoSuToken() throws Exception {
    when(pedidos.crear(any(), any(), eq("Bearer t"))).thenReturn(PEDIDO);

    mvc.perform(post("/api/v1/pedidos").with(como(2, "CLIENTE")).header("Authorization", "Bearer t")
            .contentType(MediaType.APPLICATION_JSON).content(PEDIDO_VALIDO))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").value(7))
        .andExpect(jsonPath("$.estado").value("PENDIENTE"));
  }

  @Test
  void unPedidoInvalidoResponde400ConElMensajeDeCadaCampo() throws Exception {
    mvc.perform(post("/api/v1/pedidos").with(como(2, "CLIENTE")).header("Authorization", "Bearer t")
            .contentType(MediaType.APPLICATION_JSON).content("{\"items\":[{\"codigo\":\"MAR-01\",\"cantidad\":0}]}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos['items[0].cantidad']").value("La cantidad mínima es 1"))
        .andExpect(jsonPath("$.campos.entrega").value("Elige despacho o retiro"))
        .andExpect(jsonPath("$.campos.documento").value("Elige boleta o factura"));
    mvc.perform(post("/api/v1/pedidos").with(como(2, "CLIENTE")).header("Authorization", "Bearer t")
            .contentType(MediaType.APPLICATION_JSON).content("{\"items\":[],\"entrega\":\"RETIRO\",\"documento\":\"BOLETA\"}"))
        .andExpect(jsonPath("$.campos.items").value("El carro está vacío"));
  }

  @Test
  void soloLosClientesCompranYVenSusPedidos() throws Exception {
    mvc.perform(post("/api/v1/pedidos").with(como(3, "VENDEDOR")).header("Authorization", "Bearer v")
            .contentType(MediaType.APPLICATION_JSON).content(PEDIDO_VALIDO))
        .andExpect(status().isForbidden());

    when(pedidos.mios(2L)).thenReturn(List.of(PEDIDO));
    mvc.perform(get("/api/v1/pedidos/mios").with(como(2, "CLIENTE")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").value(7));

    when(pedidos.cancelarPropio(eq(7L), any())).thenReturn(PEDIDO);
    mvc.perform(put("/api/v1/pedidos/7/cancelacion").with(como(2, "CLIENTE"))).andExpect(status().isOk());
  }

  @Test
  void elVendedorYElAdministradorGestionanLosPedidos() throws Exception {
    when(pedidos.listar(EstadoPedido.PENDIENTE)).thenReturn(List.of(PEDIDO));
    when(pedidos.cambiarEstado(7L, EstadoPedido.CONFIRMADO)).thenReturn(PEDIDO);
    when(pedidos.obtener(eq(7L), any())).thenReturn(PEDIDO);

    mvc.perform(get("/api/v1/pedidos").param("estado", "PENDIENTE").with(como(3, "VENDEDOR")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].clienteNombre").value("Ana"));
    mvc.perform(put("/api/v1/pedidos/7/estado").with(como(1, "ADMIN"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CONFIRMADO\"}"))
        .andExpect(status().isOk());
    mvc.perform(get("/api/v1/pedidos/7").with(como(3, "VENDEDOR"))).andExpect(status().isOk());
  }

  @Test
  void unClienteNoGestionaPedidosNiVeReportes() throws Exception {
    mvc.perform(get("/api/v1/pedidos").with(como(2, "CLIENTE"))).andExpect(status().isForbidden());
    mvc.perform(put("/api/v1/pedidos/7/estado").with(como(2, "CLIENTE"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"CONFIRMADO\"}"))
        .andExpect(status().isForbidden());
    mvc.perform(get("/api/v1/reportes/ventas").with(como(3, "VENDEDOR"))).andExpect(status().isForbidden());
  }

  @Test
  void unaReglaDeNegocioLlegaConSuCodigoYMensaje() throws Exception {
    when(pedidos.cambiarEstado(7L, EstadoPedido.ENTREGADO))
        .thenThrow(ErrorApi.reglaDeNegocio("Un pedido pendiente no puede pasar a entregado"));

    mvc.perform(put("/api/v1/pedidos/7/estado").with(como(3, "VENDEDOR"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"estado\":\"ENTREGADO\"}"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.error").value("Un pedido pendiente no puede pasar a entregado"));
  }

  @Test
  void elAdministradorVeElReporteDelPeriodo() throws Exception {
    ReporteVentas reporte = new ReporteVentas("2026-11-01", "2026-11-30", 95990, 1, 95990,
        Map.of(EstadoPedido.PENDIENTE, 1L), List.of(), Map.of("PP", 95990L), Map.of("Pastelería", 95990L));
    when(reportes.ventas(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 30))).thenReturn(reporte);

    mvc.perform(get("/api/v1/reportes/ventas").param("desde", "2026-11-01").param("hasta", "2026-11-30")
            .with(como(1, "ADMIN")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalVendido").value(95990))
        .andExpect(jsonPath("$.porEstado.PENDIENTE").value(1))
        .andExpect(jsonPath("$.porLinea.PP").value(95990));
  }
}
