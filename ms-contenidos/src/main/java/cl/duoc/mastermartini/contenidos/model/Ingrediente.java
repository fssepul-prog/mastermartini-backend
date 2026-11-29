package cl.duoc.mastermartini.contenidos.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

// Ingrediente tal como lo publicó el autor del video.
@Embeddable
public record Ingrediente(
    @Column(nullable = false, length = 100) String nombre,
    @Column(nullable = false, length = 40) String cantidad) {
}
