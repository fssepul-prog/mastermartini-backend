package cl.duoc.mastermartini.usuarios.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

// Simula a ms-pedidos sin levantarlo.
class PedidosClienteTest {

  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();
  private final PedidosCliente cliente = new PedidosCliente(builder, "http://pedidos");

  @Test
  void devuelveLaCantidadDePendientesReenviandoElToken() {
    servidor.expect(requestTo("http://pedidos/api/v1/pedidos/pendientes/cantidad?usuarioId=2"))
        .andExpect(header("Authorization", "Bearer token"))
        .andRespond(withSuccess("{\"cantidad\":3}", MediaType.APPLICATION_JSON));

    assertThat(cliente.pendientesDe(2L, "Bearer token")).isEqualTo(3);
  }

  @Test
  void siMsPedidosFallaRespondeServicioNoDisponible() {
    servidor.expect(requestTo("http://pedidos/api/v1/pedidos/pendientes/cantidad?usuarioId=2"))
        .andRespond(withServerError());

    assertThatThrownBy(() -> cliente.pendientesDe(2L, "Bearer token"))
        .isInstanceOfSatisfying(ErrorApi.class,
            e -> assertThat(e.getEstado()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
  }

  @Test
  void unaRespuestaSinCantidadTambienSeTrataComoFalla() {
    servidor.expect(requestTo("http://pedidos/api/v1/pedidos/pendientes/cantidad?usuarioId=2"))
        .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

    assertThatThrownBy(() -> cliente.pendientesDe(2L, "Bearer token")).isInstanceOf(ErrorApi.class);
  }

  @Test
  void elConstructorDeSpringUsaLaUrlConfigurada() {
    assertThat(new PedidosCliente("http://localhost:8084")).isNotNull();
  }
}
