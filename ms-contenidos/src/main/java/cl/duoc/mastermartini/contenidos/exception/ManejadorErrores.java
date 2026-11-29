package cl.duoc.mastermartini.contenidos.exception;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

// Todos los errores llegan a la app como JSON; los de validación traen el mensaje de cada campo.
@RestControllerAdvice
public class ManejadorErrores {

  @ExceptionHandler(ErrorApi.class)
  public ResponseEntity<Map<String, String>> errorDeNegocio(ErrorApi e) {
    return ResponseEntity.status(e.getEstado()).body(Map.of("error", e.getMessage()));
  }

  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> datosInvalidos(MethodArgumentNotValidException e) {
    Map<String, String> campos = new LinkedHashMap<>();
    e.getBindingResult().getFieldErrors().forEach(f -> campos.putIfAbsent(f.getField(), f.getDefaultMessage()));
    return ResponseEntity.badRequest().body(Map.of("error", "Revisa los datos ingresados", "campos", campos));
  }

  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, String>> cuerpoIlegible(HttpMessageNotReadableException e) {
    return ResponseEntity.badRequest().body(Map.of("error", "La solicitud no tiene un formato válido"));
  }
}
