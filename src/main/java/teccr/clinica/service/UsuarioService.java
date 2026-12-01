package teccr.clinica.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import teccr.clinica.data.Usuario;
import teccr.clinica.repository.UsuarioRepository;

import java.util.List;
import java.util.Optional;

@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> autenticar(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            return Optional.empty();
        }
        return usuarioRepository.findByUsernameIgnoreCase(username.trim())
                .filter(usuario -> passwordEncoder.matches(password, usuario.getPassword()));
    }

    @Transactional(readOnly = true)
    public boolean existeUsername(String username) {
        return username != null && usuarioRepository.existsByUsernameIgnoreCase(username.trim());
    }

    @Transactional
    public Usuario registrar(String username, String password, String nombre, String email, Usuario.Tipo tipo) {
        if (username == null || username.isBlank() || username.trim().length() < 3) {
            throw new IllegalArgumentException("El usuario debe tener al menos 3 caracteres.");
        }
        if (password == null || password.isBlank() || password.length() < 4) {
            throw new IllegalArgumentException("La contraseña debe tener al menos 4 caracteres.");
        }
        if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio.");
        }
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("El correo es obligatorio.");
        }
        if (tipo == null) {
            throw new IllegalArgumentException("Debe indicar el perfil del usuario.");
        }
        if (existeUsername(username)) {
            throw new IllegalArgumentException("Ese nombre de usuario ya está en uso.");
        }

        Usuario usuario = new Usuario(null, username.trim(), passwordEncoder.encode(password),
                nombre.trim(), email.trim(), tipo);
        try {
            return usuarioRepository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException e) {
            throw new IllegalArgumentException("Ese nombre de usuario ya está en uso.", e);
        }
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarPacientes() {
        return usuarioRepository.findAllByTipoOrderByNombreAsc(Usuario.Tipo.PACIENTE);
    }

    @Transactional(readOnly = true)
    public Optional<Usuario> buscarPorId(Long id) {
        return usuarioRepository.findById(id);
    }

}
