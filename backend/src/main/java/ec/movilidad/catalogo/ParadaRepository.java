package ec.movilidad.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ParadaRepository extends JpaRepository<Parada, Long> {

    @Query("""
            select p from Parada p
            where lower(p.nombre) like lower(concat('%', :q, '%'))
               or lower(p.ciudad) like lower(concat('%', :q, '%'))
            order by p.ciudad, p.nombre
            """)
    List<Parada> buscar(@Param("q") String q);

    /** Paradas dentro de un radio, ordenadas por distancia (usa el índice GiST). */
    @Query(value = """
            select p.* from parada p
            where ST_DWithin(p.ubicacion, ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography, :metros)
            order by p.ubicacion <-> ST_SetSRID(ST_MakePoint(:lon, :lat), 4326)::geography
            limit 20
            """, nativeQuery = true)
    List<Parada> cercanas(@Param("lat") double lat, @Param("lon") double lon, @Param("metros") double metros);
}
