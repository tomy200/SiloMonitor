package cl.duoc.silomonitor.silos.repository;

import cl.duoc.silomonitor.silos.model.Movimiento;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {

    List<Movimiento> findBySiloIdOrderByFechaDesc(String siloId);

    void deleteBySiloId(String siloId);
}
