package cl.duoc.silomonitor.silos.repository;

import cl.duoc.silomonitor.silos.model.Alerta;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertaRepository extends JpaRepository<Alerta, Long> {

    List<Alerta> findAllByOrderByFechaDesc();

    List<Alerta> findByAtendidaFalseOrderByFechaDesc();

    List<Alerta> findBySiloIdAndAtendidaFalse(String siloId);

    void deleteBySiloId(String siloId);
}
