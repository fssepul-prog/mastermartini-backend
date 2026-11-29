package cl.duoc.mastermartini.pedidos.service;

import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

// Consulta a ms-catalogo el nombre, formato, línea y precio vigente de cada producto (ruta pública).
@Component
public class CatalogoCliente {

  // ms-catalogo y ms-usuarios devuelven más campos: solo se leen los que se usan.
  @JsonIgnoreProperties(ignoreUnknown = true)
  public record Producto(String codigo, String nombre, String formato, List<String> lineas, Integer precio) {}

  private final RestClient cliente;

  @Autowired
  public CatalogoCliente(@Value("${app.catalogo.url}") String url) {
    this(RestClient.builder(), url);
  }

  CatalogoCliente(RestClient.Builder builder, String url) {
    this.cliente = builder.baseUrl(url).build();
  }

  public Producto producto(String codigo) {
    try {
      Producto p = cliente.get().uri("/api/v1/productos/{codigo}", codigo).retrieve().body(Producto.class);
      if (p == null || p.precio() == null) {
        throw new RestClientException("respuesta vacía");
      }
      return p;
    } catch (HttpClientErrorException e) {
      if (e.getStatusCode() == HttpStatus.NOT_FOUND) {
        throw ErrorApi.reglaDeNegocio("El producto " + codigo + " ya no está en el catálogo. Quítalo del carro.");
      }
      throw ErrorApi.servicioNoDisponible("No pudimos revisar el catálogo. Intenta más tarde.");
    } catch (RestClientException e) {
      throw ErrorApi.servicioNoDisponible("No pudimos revisar el catálogo. Intenta más tarde.");
    }
  }
}
