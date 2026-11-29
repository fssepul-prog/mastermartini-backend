package cl.duoc.mastermartini.usuarios.dto;

import cl.duoc.mastermartini.usuarios.model.Rol;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Datos que llegan desde la app. Los mensajes son los mismos que muestra el formulario.
public final class Solicitudes {

  private Solicitudes() {}

  private static final String NUEVE_DIGITOS = "^(\\D*\\d){9}\\D*$";

  public record Registro(
      @NotBlank(message = "Ingresa tu nombre completo") @Size(min = 3, message = "Ingresa tu nombre completo")
          String nombre,
      @NotBlank(message = "Ingresa un correo válido, ej: nombre@correo.cl")
          @Email(message = "Ingresa un correo válido, ej: nombre@correo.cl")
          String correo,
      @NotBlank(message = "Ingresa 9 dígitos, ej: 9 1234 5678")
          @Pattern(regexp = NUEVE_DIGITOS, message = "Ingresa 9 dígitos, ej: 9 1234 5678")
          String telefono,
      @NotBlank(message = "RUT inválido, ej: 76.123.456-0") @RutValido String rutEmpresa,
      @NotBlank(message = "Elige el tipo de negocio") String tipoNegocio,
      @NotNull(message = "Mínimo 8 caracteres") @Size(min = 8, message = "Mínimo 8 caracteres") String clave,
      @AssertTrue(message = "Debes aceptar los términos") boolean aceptaTerminos) {}

  public record Login(
      @NotBlank(message = "Ingresa tu correo") String correo,
      @NotBlank(message = "Ingresa tu contraseña") String clave) {}

  // El administrador crea cuentas de cualquier rol; teléfono, RUT y tipo de negocio son opcionales.
  public record CrearCuenta(
      @NotBlank(message = "Ingresa el nombre completo") @Size(min = 3, message = "Ingresa el nombre completo")
          String nombre,
      @NotBlank(message = "Ingresa un correo válido, ej: nombre@correo.cl")
          @Email(message = "Ingresa un correo válido, ej: nombre@correo.cl")
          String correo,
      @Pattern(regexp = NUEVE_DIGITOS, message = "Ingresa 9 dígitos, ej: 9 1234 5678") String telefono,
      @RutValido String rutEmpresa,
      String tipoNegocio,
      @NotNull(message = "Mínimo 8 caracteres") @Size(min = 8, message = "Mínimo 8 caracteres") String clave,
      @NotNull(message = "Elige un rol") Rol rol) {}

  public record CambiarRol(@NotNull(message = "Elige un rol") Rol rol) {}

  // Dirección que el cliente usa para sus pedidos; queda guardada para la próxima compra.
  public record Despacho(
      @NotBlank(message = "Ingresa la calle y el número") @Size(max = 120, message = "Máximo 120 caracteres")
          String direccion,
      @NotBlank(message = "Ingresa la comuna") @Size(max = 60, message = "Máximo 60 caracteres") String comuna,
      @NotBlank(message = "Elige la región") @Size(max = 60, message = "Máximo 60 caracteres") String region) {}

  public record ConfirmarEliminacion(@NotBlank(message = "Escribe el correo con el que te registraste") String correo) {}
}
