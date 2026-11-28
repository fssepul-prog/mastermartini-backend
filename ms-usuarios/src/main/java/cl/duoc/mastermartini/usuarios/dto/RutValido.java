package cl.duoc.mastermartini.usuarios.dto;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

// RUT chileno con dígito verificador (módulo 11), la misma regla que valida la app.
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = RutValido.Validador.class)
public @interface RutValido {

  String message() default "RUT inválido, ej: 76.123.456-0";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};

  class Validador implements ConstraintValidator<RutValido, String> {
    @Override
    public boolean isValid(String rut, ConstraintValidatorContext context) {
      return rut == null || esValido(rut);
    }

    static boolean esValido(String rut) {
      String limpio = rut.trim().replace(".", "").replace("-", "").toUpperCase();
      if (limpio.length() < 2) return false;
      String cuerpo = limpio.substring(0, limpio.length() - 1);
      if (!cuerpo.chars().allMatch(Character::isDigit)) return false;
      int suma = 0;
      int factor = 2;
      for (int i = cuerpo.length() - 1; i >= 0; i--) {
        suma += (cuerpo.charAt(i) - '0') * factor;
        factor = factor == 7 ? 2 : factor + 1;
      }
      int resto = 11 - suma % 11;
      char esperado = resto == 11 ? '0' : resto == 10 ? 'K' : (char) ('0' + resto);
      return limpio.charAt(limpio.length() - 1) == esperado;
    }
  }
}
