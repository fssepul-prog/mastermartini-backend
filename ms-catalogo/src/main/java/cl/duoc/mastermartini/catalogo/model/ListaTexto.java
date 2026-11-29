package cl.duoc.mastermartini.catalogo.model;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

// Guarda una lista corta (sellos, líneas) en una sola columna: "Plant Based,Origen vegetal".
@Converter
public class ListaTexto implements AttributeConverter<List<String>, String> {

  @Override
  public String convertToDatabaseColumn(List<String> lista) {
    return lista == null || lista.isEmpty() ? "" : String.join(",", lista);
  }

  @Override
  public List<String> convertToEntityAttribute(String texto) {
    if (texto == null || texto.isBlank()) {
      return new ArrayList<>();
    }
    return new ArrayList<>(Arrays.stream(texto.split(",")).map(String::trim).toList());
  }
}
