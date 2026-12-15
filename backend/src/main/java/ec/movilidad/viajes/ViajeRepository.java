package ec.movilidad.viajes;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ViajeRepository extends JpaRepository<Viaje, Long> {

    /** Viajes que salen en una ventana de tiempo y cuya ruta pasa por ambas paradas. */
    @Query("""
            select distinct v from Viaje v
              join fetch v.ruta r
              join fetch r.cooperativa
              join fetch v.unidad
              join r.paradas o
              join r.paradas d
            where o.parada.id = :origenId and d.parada.id = :destinoId and o.orden < d.orden
              and v.salida between :desde and :hasta
              and v.estado in (ec.movilidad.viajes.EstadoViaje.PROGRAMADO, ec.movilidad.viajes.EstadoViaje.EN_CURSO)
              and r.activa = true
            order by v.salida
            """)
    List<Viaje> buscar(@Param("origenId") Long origenId, @Param("destinoId") Long destinoId,
                       @Param("desde") Instant desde, @Param("hasta") Instant hasta);

    @Query("""
            select v from Viaje v join fetch v.ruta r join fetch v.unidad
            where r.cooperativa.id = :cooperativaId and v.salida between :desde and :hasta
            order by v.salida
            """)
    List<Viaje> deCooperativa(@Param("cooperativaId") Long cooperativaId,
                              @Param("desde") Instant desde, @Param("hasta") Instant hasta);

    @Query("""
            select v from Viaje v join fetch v.ruta join fetch v.unidad
            where v.conductor.id = :conductorId and v.salida between :desde and :hasta
            order by v.salida
            """)
    List<Viaje> deConductor(@Param("conductorId") Long conductorId,
                            @Param("desde") Instant desde, @Param("hasta") Instant hasta);

    boolean existsByRutaIdAndSalida(Long rutaId, Instant salida);
}
