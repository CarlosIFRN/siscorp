package com.example.demo.service;

import com.example.demo.dto.VeiculoRequestDTO;
import com.example.demo.dto.VeiculoResponseDTO;
import com.example.demo.model.Cliente;
import com.example.demo.model.Usuario;
import com.example.demo.model.Veiculo;
import com.example.demo.repository.ClienteRepository;
import com.example.demo.repository.UsuarioRepository;
import com.example.demo.repository.VeiculoRepository;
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
public class VeiculoService {

    private final VeiculoRepository veiculoRepository;
    private final ClienteRepository clienteRepository;
    private final UsuarioRepository usuarioRepository;

    public VeiculoService(
            VeiculoRepository veiculoRepository,
            ClienteRepository clienteRepository,
            UsuarioRepository usuarioRepository
    ) {
        this.veiculoRepository = veiculoRepository;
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

        String email = authentication.getName();

        Usuario usuario = usuarioRepository.findByEmailUsuario(email)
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

    private Cliente buscarClienteDaEmpresa(Integer idCliente, Integer idEmpresa) {
        Cliente cliente = clienteRepository.findById(idCliente)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Cliente não encontrado."
                ));

        if (cliente.getEmpresa() == null
                || !cliente.getEmpresa().getIdEmpresa().equals(idEmpresa)) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "O cliente informado não pertence à sua empresa."
            );
        }

        return cliente;
    }

    private Veiculo buscarVeiculoDaEmpresa(Integer idVeiculo, Integer idEmpresa) {
        return veiculoRepository
                .findByIdVeiculoAndCliente_Empresa_IdEmpresa(idVeiculo, idEmpresa)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Veículo não encontrado nesta empresa."
                ));
    }

    public List<VeiculoResponseDTO> listarTodos() {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        return veiculoRepository
                .findAllByCliente_Empresa_IdEmpresaOrderByIdVeiculoAsc(idEmpresa)
                .stream()
                .map(VeiculoResponseDTO::de)
                .toList();
    }

    public VeiculoResponseDTO buscarPorId(Integer idVeiculo) {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        Veiculo veiculo = buscarVeiculoDaEmpresa(idVeiculo, idEmpresa);

        return VeiculoResponseDTO.de(veiculo);
    }

    public VeiculoResponseDTO cadastrar(VeiculoRequestDTO dto) {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        Cliente cliente = buscarClienteDaEmpresa(dto.idCliente(), idEmpresa);

        if (veiculoRepository.existsByPlaca(dto.placa())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe um veículo cadastrado com esta placa."
            );
        }

        Veiculo veiculo = dto.toEntity();
        veiculo.setCliente(cliente);

        Veiculo salvo = veiculoRepository.save(veiculo);

        return VeiculoResponseDTO.de(salvo);
    }

    public VeiculoResponseDTO atualizar(Integer idVeiculo, VeiculoRequestDTO dto) {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        Veiculo veiculo = buscarVeiculoDaEmpresa(idVeiculo, idEmpresa);

        Cliente cliente = buscarClienteDaEmpresa(dto.idCliente(), idEmpresa);

        if (veiculoRepository.existsByPlacaAndIdVeiculoNot(
                dto.placa(),
                idVeiculo
        )) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Já existe outro veículo cadastrado com esta placa."
            );
        }

        veiculo.setPlaca(dto.placa());
        veiculo.setMarca(dto.marca());
        veiculo.setModelo(dto.modelo());
        veiculo.setAno(dto.ano());
        veiculo.setCor(dto.cor());
        veiculo.setTipoVeiculo(dto.tipoVeiculo());
        veiculo.setObservacoes(dto.observacoes());
        veiculo.setCliente(cliente);

        Veiculo atualizado = veiculoRepository.save(veiculo);

        return VeiculoResponseDTO.de(atualizado);
    }

    public void excluir(Integer idVeiculo) {
        Integer idEmpresa = buscarIdEmpresaDoUsuario();

        Veiculo veiculo = buscarVeiculoDaEmpresa(idVeiculo, idEmpresa);

        veiculo.setAtivo(false);

        veiculoRepository.save(veiculo);
    }
}