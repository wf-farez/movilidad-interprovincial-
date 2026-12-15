package ec.movilidad.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReporteRepository extends JpaRepository<Reporte, Long> {

    @Query("""
            select r from Reporte r join fetch r.viaje v join fetch v.ruta ru join fetch r.pasajero
            where ru.cooperativa.id = :cooperativaId order by r.creadoEn desc
            """)
    List<Reporte> deCooperativa(@Param("cooperativaId") Long cooperativaId);
}
