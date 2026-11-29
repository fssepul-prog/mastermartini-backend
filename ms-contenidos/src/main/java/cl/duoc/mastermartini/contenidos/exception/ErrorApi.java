package cl.duoc.mastermartini.contenidos.exception;

import org.springframework.http.HttpStatus;

// Error de negocio con su código HTTP: el manejador global lo convierte en {"error": "..."}.
public class ErrorApi extends RuntimeException {

  private final HttpStatus estado;

  public ErrorApi(HttpStatus estado, String mensaje) {
    super(mensaje);
    this.estado = estado;
  }

  public HttpStatus getEstado() {
    return estado;
  }

  public static ErrorApi noEncontrado(String mensaje) {
    return new ErrorApi(HttpStatus.NOT_FOUND, mensaje);
  }

  public static ErrorApi conflicto(String mensaje) {
    return new ErrorApi(HttpStatus.CONFLICT, mensaje);
  }

  public static ErrorApi reglaDeNegocio(String mensaje) {
    return new ErrorApi(HttpStatus.UNPROCESSABLE_CONTENT, mensaje);
  }

  public static ErrorApi noAutorizado(String mensaje) {
    return new ErrorApi(HttpStatus.UNAUTHORIZED, mensaje);
  }

  public static ErrorApi prohibido(String mensaje) {
    return new ErrorApi(HttpStatus.FORBIDDEN, mensaje);
  }

  public static ErrorApi servicioNoDisponible(String mensaje) {
    return new ErrorApi(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
  }
}
