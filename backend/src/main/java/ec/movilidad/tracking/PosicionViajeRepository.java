package ec.movilidad.tracking;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PosicionViajeRepository extends JpaRepository<PosicionViaje, Long> {

    List<PosicionViaje> findTop200ByViajeIdOrderByRegistradoEnDesc(Long viajeId);
}
