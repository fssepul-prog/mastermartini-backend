package cl.duoc.mastermartini.usuarios.service;

import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Consulta a ms-pedidos cuántos pedidos pendientes tiene un cliente. Las bases están separadas,
// así que el dato se pide por la API reenviando el token de quien hace la solicitud.
@Component
public class PedidosCliente {

  private final RestClient cliente;

  @Autowired
  public PedidosCliente(@Value("${app.pedidos.url}") String urlPedidos) {
    this(RestClient.builder(), urlPedidos);
  }

  PedidosCliente(RestClient.Builder builder, String urlPedidos) {
    this.cliente = builder.baseUrl(urlPedidos).build();
  }

  public long pendientesDe(Long usuarioId, String autorizacion) {
    try {
      Map<?, ?> respuesta = cliente.get()
          .uri("/api/v1/pedidos/pendientes/cantidad?usuarioId={id}", usuarioId)
          .header("Authorization", autorizacion)
          .retrieve()
          .body(Map.class);
      return ((Number) respuesta.get("cantidad")).longValue();
    } catch (RestClientException | NullPointerException | ClassCastException e) {
      throw ErrorApi.servicioNoDisponible("No pudimos revisar tus pedidos pendientes. Intenta más tarde.");
    }
  }
}
