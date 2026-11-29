package cl.duoc.mastermartini.pedidos.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withResourceNotFound;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withServerError;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

// Simula a ms-catalogo y ms-usuarios sin levantarlos.
class ClientesTest {

  private final RestClient.Builder builder = RestClient.builder();
  private final MockRestServiceServer servidor = MockRestServiceServer.bindTo(builder).build();

  private static void esperarError(Runnable accion, HttpStatus estado) {
    assertThatThrownBy(accion::run).isInstanceOfSatisfying(ErrorApi.class, e -> assertThat(e.getEstado()).isEqualTo(estado));
  }

  @Test
  void leeElProductoIgnorandoLosCamposQueNoUsa() {
    CatalogoCliente catalogo = new CatalogoCliente(builder, "http://catalogo");
    servidor.expect(requestTo("http://catalogo/api/v1/productos/MAR-01")).andRespond(withSuccess("""
        {"codigo":"MAR-01","nombre":"Gran Master Hoja","categoria":"Margarinas","formato":"20 x 1 kg",
         "sellos":[],"lineas":["PP","FS"],"imagen":null,"precio":95990,"credito":null}""", MediaType.APPLICATION_JSON));

    assertThat(catalogo.producto("MAR-01"))
        .isEqualTo(new CatalogoCliente.Producto("MAR-01", "Gran Master Hoja", "20 x 1 kg", List.of("PP", "FS"), 95990));
  }

  @Test
  void unProductoQueNoExisteEsUnaReglaDeNegocioYUnaFallaEs503() {
    CatalogoCliente catalogo = new CatalogoCliente(builder, "http://catalogo");
    servidor.expect(requestTo("http://catalogo/api/v1/productos/XXX-01")).andRespond(withResourceNotFound());
    servidor.expect(requestTo("http://catalogo/api/v1/productos/MAR-01")).andRespond(withServerError());
    servidor.expect(requestTo("http://catalogo/api/v1/productos/MAR-02")).andRespond(withStatus(HttpStatus.BAD_REQUEST));
    servidor.expect(requestTo("http://catalogo/api/v1/productos/MAR-03")).andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));

    esperarError(() -> catalogo.producto("XXX-01"), HttpStatus.UNPROCESSABLE_CONTENT);
    esperarError(() -> catalogo.producto("MAR-01"), HttpStatus.SERVICE_UNAVAILABLE);
    esperarError(() -> catalogo.producto("MAR-02"), HttpStatus.SERVICE_UNAVAILABLE);
    esperarError(() -> catalogo.producto("MAR-03"), HttpStatus.SERVICE_UNAVAILABLE);
  }

  @Test
  void pideLaCuentaReenviandoElToken() {
    UsuariosCliente usuarios = new UsuariosCliente(builder, "http://usuarios");
    servidor.expect(requestTo("http://usuarios/api/v1/usuarios/me")).andExpect(header("Authorization", "Bearer t"))
        .andRespond(withSuccess("""
            {"id":2,"nombre":"Ana","correo":"ana@correo.cl","telefono":"912345678","rutEmpresa":"76.123.456-0",
             "tipoNegocio":"Pastelería","rol":"CLIENTE","estado":"ACTIVA"}""", MediaType.APPLICATION_JSON));
    servidor.expect(requestTo("http://usuarios/api/v1/usuarios/me")).andRespond(withServerError());

    assertThat(usuarios.cuenta("Bearer t").tipoNegocio()).isEqualTo("Pastelería");
    esperarError(() -> usuarios.cuenta("Bearer t"), HttpStatus.SERVICE_UNAVAILABLE);
  }

  @Test
  void losConstructoresDeSpringUsanLaUrlConfigurada() {
    assertThat(new CatalogoCliente("http://localhost:8083")).isNotNull();
    assertThat(new UsuariosCliente("http://localhost:8081")).isNotNull();
  }
}
