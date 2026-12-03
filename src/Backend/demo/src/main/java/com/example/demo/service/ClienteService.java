package com.example.demo.service;

import com.example.demo.model.Cliente;
import com.example.demo.model.Usuario;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.UsuarioRepository;
import jakarta.transaction.Transactional;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Profile("db")
@Service
@Transactional
@PreAuthorize("hasAnyRole('ADMIN', 'FUNCIONARIO')")
public class ClienteService {

    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;

    public ClienteService(
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.clienteRepository = clienteRepository;
        this.usuarioRepository = usuarioRepository;
    }

    private Usuario buscarUsuarioAutenticado() {
        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Usuário não autenticado."
            );
        }

        Usuario usuario = usuarioRepository
                .findByEmailUsuario(authentication.getName())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        "Usuário autenticado não encontrado."
                ));

        if (!usuario.isAtivo()) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Usuário inativo."
            );
        }

        if (usuario.getEmpresa() == null) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Usuário não está vinculado a uma empresa."
            );
        }

        return usuario;
    }

    private Integer buscarIdEmpresaDoUsuario() {
        return buscarUsuarioAutenticado()
                .getEmpresa()
                .getIdEmpresa();
    }

    public List<Cliente> listarTodos() {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        return clienteRepository
                .findAllByEmpresa_IdEmpresaOrderByIdClienteAsc(idEmpresa);
    }

    public Cliente buscarPorId(Integer id) {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        return clienteRepository
                .findByIdClienteAndEmpresa_IdEmpresa(id, idEmpresa)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado."
                ));
    }

    public Cliente cadastrar(Cliente cliente) {
        Usuario usuario = buscarUsuarioAutenticado();

        cliente.setEmpresa(usuario.getEmpresa());

        return clienteRepository.save(cliente);
    }

    public Cliente atualizar(Integer id, Cliente clienteAtualizado) {
        Cliente clienteExistente = buscarPorId(id);

        clienteExistente.setNomeCliente(clienteAtualizado.getNomeCliente());
        clienteExistente.setEmailCliente(clienteAtualizado.getEmailCliente());
        clienteExistente.setTelefoneCliente(clienteAtualizado.getTelefoneCliente());

        return clienteRepository.save(clienteExistente);
    }

    public void excluir(Integer id) {
        Cliente cliente = buscarPorId(id);

        clienteRepository.delete(cliente);
    }
}