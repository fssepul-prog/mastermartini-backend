package cl.duoc.mastermartini.contenidos.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Módulo de un curso: tiene su propio video, receta e insumos.
@Entity
@Table(name = "modulos")
@Getter
@Setter
@NoArgsConstructor
public class Modulo {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false, length = 100)
  private String titulo;

  @Column(nullable = false, length = 60)
  private String detalle;

  @Column(nullable = false, length = 120)
  private String videoTitulo;

  @Column(nullable = false, length = 20)
  private String videoId;

  @ElementCollection
  @CollectionTable(name = "modulo_ingredientes")
  @OrderColumn(name = "orden")
  private List<Ingrediente> ingredientes = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "modulo_implementos")
  @OrderColumn(name = "orden")
  @Column(name = "implemento")
  private List<String> implementos = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "modulo_pasos")
  @OrderColumn(name = "orden")
  @Column(name = "paso", length = 300)
  private List<String> resumen = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "modulo_insumos")
  @OrderColumn(name = "orden")
  @Column(name = "codigo_producto", length = 20)
  private List<String> insumos = new ArrayList<>();
}
