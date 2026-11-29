package cl.duoc.mastermartini.pedidos.service;

import cl.duoc.mastermartini.pedidos.dto.Respuestas.PedidoDto;
import cl.duoc.mastermartini.pedidos.dto.Solicitudes;
import cl.duoc.mastermartini.pedidos.exception.ErrorApi;
import cl.duoc.mastermartini.pedidos.model.Documento;
import cl.duoc.mastermartini.pedidos.model.Entrega;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.model.ItemPedido;
import cl.duoc.mastermartini.pedidos.model.Pedido;
import cl.duoc.mastermartini.pedidos.repository.PedidoRepository;
import cl.duoc.mastermartini.pedidos.security.UsuarioToken;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PedidoService {

  public static final int CANTIDAD_MAXIMA = 200;

  private final PedidoRepository pedidos;
  private final CatalogoCliente catalogo;
  private final UsuariosCliente usuarios;
  private final Clock reloj;

  public PedidoService(PedidoRepository pedidos, CatalogoCliente catalogo, UsuariosCliente usuarios, Clock reloj) {
    this.pedidos = pedidos;
    this.catalogo = catalogo;
    this.usuarios = usuarios;
    this.reloj = reloj;
  }

  // El cliente envía su carro: los precios y nombres se toman del catálogo vigente, no del teléfono.
  @Transactional
  public PedidoDto crear(UsuarioToken usuario, Solicitudes.NuevoPedido datos, String autorizacion) {
    boolean despacho = datos.entrega() == Entrega.DESPACHO;
    if (despacho && (vacio(datos.direccion()) || vacio(datos.comuna()) || vacio(datos.region()))) {
      throw ErrorApi.reglaDeNegocio("Ingresa la dirección, la comuna y la región para el despacho");
    }
    boolean factura = datos.documento() == Documento.FACTURA;
    if (factura && vacio(datos.razonSocial())) {
      throw ErrorApi.reglaDeNegocio("Ingresa la razón social para la factura");
    }
    // Si un producto viene repetido se suman sus cantidades.
    Map<String, Integer> cantidades = new LinkedHashMap<>();
    datos.items().forEach(i -> cantidades.merge(i.codigo().trim().toUpperCase(), i.cantidad(), Integer::sum));
    if (cantidades.values().stream().anyMatch(c -> c > CANTIDAD_MAXIMA)) {
      throw ErrorApi.reglaDeNegocio("La cantidad máxima por producto es " + CANTIDAD_MAXIMA);
    }

    UsuariosCliente.Cuenta cuenta = usuarios.cuenta(autorizacion);
    List<ItemPedido> items = cantidades.entrySet().stream().map(e -> {
      CatalogoCliente.Producto p = catalogo.producto(e.getKey());
      String linea = p.lineas() == null || p.lineas().isEmpty() ? null : p.lineas().get(0);
      return new ItemPedido(p.codigo(), p.nombre(), p.formato(), linea, p.precio(), e.getValue());
    }).toList();

    Pedido pedido = new Pedido();
    pedido.setUsuarioId(usuario.id());
    pedido.setClienteNombre(cuenta.nombre());
    pedido.setClienteCorreo(cuenta.correo());
    pedido.setClienteTelefono(cuenta.telefono());
    pedido.setRutEmpresa(cuenta.rutEmpresa());
    pedido.setTipoNegocio(cuenta.tipoNegocio());
    pedido.setEntrega(datos.entrega());
    if (despacho) {
      pedido.setDireccion(datos.direccion().trim());
      pedido.setComuna(datos.comuna().trim());
      pedido.setRegion(datos.region().trim());
    }
    pedido.setDocumento(datos.documento());
    pedido.setRazonSocial(factura ? datos.razonSocial().trim() : null);
    pedido.setItems(items);
    pedido.setTotal(items.stream().mapToLong(ItemPedido::subtotal).sum());
    pedido.setFecha(LocalDateTime.now(reloj));
    return PedidoDto.de(pedidos.save(pedido));
  }

  @Transactional(readOnly = true)
  public List<PedidoDto> mios(Long usuarioId) {
    return pedidos.findByUsuarioIdOrderByFechaDesc(usuarioId).stream().map(PedidoDto::de).toList();
  }

  // Vendedor y administrador: todos los pedidos, o solo los de un estado.
  @Transactional(readOnly = true)
  public List<PedidoDto> listar(EstadoPedido estado) {
    List<Pedido> lista = estado == null ? pedidos.findAllByOrderByFechaDesc() : pedidos.findByEstadoOrderByFechaDesc(estado);
    return lista.stream().map(PedidoDto::de).toList();
  }

  @Transactional(readOnly = true)
  public PedidoDto obtener(Long id, UsuarioToken usuario) {
    Pedido p = buscar(id);
    if (!usuario.gestionaVentas() && !p.getUsuarioId().equals(usuario.id())) {
      throw ErrorApi.prohibido("Este pedido no es tuyo");
    }
    return PedidoDto.de(p);
  }

  @Transactional
  public PedidoDto cambiarEstado(Long id, EstadoPedido nuevo) {
    Pedido p = buscar(id);
    if (!p.getEstado().puedePasarA(nuevo, p.getEntrega())) {
      throw ErrorApi.reglaDeNegocio("Un pedido " + texto(p.getEstado()) + " no puede pasar a " + texto(nuevo));
    }
    return guardarEstado(p, nuevo);
  }

  // El cliente solo puede cancelar mientras nadie ha confirmado su pedido.
  @Transactional
  public PedidoDto cancelarPropio(Long id, UsuarioToken usuario) {
    Pedido p = buscar(id);
    if (!p.getUsuarioId().equals(usuario.id())) {
      throw ErrorApi.prohibido("Este pedido no es tuyo");
    }
    if (p.getEstado() != EstadoPedido.PENDIENTE) {
      throw ErrorApi.reglaDeNegocio("Solo puedes cancelar un pedido pendiente");
    }
    return guardarEstado(p, EstadoPedido.CANCELADO);
  }

  // ms-usuarios lo consulta antes de eliminar una cuenta: cuenta los pedidos que aún no terminan.
  @Transactional(readOnly = true)
  public long pendientes(Long usuarioId) {
    return pedidos.countByUsuarioIdAndEstadoIn(usuarioId, EstadoPedido.ABIERTOS);
  }

  private PedidoDto guardarEstado(Pedido p, EstadoPedido nuevo) {
    p.setEstado(nuevo);
    p.setActualizado(LocalDateTime.now(reloj));
    return PedidoDto.de(pedidos.save(p));
  }

  private Pedido buscar(Long id) {
    return pedidos.findById(id).orElseThrow(() -> ErrorApi.noEncontrado("No encontramos el pedido " + id));
  }

  private static String texto(EstadoPedido e) {
    return e.name().toLowerCase().replace("_", " ");
  }

  private static boolean vacio(String s) {
    return s == null || s.isBlank();
  }
}
