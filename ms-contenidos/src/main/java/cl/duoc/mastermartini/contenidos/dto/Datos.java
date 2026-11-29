package cl.duoc.mastermartini.contenidos.dto;

import cl.duoc.mastermartini.contenidos.model.TipoContenido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

// Formato de un contenido en la API: lo que envía el administrador, lo que se carga al iniciar y lo que recibe la app.
public final class Datos {

  private Datos() {
  }

  public record Video(
      @NotBlank(message = "Ingresa el título del video") @Size(max = 120) String titulo,
      @NotBlank(message = "Ingresa el id del video de YouTube") @Pattern(regexp = "[\\w-]{6,20}",
          message = "El id de YouTube son letras, números, - o _, ej: 2n9IwTcRQSk") String videoId) {
  }

  public record IngredienteDato(@NotBlank @Size(max = 100) String nombre, @NotBlank @Size(max = 40) String cantidad) {
  }

  public record Receta(
      List<@Valid IngredienteDato> ingredientes, List<@NotBlank String> implementos, List<@NotBlank String> resumen) {
  }

  public record ModuloDato(
      @NotBlank(message = "Ingresa el título del módulo") @Size(max = 100) String titulo,
      @NotBlank(message = "Ingresa la duración, ej: 13 min") @Size(max = 60) String detalle,
      @NotNull(message = "Cada módulo necesita su video") @Valid Video video,
      @Valid Receta receta,
      List<@Pattern(regexp = "[A-Z]{3}-\\d{2,3}", message = "Código de producto no válido") String> insumos) {
  }

  // Entrada: crear o editar un contenido.
  public record ContenidoDatos(
      @NotNull(message = "Elige el tipo: RECETA, VIDEO o CURSO") TipoContenido tipo,
      @NotBlank(message = "Elige la categoría") @Size(max = 40) String categoria,
      @NotBlank(message = "Elige la línea de negocio") @Pattern(regexp = "PP|FS|GE|RT",
          message = "La línea debe ser PP, FS, GE o RT") String linea,
      @NotBlank(message = "Ingresa el título") @Size(max = 100, message = "Máximo 100 caracteres") String titulo,
      @NotBlank(message = "Ingresa el detalle, ej: Video de 12 min · Básica") @Size(max = 100) String detalle,
      @NotBlank(message = "Ingresa la descripción") @Size(max = 1000, message = "Máximo 1000 caracteres") String descripcion,
      @Size(max = 60) String imagen,
      @Valid Video video,
      @Valid Receta receta,
      List<@Pattern(regexp = "[A-Z]{3}-\\d{2,3}", message = "Código de producto no válido") String> insumos,
      Boolean destacado,
      List<@Valid ModuloDato> modulos) {
  }

  // Salida: el contenido con su id y sus visitas.
  public record ContenidoDto(
      Long id, TipoContenido tipo, String categoria, String linea, String titulo, String detalle, String descripcion,
      String imagen, Video video, Receta receta, List<String> insumos, boolean destacado, long visitas,
      List<ModuloDato> modulos) {
  }

  public record Destacar(boolean destacado) {
  }
}
