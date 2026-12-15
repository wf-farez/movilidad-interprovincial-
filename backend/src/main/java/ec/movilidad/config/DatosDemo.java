package ec.movilidad.config;

import ec.movilidad.catalogo.CooperativaRepository;
import ec.movilidad.catalogo.RutaRepository;
import ec.movilidad.catalogo.UnidadRepository;
import ec.movilidad.common.Zona;
import ec.movilidad.usuarios.Rol;
import ec.movilidad.usuarios.Usuario;
import ec.movilidad.usuarios.UsuarioRepository;
import ec.movilidad.viajes.Viaje;
import ec.movilidad.viajes.ViajeRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Crea usuarios de demostración y programa viajes para los próximos 7 días,
 * para que la demo pública siempre tenga horarios. Es idempotente.
 */
@Component
@ConditionalOnProperty(name = "app.demo.habilitado", havingValue = "true")
public class DatosDemo implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DatosDemo.class);

    private final UsuarioRepository usuarios;
    private final CooperativaRepository cooperativas;
    private final RutaRepository rutas;
    private final UnidadRepository unidades;
    private final ViajeRepository viajes;
    private final PasswordEncoder encoder;
    private final AppProperties props;

    public DatosDemo(UsuarioRepository usuarios, CooperativaRepository cooperativas, RutaRepository rutas,
                     UnidadRepository unidades, ViajeRepository viajes, PasswordEncoder encoder, AppProperties props) {
        this.usuarios = usuarios;
        this.cooperativas = cooperativas;
        this.rutas = rutas;
        this.unidades = unidades;
        this.viajes = viajes;
        this.encoder = encoder;
        this.props = props;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        usuario("admin@demo.ec", "Admin Plataforma", Rol.SUPERADMIN, null);
        usuario("admin@yunguilla.demo", "Admin Yunguilla", Rol.ADMIN_COOPERATIVA, 1L);
        usuario("admin@surandino.demo", "Admin Sur Andino", Rol.ADMIN_COOPERATIVA, 2L);
        Usuario c1 = usuario("conductor1@yunguilla.demo", "Conductor Unidad 11", Rol.CONDUCTOR, 1L);
        Usuario c2 = usuario("conductor2@yunguilla.demo", "Conductor Unidad 12", Rol.CONDUCTOR, 1L);
        Usuario c3 = usuario("conductor@surandino.demo", "Conductor Unidad 21", Rol.CONDUCTOR, 2L);
        usuario("pasajero@demo.ec", "Pasajero Demo", Rol.PASAJERO, null);

        LocalDate hoy = LocalDate.now(Zona.ECUADOR);
        int creados = 0;
        for (int d = 0; d < 7; d++) {
            LocalDate dia = hoy.plusDays(d);
            creados += programar(1L, 1L, c1, dia, "05:30", "08:00", "11:00", "14:00", "17:00");
            creados += programar(2L, 2L, c2, dia, "06:00", "09:00", "12:30", "15:30", "18:30");
            creados += programar(3L, 4L, c3, dia, "07:00", "13:00", "22:00");
            creados += programar(4L, 5L, null, dia, "06:30", "12:00", "23:00");
        }
        log.info("Datos demo listos ({} viajes nuevos)", creados);
    }

    private Usuario usuario(String email, String nombre, Rol rol, Long cooperativaId) {
        return usuarios.findByEmailIgnoreCase(email).orElseGet(() -> usuarios.save(new Usuario(email,
                encoder.encode(props.demo().password()), nombre, rol,
                cooperativaId == null ? null : cooperativas.getReferenceById(cooperativaId))));
    }

    private int programar(Long rutaId, Long unidadId, Usuario conductor, LocalDate dia, String... horas) {
        var ruta = rutas.getReferenceById(rutaId);
        var unidad = unidades.getReferenceById(unidadId);
        int n = 0;
        for (String h : List.of(horas)) {
            Instant salida = dia.atTime(LocalTime.parse(h)).atZone(Zona.ECUADOR).toInstant();
            if (!viajes.existsByRutaIdAndSalida(rutaId, salida)) {
                viajes.save(new Viaje(ruta, unidad, conductor, salida));
                n++;
            }
        }
        return n;
    }
}
