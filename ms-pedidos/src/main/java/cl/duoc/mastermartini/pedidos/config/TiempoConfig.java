package cl.duoc.mastermartini.pedidos.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

// El reloj se inyecta para probar fechas de pedidos y períodos de reportes sin depender del día real.
@Configuration
public class TiempoConfig {

  @Bean
  Clock reloj() {
    return Clock.systemDefaultZone();
  }
}
