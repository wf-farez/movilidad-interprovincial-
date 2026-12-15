package ec.movilidad.boletos;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BoletoRepository extends JpaRepository<Boleto, Long> {

    @Query("select b.asiento from Boleto b where b.viaje.id = :viajeId and b.estado <> ec.movilidad.boletos.EstadoBoleto.CANCELADO")
    List<Integer> asientosOcupados(@Param("viajeId") Long viajeId);

    @Query("""
            select b from Boleto b join fetch b.viaje v join fetch v.ruta join fetch b.subida join fetch b.bajada
            where b.pasajero.id = :pasajeroId order by v.salida desc
            """)
    List<Boleto> dePasajero(@Param("pasajeroId") Long pasajeroId);

    @Query("""
            select b from Boleto b join fetch b.pasajero join fetch b.subida join fetch b.bajada
            where b.viaje.id = :viajeId and b.estado <> ec.movilidad.boletos.EstadoBoleto.CANCELADO
            order by b.asiento
            """)
    List<Boleto> manifiesto(@Param("viajeId") Long viajeId);

    Optional<Boleto> findByCodigo(UUID codigo);

    boolean existsByViajeIdAndPasajeroIdAndEstadoNot(Long viajeId, Long pasajeroId, EstadoBoleto estado);

    /** Asientos vendidos por viaje, en una sola consulta: filas [viajeId, cantidad]. */
    @Query("""
            select b.viaje.id, count(b) from Boleto b
            where b.viaje.id in :viajeIds and b.estado <> ec.movilidad.boletos.EstadoBoleto.CANCELADO
            group by b.viaje.id
            """)
    List<Object[]> contarVendidos(@Param("viajeIds") List<Long> viajeIds);
}
