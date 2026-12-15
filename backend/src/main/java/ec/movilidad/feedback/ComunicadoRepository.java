package ec.movilidad.feedback;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface ComunicadoRepository extends JpaRepository<Comunicado, Long> {

    @Query("""
            select c from Comunicado c join fetch c.cooperativa left join fetch c.ruta
            where (:cooperativaId is null or c.cooperativa.id = :cooperativaId)
              and (c.vigenteHasta is null or c.vigenteHasta > :ahora)
            order by c.publicadoEn desc
            """)
    List<Comunicado> vigentes(@Param("cooperativaId") Long cooperativaId, @Param("ahora") Instant ahora);
}
