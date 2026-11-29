package cl.duoc.mastermartini.catalogo.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;

// Datos que envía el administrador para crear o editar un producto (y formato de los datos iniciales).
public record ProductoSolicitud(
    @NotBlank(message = "Ingresa el código")
    @Pattern(regexp = "[A-Z]{3}-\\d{2,3}", message = "Usa 3 letras, guion y número, ej: CRE-17")
    String codigo,

    @NotBlank(message = "Ingresa el nombre")
    @Size(max = 100, message = "Máximo 100 caracteres")
    String nombre,

    @NotBlank(message = "Elige la categoría")
    @Size(max = 60, message = "Máximo 60 caracteres")
    String categoria,

    @NotBlank(message = "Ingresa el formato de venta")
    @Pattern(regexp = "\\d{1,3} x \\d{1,4}(,\\d)? (kg|g|L|ml|unid)", message = "Usa cantidad x medida, ej: 12 x 1 L")
    String formato,

    List<@NotBlank String> sellos,

    @NotEmpty(message = "Elige al menos una línea de negocio")
    List<String> lineas,

    @Size(max = 500, message = "Máximo 500 caracteres")
    String imagen,

    @NotNull(message = "Ingresa el precio")
    @Min(value = 100, message = "El precio mínimo es $100")
    @Max(value = 9_999_999, message = "El precio máximo es $9.999.999")
    Integer precio,

    @Size(max = 200, message = "Máximo 200 caracteres")
    String credito) {
}
