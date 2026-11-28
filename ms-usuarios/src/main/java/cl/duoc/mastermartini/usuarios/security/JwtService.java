package cl.duoc.mastermartini.usuarios.security;

import cl.duoc.mastermartini.usuarios.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Clock;
import java.time.Duration;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Firma los tokens de sesión. Los otros microservicios los verifican con el mismo JWT_SECRET.
@Service
public class JwtService {

  static final Duration VIGENCIA = Duration.ofHours(1);

  private final SecretKey clave;
  private final String emisor;
  private final Clock reloj;

  public JwtService(
      @Value("${app.jwt.secret}") String secreto, @Value("${app.jwt.issuer}") String emisor, Clock reloj) {
    if (secreto == null || secreto.isBlank()) {
      throw new IllegalStateException("Falta la variable de entorno JWT_SECRET");
    }
    this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto));
    this.emisor = emisor;
    this.reloj = reloj;
  }

  public String generar(Usuario usuario) {
    Date ahora = Date.from(reloj.instant());
    return Jwts.builder()
        .subject(usuario.getCorreo())
        .issuer(emisor)
        .claim("id", usuario.getId())
        .claim("rol", usuario.getRol().name())
        .claim("nombre", usuario.getNombre())
        .issuedAt(ahora)
        .expiration(Date.from(reloj.instant().plus(VIGENCIA)))
        .signWith(clave)
        .compact();
  }

  // Lanza una JwtException si el token está alterado, vencido o es de otro emisor.
  public Claims validar(String token) {
    return Jwts.parser()
        .verifyWith(clave)
        .requireIssuer(emisor)
        .clock(() -> Date.from(reloj.instant()))
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}
