package cl.duoc.mastermartini.pedidos.controller;

import cl.duoc.mastermartini.pedidos.dto.Respuestas.PedidoDto;
import cl.duoc.mastermartini.pedidos.dto.Solicitudes;
import cl.duoc.mastermartini.pedidos.model.EstadoPedido;
import cl.duoc.mastermartini.pedidos.security.UsuarioToken;
import cl.duoc.mastermartini.pedidos.service.PedidoService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

// Los permisos por rol están en SecurityConfig: el cliente compra; el vendedor y el administrador gestionan.
@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

  private final PedidoService pedidos;

  public PedidoController(PedidoService pedidos) {
    this.pedidos = pedidos;
  }

  @PostMapping
  @ResponseStatus(HttpStatus.CREATED)
  public PedidoDto crear(
      @Valid @RequestBody Solicitudes.NuevoPedido datos,
      @AuthenticationPrincipal UsuarioToken usuario,
      @RequestHeader("Authorization") String autorizacion) {
    return pedidos.crear(usuario, datos, autorizacion);
  }

  @GetMapping("/mios")
  public List<PedidoDto> mios(@AuthenticationPrincipal UsuarioToken usuario) {
    return pedidos.mios(usuario.id());
  }

  @GetMapping
  public List<PedidoDto> listar(@RequestParam(required = false) EstadoPedido estado) {
    return pedidos.listar(estado);
  }

  @GetMapping("/{id}")
  public PedidoDto obtener(@PathVariable Long id, @AuthenticationPrincipal UsuarioToken usuario) {
    return pedidos.obtener(id, usuario);
  }

  @PutMapping("/{id}/estado")
  public PedidoDto cambiarEstado(@PathVariable Long id, @Valid @RequestBody Solicitudes.CambiarEstado datos) {
    return pedidos.cambiarEstado(id, datos.estado());
  }

  @PutMapping("/{id}/cancelacion")
  public PedidoDto cancelar(@PathVariable Long id, @AuthenticationPrincipal UsuarioToken usuario) {
    return pedidos.cancelarPropio(id, usuario);
  }

  // ms-usuarios lo consulta antes de programar la eliminación de una cuenta.
  // Solo el propio cliente o un administrador pueden preguntar por un cliente.
  @GetMapping("/pendientes/cantidad")
  public Map<String, Long> pendientes(@RequestParam Long usuarioId, @AuthenticationPrincipal UsuarioToken usuario) {
    if (!usuario.esAdmin() && !usuarioId.equals(usuario.id())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    return Map.of("cantidad", pedidos.pendientes(usuarioId));
  }
}
