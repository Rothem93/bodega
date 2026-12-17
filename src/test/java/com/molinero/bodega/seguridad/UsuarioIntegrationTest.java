package com.molinero.bodega.seguridad;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Usuarios en base de datos, permisos por rol, invalidación de tokens y freno a la fuerza bruta. */
@SpringBootTest(properties = "bodega.scheduler.intervalo-ms=3600000")
@AutoConfigureMockMvc
@Transactional
class UsuarioIntegrationTest {

    @Autowired private MockMvc mockMvc;

    private String admin;

    @BeforeEach
    void loginAdmin() throws Exception {
        admin = token("admin", "admin");
    }

    @Test
    void login_devuelveElRol_yYoDiceQuienSoy() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"ADMIN\", \"password\": \"admin\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("admin"))
                .andExpect(jsonPath("$.rol").value("ADMIN"));
        mockMvc.perform(get("/api/auth/yo").header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rol").value("ADMIN"));
        mockMvc.perform(get("/api/auth/yo")).andExpect(status().isUnauthorized());
    }

    @Test
    void operario_haceElTrabajoDiarioPeroNoEditaNiBorra() throws Exception {
        crearUsuario("ana", "OPERARIO", "clave-de-ana");
        var ana = token("ana", "clave-de-ana");
        Integer corcho = JsonPath.read(con(admin, post("/api/corchos"), "{\"nombre\": \"Corcho\", \"cantidad\": 10}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");

        mockMvc.perform(get("/api/corchos").header("Authorization", ana)).andExpect(status().isOk());
        con(ana, post("/api/escaneo/etiquetas"), "{\"tipo\": \"CORCHO\", \"ids\": [%d]}".formatted(corcho))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value("COR-%06d".formatted(corcho)));
        con(ana, post("/api/movimientos/entrada"), """
                {"tipo": "CORCHO", "entidadId": %d, "cantidad": 5}
                """.formatted(corcho))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.usuario").value("ana"));

        // Con un origen que no existe da 404, pero pasa el control de permisos (no 403).
        con(ana, post("/api/operaciones/trasiego"), "{\"barricaOrigenId\": 999999, \"destinos\": [{\"barricaId\": 1, \"litros\": 1}]}")
                .andExpect(status().isNotFound());
        con(ana, post("/api/corchos"), "{\"nombre\": \"Otro\", \"cantidad\": 1}")
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.detail").value(containsString("No tienes permiso")));
        con(ana, put("/api/corchos/" + corcho), "{\"nombre\": \"Cambiado\", \"cantidad\": 15}").andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/corchos/" + corcho).header("Authorization", ana)).andExpect(status().isForbidden());
        con(ana, post("/api/catalogo/tipos-uva"), "{\"nombre\": \"Nueva\"}").andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios").header("Authorization", ana)).andExpect(status().isForbidden());
    }

    @Test
    void usuarioDesactivado_pierdeElAccesoAlMomento_yNoPuedeEntrar() throws Exception {
        Integer id = crearUsuario("luis", "OPERARIO", "clave-de-luis");
        var luis = token("luis", "clave-de-luis");

        con(admin, put("/api/usuarios/" + id), "{\"nombre\": \"Luis\", \"rol\": \"OPERARIO\", \"activo\": false}")
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/vinos").header("Authorization", luis)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"luis\", \"password\": \"clave-de-luis\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Credenciales inválidas"));
    }

    @Test
    void cambiarLaContrasena_invalidaLosTokensAnteriores() throws Exception {
        crearUsuario("eva", "OPERARIO", "clave-de-eva");
        var eva = token("eva", "clave-de-eva");

        con(eva, post("/api/auth/cambiar-password"), "{\"actual\": \"mala\", \"nueva\": \"nueva-clave-eva\"}")
                .andExpect(status().isConflict());
        con(eva, post("/api/auth/cambiar-password"), "{\"actual\": \"clave-de-eva\", \"nueva\": \"nueva-clave-eva\"}")
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/vinos").header("Authorization", eva)).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/vinos").header("Authorization", token("eva", "nueva-clave-eva"))).andExpect(status().isOk());
    }

    @Test
    void elAdministradorRestableceContrasenas_yNoPuedeQuedarseSinAdministradores() throws Exception {
        Integer id = crearUsuario("pepe", "OPERARIO", "clave-de-pepe");
        con(admin, post("/api/usuarios/" + id + "/password"), "{\"password\": \"otra-clave-pepe\"}")
                .andExpect(status().isNoContent());
        token("pepe", "otra-clave-pepe");

        Integer yo = JsonPath.read(mockMvc.perform(get("/api/auth/yo").header("Authorization", admin))
                .andReturn().getResponse().getContentAsString(), "$.id");
        con(admin, put("/api/usuarios/" + yo), "{\"nombre\": \"Yo\", \"rol\": \"OPERARIO\", \"activo\": true}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(containsString("a ti mismo")));
    }

    @Test
    void altasNoValidas_seRechazan() throws Exception {
        crearUsuario("rosa", "OPERARIO", "clave-de-rosa");
        con(admin, post("/api/usuarios"), "{\"username\": \"ROSA\", \"rol\": \"OPERARIO\", \"password\": \"clave-larga\"}")
                .andExpect(status().isConflict());
        con(admin, post("/api/usuarios"), "{\"username\": \"con espacio\", \"rol\": \"OPERARIO\", \"password\": \"clave-larga\"}")
                .andExpect(status().isBadRequest());
        con(admin, post("/api/usuarios"), "{\"username\": \"corta\", \"rol\": \"OPERARIO\", \"password\": \"1234\"}")
                .andExpect(status().isBadRequest());
    }

    @Test
    void demasiadosFallos_bloqueanElLogin() throws Exception {
        crearUsuario("bruto", "OPERARIO", "clave-de-bruto");
        for (int i = 0; i < 5; i++) {
            mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\": \"bruto\", \"password\": \"mala-" + i + "\"}"))
                    .andExpect(status().isUnauthorized());
        }
        // Ni siquiera con la contraseña buena, hasta que pase el bloqueo
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"bruto\", \"password\": \"clave-de-bruto\"}"))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.detail").value(containsString("Demasiados intentos")));
    }

    private Integer crearUsuario(String username, String rol, String password) throws Exception {
        return JsonPath.read(con(admin, post("/api/usuarios"), """
                {"username": "%s", "rol": "%s", "password": "%s"}
                """.formatted(username, rol, password))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
    }

    private String token(String username, String password) throws Exception {
        var respuesta = mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\": \"%s\", \"password\": \"%s\"}".formatted(username, password)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return "Bearer " + JsonPath.read(respuesta, "$.token");
    }

    private ResultActions con(String token, MockHttpServletRequestBuilder peticion, String json) throws Exception {
        return mockMvc.perform(peticion.header("Authorization", token).contentType(MediaType.APPLICATION_JSON).content(json));
    }
}
