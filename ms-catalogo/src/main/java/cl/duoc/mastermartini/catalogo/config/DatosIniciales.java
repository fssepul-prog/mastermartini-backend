package cl.duoc.mastermartini.catalogo.config;

import cl.duoc.mastermartini.catalogo.dto.ProductoSolicitud;
import cl.duoc.mastermartini.catalogo.repository.ProductoRepository;
import cl.duoc.mastermartini.catalogo.service.CatalogoService;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

// Carga los 150 productos de datos/productos.json la primera vez, cuando la tabla está vacía.
@Component
public class DatosIniciales implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

  private final ProductoRepository repo;
  private final CatalogoService service;
  private final JsonMapper json;

  public DatosIniciales(ProductoRepository repo, CatalogoService service, JsonMapper json) {
    this.repo = repo;
    this.service = service;
    this.json = json;
  }

  @Override
  public void run(ApplicationArguments args) throws IOException {
    if (repo.count() > 0) {
      return;
    }
    try (InputStream entrada = new ClassPathResource("datos/productos.json").getInputStream()) {
      List<ProductoSolicitud> productos = json.readValue(entrada, new TypeReference<>() { });
      productos.forEach(service::crear);
      log.info("Catálogo inicial cargado: {} productos", productos.size());
    }
  }
}
