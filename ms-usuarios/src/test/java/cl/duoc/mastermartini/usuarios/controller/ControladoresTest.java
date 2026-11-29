package cl.duoc.mastermartini.usuarios.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import cl.duoc.mastermartini.usuarios.config.SecurityConfig;
import cl.duoc.mastermartini.usuarios.dto.Respuestas;
import cl.duoc.mastermartini.usuarios.exception.ErrorApi;
import cl.duoc.mastermartini.usuarios.model.EstadoCuenta;
import cl.duoc.mastermartini.usuarios.model.Rol;
import cl.duoc.mastermartini.usuarios.repository.UsuarioRepository;
import cl.duoc.mastermartini.usuarios.security.JwtService;
import cl.duoc.mastermartini.usuarios.service.AuthService;
import cl.duoc.mastermartini.usuarios.service.CuentaService;
import io.jsonwebtoken.MalformedJwtException;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

// Rutas, validaciones y permisos por rol, con los servicios simulados.
@WebMvcTest({AuthController.class, CuentaController.class})
@Import(SecurityConfig.class)
class ControladoresTest {

  private static final Respuestas.Cuenta ANA = new Respuestas.Cuenta(
      2L, "Ana Pérez", "ana@correo.cl", "912345678", "76.123.456-0", "Pastelería",
      Rol.CLIENTE, EstadoCuenta.ACTIVA, null, false, null, null, null);
  private static final String REGISTRO_VALIDO = """
      {"nombre":"Ana Pérez","correo":"ana@correo.cl","telefono":"912345678","rutEmpresa":"76.123.456-0",
       "tipoNegocio":"Pastelería","clave":"secreta123","aceptaTerminos":true}""";

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private AuthService auth;

  @MockitoBean
  private CuentaService cuentas;

  @MockitoBean
  private JwtService jwtService;

  @MockitoBean
  private UsuarioRepository usuarios;

  // El token de la cabecera es solo de relleno: la sesión la entrega with(user(...)).
  @BeforeEach
  void tokenDeRellenoNoAutentica() {
    when(jwtService.validar(any())).thenThrow(new MalformedJwtException("token de relleno"));
  }

  @Test
  void registroValidoResponde201ConElToken() throws Exception {
    when(auth.registrar(any())).thenReturn(new Respuestas.Sesion("token", ANA));

    mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(REGISTRO_VALIDO))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.token").value("token"))
        .andExpect(jsonPath("$.cuenta.rol").value("CLIENTE"));
  }

  @Test
  void registroInvalidoResponde400ConElMensajeDeCadaCampo() throws Exception {
    String invalido = """
        {"nombre":"A","correo":"correo-malo","telefono":"123","rutEmpresa":"76.123.456-1",
         "tipoNegocio":"","clave":"123","aceptaTerminos":false}""";

    mvc.perform(post("/api/v1/auth/registro").contentType(MediaType.APPLICATION_JSON).content(invalido))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.correo").value("Ingresa un correo válido, ej: nombre@correo.cl"))
        .andExpect(jsonPath("$.campos.rutEmpresa").value("RUT inválido, ej: 76.123.456-0"))
        .andExpect(jsonPath("$.campos.aceptaTerminos").value("Debes aceptar los términos"));
  }

  @Test
  void unCuerpoIlegibleResponde400() throws Exception {
    mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON).content("{no es json"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.error").value("La solicitud no tiene un formato válido"));
  }

  @Test
  void credencialesIncorrectasResponden401ConElMensaje() throws Exception {
    when(auth.iniciarSesion(any())).thenThrow(ErrorApi.noAutorizado("Correo o contraseña incorrectos"));

    mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
            .content("{\"correo\":\"ana@correo.cl\",\"clave\":\"mala\"}"))
        .andExpect(status().isUnauthorized())
        .andExpect(jsonPath("$.error").value("Correo o contraseña incorrectos"));
  }

  @Test
  void miPerfilExigeSesion() throws Exception {
    mvc.perform(get("/api/v1/usuarios/me")).andExpect(status().isUnauthorized());

    when(cuentas.perfil("ana@correo.cl")).thenReturn(ANA);
    mvc.perform(get("/api/v1/usuarios/me").with(user("ana@correo.cl").roles("CLIENTE")))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.nombre").value("Ana Pérez"));
  }

  @Test
  void elClienteProgramaYCancelaSuEliminacion() throws Exception {
    when(cuentas.programarEliminacionPropia("ana@correo.cl", "ana@correo.cl", "Bearer t")).thenReturn(ANA);
    when(cuentas.cancelarEliminacionPropia("ana@correo.cl")).thenReturn(ANA);

    mvc.perform(post("/api/v1/usuarios/me/eliminacion").with(user("ana@correo.cl").roles("CLIENTE"))
            .header("Authorization", "Bearer t").contentType(MediaType.APPLICATION_JSON)
            .content("{\"correo\":\"ana@correo.cl\"}"))
        .andExpect(status().isOk());
    mvc.perform(delete("/api/v1/usuarios/me/eliminacion").with(user("ana@correo.cl").roles("CLIENTE")))
        .andExpect(status().isOk());
  }

  @Test
  void elClienteGuardaSuDireccionDeDespachoValidada() throws Exception {
    when(cuentas.guardarDespacho(eq("ana@correo.cl"), any())).thenReturn(ANA);

    mvc.perform(put("/api/v1/usuarios/me/despacho").with(user("ana@correo.cl").roles("CLIENTE"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"direccion\":\"Av. Matta 123\",\"comuna\":\"Santiago\",\"region\":\"Metropolitana\"}"))
        .andExpect(status().isOk());
    mvc.perform(put("/api/v1/usuarios/me/despacho").with(user("ana@correo.cl").roles("CLIENTE"))
            .contentType(MediaType.APPLICATION_JSON).content("{\"direccion\":\"\",\"comuna\":\"Santiago\"}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.campos.direccion").value("Ingresa la calle y el número"))
        .andExpect(jsonPath("$.campos.region").value("Elige la región"));
    mvc.perform(put("/api/v1/usuarios/me/despacho").with(user("v@mastermartini.cl").roles("VENDEDOR"))
            .contentType(MediaType.APPLICATION_JSON)
            .content("{\"direccion\":\"Av. Matta 123\",\"comuna\":\"Santiago\",\"region\":\"Metropolitana\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void unVendedorNoPuedeEliminarSuPropiaCuenta() throws Exception {
    mvc.perform(post("/api/v1/usuarios/me/eliminacion").with(user("v@mastermartini.cl").roles("VENDEDOR"))
            .header("Authorization", "Bearer t").contentType(MediaType.APPLICATION_JSON)
            .content("{\"correo\":\"v@mastermartini.cl\"}"))
        .andExpect(status().isForbidden());
  }

  @Test
  void unClienteNoPuedeUsarLasRutasDelAdministrador() throws Exception {
    mvc.perform(get("/api/v1/usuarios").with(user("ana@correo.cl").roles("CLIENTE")))
        .andExpect(status().isForbidden());
  }

  @Test
  void elAdministradorGestionaLasCuentas() throws Exception {
    var admin = user("admin@mastermartini.local").roles("ADMIN");
    when(cuentas.listar()).thenReturn(List.of(ANA));
    when(cuentas.crear(any())).thenReturn(ANA);
    when(cuentas.cambiarRol(eq(2L), eq(Rol.VENDEDOR), eq("admin@mastermartini.local"))).thenReturn(ANA);
    when(cuentas.programarEliminacionPorAdmin(2L, "admin@mastermartini.local", "Bearer t")).thenReturn(ANA);
    when(cuentas.cancelarEliminacionPorAdmin(2L)).thenReturn(ANA);

    mvc.perform(get("/api/v1/usuarios").with(admin))
        .andExpect(status().isOk()).andExpect(jsonPath("$[0].correo").value("ana@correo.cl"));
    mvc.perform(post("/api/v1/usuarios").with(admin).contentType(MediaType.APPLICATION_JSON)
            .content("{\"nombre\":\"Ana Pérez\",\"correo\":\"ana@correo.cl\",\"clave\":\"clave-segura\",\"rol\":\"CLIENTE\"}"))
        .andExpect(status().isCreated());
    mvc.perform(put("/api/v1/usuarios/2/rol").with(admin).contentType(MediaType.APPLICATION_JSON)
            .content("{\"rol\":\"VENDEDOR\"}"))
        .andExpect(status().isOk());
    mvc.perform(post("/api/v1/usuarios/2/eliminacion").with(admin).header("Authorization", "Bearer t"))
        .andExpect(status().isOk());
    mvc.perform(delete("/api/v1/usuarios/2/eliminacion").with(admin)).andExpect(status().isOk());
  }

  @Test
  void unaReglaDeNegocioIncumplidaLlegaConSuCodigo() throws Exception {
    when(cuentas.programarEliminacionPorAdmin(1L, "admin@mastermartini.local", "Bearer t"))
        .thenThrow(ErrorApi.reglaDeNegocio("No puedes eliminar tu propia cuenta"));

    mvc.perform(post("/api/v1/usuarios/1/eliminacion").with(user("admin@mastermartini.local").roles("ADMIN"))
            .header("Authorization", "Bearer t"))
        .andExpect(status().isUnprocessableContent())
        .andExpect(jsonPath("$.error").value("No puedes eliminar tu propia cuenta"));
  }
}
