package cl.duoc.mastermartini.catalogo.model;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Producto del catálogo propio de Master Martini. El precio es referencial y es el del formato completo (ej. la caja de 12 x 1 L).
@Entity
@Table(name = "productos")
@Getter
@Setter
@NoArgsConstructor
public class Producto {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, unique = true, length = 20)
  private String codigo;

  @Column(nullable = false, length = 100)
  private String nombre;

  @Column(nullable = false, length = 60)
  private String categoria;

  @Column(nullable = false, length = 40)
  private String formato;

  @Convert(converter = ListaTexto.class)
  private List<String> sellos = new ArrayList<>();

  // Líneas de negocio: PP Panadería y Pastelería, FS Food Service, GE Gelatería, RT Retail.
  @Convert(converter = ListaTexto.class)
  private List<String> lineas = new ArrayList<>();

  // URL completa, o "/imagenes/<archivo>" cuando la imagen la sirve este microservicio.
  @Column(length = 500)
  private String imagen;

  @Column(nullable = false)
  private Integer precio;

  // Autor y licencia cuando la imagen lo exige (Wikimedia Commons).
  @Column(length = 200)
  private String credito;
}
