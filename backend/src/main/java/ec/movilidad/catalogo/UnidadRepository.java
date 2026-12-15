package ec.movilidad.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UnidadRepository extends JpaRepository<Unidad, Long> {

    List<Unidad> findByCooperativaIdOrderByNumero(Long cooperativaId);
}
