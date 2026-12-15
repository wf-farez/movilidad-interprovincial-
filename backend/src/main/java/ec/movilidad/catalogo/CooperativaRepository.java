package ec.movilidad.catalogo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CooperativaRepository extends JpaRepository<Cooperativa, Long> {

    List<Cooperativa> findByActivaTrueOrderByNombre();
}
