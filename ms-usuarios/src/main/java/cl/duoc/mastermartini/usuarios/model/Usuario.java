package cl.duoc.mastermartini.usuarios.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "usuarios")
@Getter
@Setter
public class Usuario {

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @Column(nullable = false)
  private String nombre;

  @Column(nullable = false, unique = true)
  private String correo;

  // Solo el hash BCrypt: la contraseña en texto plano nunca se guarda.
  @Column(nullable = false)
  private String clave;

  private String telefono;
  private String rutEmpresa;
  private String tipoNegocio;

  // Dirección de despacho: se pide al confirmar el primer pedido, no en el registro.
  private String direccion;
  private String comuna;
  private String region;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private Rol rol = Rol.CLIENTE;

  @Enumerated(EnumType.STRING)
  @Column(nullable = false)
  private EstadoCuenta estado = EstadoCuenta.ACTIVA;

  private LocalDate eliminacionProgramadaPara;

  // true si la pidió un administrador: la cuenta queda suspendida hasta borrarse.
  private boolean eliminacionPorAdmin;

  private LocalDateTime fechaRegistro = LocalDateTime.now();

  public boolean suspendida() {
    return estado == EstadoCuenta.ELIMINACION_PROGRAMADA && eliminacionPorAdmin;
  }

  public void programarEliminacion(LocalDate fecha, boolean porAdmin) {
    estado = EstadoCuenta.ELIMINACION_PROGRAMADA;
    eliminacionProgramadaPara = fecha;
    eliminacionPorAdmin = porAdmin;
  }

  public void cancelarEliminacion() {
    estado = EstadoCuenta.ACTIVA;
    eliminacionProgramadaPara = null;
    eliminacionPorAdmin = false;
  }
}
