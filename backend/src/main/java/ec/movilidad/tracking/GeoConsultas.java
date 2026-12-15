package ec.movilidad.tracking;

import ec.movilidad.tracking.CalculadoraEta.ParadaTramo;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/** Consultas PostGIS que no encajan bien en JPA. */
@Repository
public class GeoConsultas {

    private final JdbcClient jdbc;

    public GeoConsultas(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    /** Avance (0 a 1) del punto proyectado sobre el trazado de la ruta. Vacío si la ruta no tiene trazado. */
    public Optional<Double> avanceEnRuta(Long rutaId, double lat, double lon) {
        return jdbc.sql("""
                        select ST_LineLocatePoint(r.trazado::geometry, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326))
                        from ruta r where r.id = :rutaId and r.trazado is not null
                        """)
                .param("rutaId", rutaId).param("lat", lat).param("lon", lon)
                .query(Double.class).optional();
    }

    /** Distancia en metros desde el punto hasta el trazado: sirve para detectar desvíos. */
    public Optional<Double> distanciaAlTrazado(Long rutaId, double lat, double lon) {
        return jdbc.sql("""
                        select ST_Distance(r.trazado, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography)
                        from ruta r where r.id = :rutaId and r.trazado is not null
                        """)
                .param("rutaId", rutaId).param("lat", lat).param("lon", lon)
                .query(Double.class).optional();
    }

    public List<ParadaTramo> paradasConFraccion(Long rutaId) {
        return jdbc.sql("""
                        select p.id, p.nombre,
                               coalesce(ST_LineLocatePoint(r.trazado::geometry, p.ubicacion::geometry), 0) as fraccion,
                               rp.minutos_desde_origen
                        from ruta_parada rp
                        join parada p on p.id = rp.parada_id
                        join ruta r on r.id = rp.ruta_id
                        where rp.ruta_id = :rutaId
                        order by rp.orden
                        """)
                .param("rutaId", rutaId)
                .query((rs, i) -> new ParadaTramo(rs.getLong(1), rs.getString(2), rs.getDouble(3), rs.getInt(4)))
                .list();
    }
}
