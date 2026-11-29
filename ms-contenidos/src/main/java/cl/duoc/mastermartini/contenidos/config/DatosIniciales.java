package cl.duoc.mastermartini.contenidos.config;

import cl.duoc.mastermartini.contenidos.dto.Datos.ContenidoDatos;
import cl.duoc.mastermartini.contenidos.repository.ContenidoRepository;
import cl.duoc.mastermartini.contenidos.service.ContenidoService;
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

// Carga las recetas, videos y el curso de datos/contenidos.json la primera vez, cuando la tabla está vacía.
@Component
public class DatosIniciales implements ApplicationRunner {

  private static final Logger log = LoggerFactory.getLogger(DatosIniciales.class);

  private final ContenidoRepository repo;
  private final ContenidoService service;
  private final JsonMapper json;

  public DatosIniciales(ContenidoRepository repo, ContenidoService service, JsonMapper json) {
    this.repo = repo;
    this.service = service;
    this.json = json;
  }

  @Override
  public void run(ApplicationArguments args) throws IOException {
    if (repo.count() > 0) {
      return;
    }
    try (InputStream entrada = new ClassPathResource("datos/contenidos.json").getInputStream()) {
      List<ContenidoDatos> contenidos = json.readValue(entrada, new TypeReference<>() { });
      contenidos.forEach(service::crear);
      log.info("Contenidos iniciales cargados: {}", contenidos.size());
    }
  }
}
