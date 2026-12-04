package cl.duoc.silomonitor.silos.repository;

import cl.duoc.silomonitor.silos.model.Silo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SiloRepository extends JpaRepository<Silo, String> {

    List<Silo> findAllByOrderByIdAsc();

    List<Silo> findByGranjaIdOrderByIdAsc(Integer granjaId);
}
