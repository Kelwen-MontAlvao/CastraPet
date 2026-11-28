package br.com.castrapet.repository;

import br.com.castrapet.domain.Perfil;
import br.com.castrapet.domain.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    Optional<Usuario> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByCpfHash(String cpfHash);

    boolean existsByPerfil(Perfil perfil);

    long countByPerfil(Perfil perfil);

    long countByPerfilAndAtivoTrue(Perfil perfil);

    List<Usuario> findAllByOrderByNomeAsc();

    List<Usuario> findByPerfilOrderByNomeAsc(Perfil perfil);
}
