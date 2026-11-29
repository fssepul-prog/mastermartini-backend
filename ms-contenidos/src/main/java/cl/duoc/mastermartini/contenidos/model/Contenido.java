package cl.duoc.mastermartini.contenidos.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

// Receta, video o curso. Los insumos son códigos de productos de ms-catalogo: la app los enlaza a su ficha.
@Entity
@Table(name = "contenidos")
@Getter
@Setter
@NoArgsConstructor
public class Contenido {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false, length = 10)
  private TipoContenido tipo;

  @Column(nullable = false, length = 40)
  private String categoria;

  @Column(nullable = false, length = 2)
  private String linea;

  @Column(nullable = false, length = 100)
  private String titulo;

  @Column(nullable = false, length = 100)
  private String detalle;

  @Column(nullable = false, length = 1000)
  private String descripcion;

  // Nombre de la imagen que la app tiene guardada (ej. receta_croissant).
  @Column(length = 60)
  private String imagen;

  @Column(length = 120)
  private String videoTitulo;

  @Column(length = 20)
  private String videoId;

  private boolean destacado;

  private long visitas;

  @ElementCollection
  @CollectionTable(name = "contenido_ingredientes")
  @OrderColumn(name = "orden")
  private List<Ingrediente> ingredientes = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "contenido_implementos")
  @OrderColumn(name = "orden")
  @Column(name = "implemento")
  private List<String> implementos = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "contenido_pasos")
  @OrderColumn(name = "orden")
  @Column(name = "paso", length = 300)
  private List<String> resumen = new ArrayList<>();

  @ElementCollection
  @CollectionTable(name = "contenido_insumos")
  @OrderColumn(name = "orden")
  @Column(name = "codigo_producto", length = 20)
  private List<String> insumos = new ArrayList<>();

  @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
  @JoinColumn(name = "contenido_id")
  @OrderColumn(name = "orden")
  private List<Modulo> modulos = new ArrayList<>();
}
