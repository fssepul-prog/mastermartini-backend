package cl.duoc.mastermartini.contenidos.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

// Solo verifica tokens: los firma ms-usuarios con el mismo JWT_SECRET.
@Service
public class JwtVerificador {

  private final SecretKey clave;
  private final String emisor;

  public JwtVerificador(@Value("${app.jwt.secret}") String secreto, @Value("${app.jwt.issuer}") String emisor) {
    if (secreto == null || secreto.isBlank()) {
      throw new IllegalStateException("Falta la variable de entorno JWT_SECRET");
    }
    this.clave = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secreto));
    this.emisor = emisor;
  }

  // Lanza una JwtException si el token está alterado, vencido o es de otro emisor.
  public UsuarioToken verificar(String token) {
    Claims datos = Jwts.parser().verifyWith(clave).requireIssuer(emisor).build().parseSignedClaims(token).getPayload();
    return new UsuarioToken(datos.get("id", Long.class), datos.getSubject(), datos.get("rol", String.class));
  }
}
