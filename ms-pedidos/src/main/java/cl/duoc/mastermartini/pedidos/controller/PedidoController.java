package cl.duoc.mastermartini.pedidos.controller;

import cl.duoc.mastermartini.pedidos.security.UsuarioToken;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/pedidos")
public class PedidoController {

  // ms-usuarios lo consulta antes de programar la eliminación de una cuenta.
  // Solo el propio cliente o un administrador pueden preguntar por un cliente.
  @GetMapping("/pendientes/cantidad")
  public Map<String, Long> pendientes(@RequestParam Long usuarioId, @AuthenticationPrincipal UsuarioToken usuario) {
    if (!usuario.esAdmin() && !usuarioId.equals(usuario.id())) {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN);
    }
    // shortcut: siempre 0 porque los pedidos aún no existen; en la fase 4 se cuenta en la base mm_pedidos.
    return Map.of("cantidad", 0L);
  }
}
