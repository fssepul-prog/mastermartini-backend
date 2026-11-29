package cl.duoc.mastermartini.pedidos.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "pedidos")
@Getter
@Setter
public class Pedido {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  // Datos del cliente copiados de ms-usuarios al comprar: las bases no se comparten.
  @Column(nullable = false)
  private Long usuarioId;

  private String clienteNombre;
  private String clienteCorreo;
  private String clienteTelefono;
  private String rutEmpresa;
  private String tipoNegocio;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Entrega entrega;

  private String direccion;
  private String comuna;
  private String region;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Documento documento;

  private String razonSocial;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private EstadoPedido estado = EstadoPedido.PENDIENTE;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "pedido_items", joinColumns = @JoinColumn(name = "pedido_id"))
  @OrderColumn
  private List<ItemPedido> items = new ArrayList<>();

  private long total;

  @Column(nullable = false)
  private LocalDateTime fecha;

  private LocalDateTime actualizado;
}
