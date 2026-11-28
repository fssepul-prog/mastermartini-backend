package cl.duoc.mastermartini.usuarios.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

// El reloj se inyecta para poder probar el plazo de 12 días sin esperar; las tareas programadas se activan aquí.
@Configuration
@EnableScheduling
public class TiempoConfig {

  @Bean
  Clock reloj() {
    return Clock.systemDefaultZone();
  }
}
