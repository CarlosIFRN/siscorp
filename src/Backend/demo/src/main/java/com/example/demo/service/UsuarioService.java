
package com.example.demo.service;

import com.example.demo.dto.UsuarioRequestDTO;
import com.example.demo.dto.UsuarioResponseDTO;
import com.example.demo.model.TipoUsuario;
import com.example.demo.model.Usuario;
import com.example.demo.repository.EmpresaRepository;
import com.example.demo.repository.SessaoRepository;
import com.example.demo.repository.UsuarioRepository;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@PreAuthorize("hasRole('ADMIN')")
public class UsuarioService {

    private final UsuarioRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final SessaoRepository sessoes;
    private final EmpresaRepository empresas;

    public UsuarioService(
            UsuarioRepository repository,
            PasswordEncoder passwordEncoder,
            SessaoRepository sessoes,
            EmpresaRepository empresas) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.sessoes = sessoes;
        this.empresas = empresas;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponseDTO> listar(Boolean ativo) {

        List<Usuario> usuarios = ativo == null
                ? repository.findAllByOrderByIdUsuarioAsc()
                : repository.findByAtivo(ativo);

        return usuarios.stream()
                .map(UsuarioResponseDTO::de)
                .toList();
    }

    @Transactional(readOnly = true)
    public UsuarioResponseDTO buscar(Integer id) {
        return UsuarioResponseDTO.de(encontrar(id));
    }

    public synchronized UsuarioResponseDTO criar(UsuarioRequestDTO request) {

        String email = normalizarEmail(request.email());
        validarEmailUnico(email, null);

        Usuario usuario = new Usuario();
        usuario.setNomeUsuario(request.nome().trim());
        usuario.setEmailUsuario(email);
        usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
        usuario.setTelefone(request.telefone().trim());

        usuario.setTipoUsuario(
                request.tipoUsuario() == null
                        ? TipoUsuario.FUNCIONARIO
                        : request.tipoUsuario()
        );

        usuario.setEmpresa(empresas.findById(request.idEmpresa())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Empresa não encontrada"
                )));

        return UsuarioResponseDTO.de(salvar(usuario));
    }

    public synchronized UsuarioResponseDTO atualizar(
            Integer id,
            UsuarioRequestDTO request) {

        Usuario usuario = encontrar(id);

        if (request.tipoUsuario() != null
                && request.tipoUsuario() != TipoUsuario.ADMIN) {
            protegerUltimoAdmin(usuario);
        }

        String email = normalizarEmail(request.email());
        validarEmailUnico(email, id);

        usuario.setNomeUsuario(request.nome().trim());
        usuario.setEmailUsuario(email);
        usuario.setTelefone(request.telefone().trim());

        if (request.tipoUsuario() != null) {
            usuario.setTipoUsuario(request.tipoUsuario());
        }

        if (request.idEmpresa() != null) {
            usuario.setEmpresa(empresas.findById(request.idEmpresa())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Empresa não encontrada"
                    )));
        }

        if (request.senha() != null && !request.senha().isBlank()) {
            usuario.setSenhaHash(passwordEncoder.encode(request.senha()));
            sessoes.revogarPorUsuario(id, Instant.now());
        }

        return UsuarioResponseDTO.de(salvar(usuario));
    }

    public synchronized void desativar(Integer id) {

        Usuario usuario = encontrar(id);
        protegerUltimoAdmin(usuario);

        usuario.setAtivo(false);
        sessoes.revogarPorUsuario(id, Instant.now());

        salvar(usuario);
    }

    public synchronized UsuarioResponseDTO reativar(Integer id) {

        Usuario usuario = encontrar(id);

        usuario.setAtivo(true);

        return UsuarioResponseDTO.de(salvar(usuario));
    }

    private void protegerUltimoAdmin(Usuario usuario) {

        if (usuario.isAtivo()
                && usuario.getTipoUsuario() == TipoUsuario.ADMIN
                && repository.countByTipoUsuarioAndAtivoTrue(TipoUsuario.ADMIN) <= 1) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Não é possível remover o último administrador ativo"
            );
        }
    }

    private Usuario encontrar(Integer id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Usuário não encontrado"
                ));
    }

    private void validarEmailUnico(String email, Integer ignorarId) {

        boolean existente = ignorarId == null
                ? repository.existsByEmailUsuarioIgnoreCase(email)
                : repository.existsByEmailUsuarioIgnoreCaseAndIdUsuarioNot(
                email,
                ignorarId
        );

        if (existente) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "E-mail já cadastrado"
            );
        }
    }

    private Usuario salvar(Usuario usuario) {
        try {
            return repository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "E-mail já cadastrado",
                    ex
            );
        }
    }

    private String normalizarEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
