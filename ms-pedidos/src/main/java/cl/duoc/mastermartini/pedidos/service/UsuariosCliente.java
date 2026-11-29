package cl.duoc.mastermartini.pedidos.service;

import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Pide a ms-usuarios los datos de quien compra reenviando su token, así el vendedor sabe a quién entregar.
@Component
public class UsuariosCliente {

  // ms-catalogo y ms-usuarios devuelven más campos: solo se leen los que se usan.
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Cuenta(Long id, String nombre, String correo, String telefono, String rutEmpresa, String tipoNegocio) {}

  private final RestClient cliente;

  @Autowired
  public UsuariosCliente(@Value("${app.usuarios.url}") String url) {
    this(RestClient.builder(), url);
  }

  UsuariosCliente(RestClient.Builder builder, String url) {
    this.cliente = builder.baseUrl(url).build();
  }

  public Cuenta cuenta(String autorizacion) {
    try {
      Cuenta c = cliente.get().uri("/api/v1/usuarios/me").header("Authorization", autorizacion).retrieve().body(Cuenta.class);
      if (c == null) {
        throw new RestClientException("respuesta vacía");
      }
      return c;
    } catch (RestClientException e) {
      throw ErrorApi.servicioNoDisponible("No pudimos revisar tu cuenta. Intenta más tarde.");
    }
  }
}
