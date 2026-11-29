package cl.duoc.mastermartini.catalogo.dto;

import cl.duoc.mastermartini.catalogo.model.Producto;
import java.util.List;

public final class Respuestas {

  private Respuestas() {
  }

  public record ProductoDto(
      String codigo, String nombre, String categoria, String formato, List<String> sellos, List<String> lineas,
      String imagen, Integer precio, String credito) {

    public static ProductoDto de(Producto p) {
      return new ProductoDto(p.getCodigo(), p.getNombre(), p.getCategoria(), p.getFormato(), List.copyOf(p.getSellos()),
          List.copyOf(p.getLineas()), p.getImagen(), p.getPrecio(), p.getCredito());
    }
  }

  public record Categoria(String nombre, long cantidad) {
  }
}
