package ec.movilidad;

import com.jayway.jsonpath.JsonPath;
import ec.movilidad.common.Zona;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfig.class)
class ApiIntegrationTest {

    @Autowired
    MockMvc mvc;

    private final String manana = LocalDate.now(Zona.ECUADOR).plusDays(1).toString();

    @Test
    void buscaTramoIntermedioConPrecioParcial() throws Exception {
        // Girón -> Santa Isabel: sirven tanto la ruta Cuenca - Santa Isabel como Cuenca - Machala.
        mvc.perform(get("/api/publico/viajes/buscar")
                        .param("origenId", "5").param("destinoId", "6").param("fecha", manana))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThan(0))))
                .andExpect(jsonPath("$[*].rutaId", hasItems(1, 3)))
                .andExpect(jsonPath("$[?(@.rutaId == 1)].precio", everyItem(is(1.0))));
    }

    @Test
    void noDevuelveViajesEnSentidoContrario() throws Exception {
        mvc.perform(get("/api/publico/viajes/buscar")
                        .param("origenId", "6").param("destinoId", "1").param("fecha", manana))
                .andExpect(status().isOk())
                // Solo rutas hacia Cuenca (Santa Isabel - Cuenca y Machala - Cuenca), nunca las de ida.
                .andExpect(jsonPath("$[*].rutaId", everyItem(anyOf(is(2), is(4)))))
                .andExpect(jsonPath("$[*].rutaId", hasItems(2, 4)));
    }

    @Test
    void paradasCercanasOrdenadasPorDistancia() throws Exception {
        mvc.perform(get("/api/publico/paradas/cercanas").param("lat", "-3.157").param("lon", "-79.147").param("radioKm", "30"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].nombre", is("Terminal de Girón")));
    }

    @Test
    void noSePuedeVenderDosVecesElMismoAsiento() throws Exception {
        String token = login("pasajero@demo.ec");
        long viajeId = primerViaje(1, 6);
        String compra = "{\"viajeId\":%d,\"asiento\":12,\"subidaId\":1,\"bajadaId\":6}".formatted(viajeId);

        mvc.perform(post("/api/boletos").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.precio", is(2.5)))
                .andExpect(jsonPath("$.estado", is("PAGADO")));

        mvc.perform(post("/api/boletos").header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content(compra))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/publico/viajes/{id}/asientos", viajeId))
                .andExpect(jsonPath("$.ocupados", hasItem(12)));
    }

    @Test
    void rechazaBajadaAntesDeSubida() throws Exception {
        long viajeId = primerViaje(1, 6);
        mvc.perform(post("/api/boletos").header("Authorization", "Bearer " + login("pasajero@demo.ec"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"viajeId\":%d,\"asiento\":3,\"subidaId\":6,\"bajadaId\":1}".formatted(viajeId)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void controlDeAccesoPorRolYCooperativa() throws Exception {
        mvc.perform(get("/api/boletos/mios")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/unidades").header("Authorization", "Bearer " + login("pasajero@demo.ec")))
                .andExpect(status().isForbidden());

        String adminYunguilla = login("admin@yunguilla.demo");
        mvc.perform(get("/api/admin/unidades").header("Authorization", "Bearer " + adminYunguilla))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].placa", everyItem(startsWith("ABC"))));
        mvc.perform(get("/api/admin/unidades").param("cooperativaId", "2")
                        .header("Authorization", "Bearer " + adminYunguilla))
                .andExpect(status().isForbidden());
    }

    @Test
    void registroValidaDatos() throws Exception {
        mvc.perform(post("/api/auth/registro").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"no-es-correo\",\"password\":\"123\",\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.email").exists())
                .andExpect(jsonPath("$.campos.password").exists());
    }

    @Test
    void conductorEnviaGpsYRecibeHorasEstimadas() throws Exception {
        String token = login("conductor2@yunguilla.demo");
        String viajes = mvc.perform(get("/api/conductor/viajes").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        Integer viajeId = JsonPath.<List<Integer>>read(viajes, "$[*].id").getFirst();

        mvc.perform(post("/api/conductor/viajes/{id}/posicion", viajeId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lat\":-3.16,\"lon\":-79.15}"))
                .andExpect(status().isConflict()); // todavía no ha iniciado

        mvc.perform(post("/api/conductor/viajes/{id}/iniciar", viajeId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk()).andExpect(jsonPath("$.estado", is("EN_CURSO")));

        // Ruta Santa Isabel -> Cuenca, el bus está en Girón: faltan Cumbe, Tarqui, Feria Libre y Cuenca.
        mvc.perform(post("/api/conductor/viajes/{id}/posicion", viajeId).header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"lat\":-3.157,\"lon\":-79.147,\"velocidadKmh\":55}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.progreso", closeTo(0.4, 0.15)))
                .andExpect(jsonPath("$.proximasParadas[*].nombre",
                        contains("Cumbe", "Tarqui", "Feria Libre", "Terminal Terrestre de Cuenca")));

        mvc.perform(get("/api/publico/viajes/{id}/recorrido", viajeId))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    private String login(String email) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"%s\",\"password\":\"demo1234\"}".formatted(email)))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(body, "$.token");
    }

    private long primerViaje(long origen, long destino) throws Exception {
        String body = mvc.perform(get("/api/publico/viajes/buscar")
                        .param("origenId", String.valueOf(origen)).param("destinoId", String.valueOf(destino))
                        .param("fecha", manana))
                .andReturn().getResponse().getContentAsString();
        List<Integer> ids = JsonPath.read(body, "$[*].viajeId");
        assertThat(ids).isNotEmpty();
        return ids.getFirst();
    }
}
