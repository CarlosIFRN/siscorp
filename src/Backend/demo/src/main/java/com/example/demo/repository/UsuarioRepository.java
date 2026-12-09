
package com.example.demo.repository;

import com.example.demo.model.Usuario;
import com.example.demo.model.TipoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    // Métodos da feature
    Optional<Usuario> findByEmailUsuarioIgnoreCase(String email);

    boolean existsByEmailUsuarioIgnoreCase(String email);

    boolean existsByEmailUsuarioIgnoreCaseAndIdUsuarioNot(
            String email,
            Integer ignorarId
    );

    List<Usuario> findByAtivo(boolean ativo);

    default boolean existsByEmail(String email, Integer ignorarId) {
        if (ignorarId == null) {
            return existsByEmailUsuarioIgnoreCase(email);
        }

        return existsByEmailUsuarioIgnoreCaseAndIdUsuarioNot(
                email,
                ignorarId
        );
    }

    // Métodos da develop
    List<Usuario> findAllByOrderByIdUsuarioAsc();

    boolean existsByEmailUsuario(String email);

    boolean existsByEmailUsuarioAndIdUsuarioNot(
            String email,
            Integer id
    );

    boolean existsByTipoUsuarioAndAtivoTrue(TipoUsuario tipoUsuario);

    long countByTipoUsuarioAndAtivoTrue(TipoUsuario tipoUsuario);

    Optional<Usuario> findByEmailUsuario(String email);
}
