package cl.duoc.mastermartini.pedidos.dto;

import cl.duoc.mastermartini.pedidos.model.Documento;
import cl.duoc.mastermartini.pedidos.model.Entrega;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

// Datos que llegan desde la app. El precio nunca viene del teléfono: se consulta a ms-catalogo.
public final class Solicitudes {

  private Solicitudes() {}

  public record Item(
      @NotBlank(message = "Falta el código del producto") String codigo,
      @Min(value = 1, message = "La cantidad mínima es 1") @Max(value = 200, message = "La cantidad máxima es 200")
          int cantidad) {}

  // La dirección es obligatoria solo para despacho y la razón social solo para factura (lo revisa el servicio).
  public record NuevoPedido(
      @NotEmpty(message = "El carro está vacío") @Size(max = 50, message = "Máximo 50 productos distintos")
          List<@Valid Item> items,
      @NotNull(message = "Elige despacho o retiro") Entrega entrega,
      @Size(max = 120, message = "Máximo 120 caracteres") String direccion,
      @Size(max = 60, message = "Máximo 60 caracteres") String comuna,
      @Size(max = 60, message = "Máximo 60 caracteres") String region,
      @NotNull(message = "Elige boleta o factura") Documento documento,
      @Size(max = 100, message = "Máximo 100 caracteres") String razonSocial) {}

  public record CambiarEstado(@NotNull(message = "Elige el nuevo estado") EstadoPedido estado) {}
}
