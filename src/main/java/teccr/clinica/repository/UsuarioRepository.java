package teccr.clinica.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import teccr.clinica.data.Usuario;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    Optional<Usuario> findByUsernameIgnoreCase(String username);

    boolean existsByUsernameIgnoreCase(String username);

    List<Usuario> findAllByTipoOrderByNombreAsc(Usuario.Tipo tipo);
}
