package ec.movilidad.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CalificacionRepository extends JpaRepository<Calificacion, Long> {

    boolean existsByBoletoId(Long boletoId);

    @Query("""
            select avg(c.estrellas) from Calificacion c
            where c.boleto.viaje.ruta.cooperativa.id = :cooperativaId
            """)
    Double promedioCooperativa(@Param("cooperativaId") Long cooperativaId);
}
