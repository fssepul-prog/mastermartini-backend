package cl.duoc.mastermartini.pedidos.controller;

import cl.duoc.mastermartini.pedidos.dto.Respuestas.ReporteVentas;
import cl.duoc.mastermartini.pedidos.service.ReporteService;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Solo el administrador (ver SecurityConfig). Las fechas van como 2026-11-30.
@RestController
@RequestMapping("/api/v1/reportes")
public class ReporteController {

  private final ReporteService reportes;

  public ReporteController(ReporteService reportes) {
    this.reportes = reportes;
  }

  @GetMapping("/ventas")
  public ReporteVentas ventas(
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
    return reportes.ventas(desde, hasta);
  }
}
