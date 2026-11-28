package cl.duoc.mastermartini.usuarios.dto;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class RutValidoTest {

  private final RutValido.Validador validador = new RutValido.Validador();

  @Test
  void aceptaRutConYSinPuntosIncluidoElDigitoK() {
    assertThat(validador.isValid("76.123.456-0", null)).isTrue();
    assertThat(validador.isValid("761234560", null)).isTrue();
    assertThat(validador.isValid("10.000.013-k", null)).isTrue();
    assertThat(validador.isValid(null, null)).isTrue();
  }

  @Test
  void rechazaDigitoVerificadorIncorrectoLetrasYTextoCorto() {
    assertThat(validador.isValid("76.123.456-1", null)).isFalse();
    assertThat(validador.isValid("76.12A.456-0", null)).isFalse();
    assertThat(validador.isValid("1", null)).isFalse();
  }
}
