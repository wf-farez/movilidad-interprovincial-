package ec.movilidad.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RutaRepository extends JpaRepository<Ruta, Long> {

    List<Ruta> findByActivaTrueOrderByNombre();

    List<Ruta> findByCooperativaIdOrderByNombre(Long cooperativaId);
}
