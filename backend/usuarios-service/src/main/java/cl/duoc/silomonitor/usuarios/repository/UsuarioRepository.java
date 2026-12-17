package cl.duoc.silomonitor.usuarios.repository;

import cl.duoc.silomonitor.usuarios.model.Rol;
import cl.duoc.silomonitor.usuarios.model.Usuario;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {

    List<Usuario> findAllByOrderByNombreAsc();

    List<Usuario> findByRolOrderByNombreAsc(Rol rol);
}
