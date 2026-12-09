package com.example.demo.repository;

import com.example.demo.model.Veiculo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface VeiculoRepository extends JpaRepository<Veiculo, Integer> {

    List<Veiculo> findAllByCliente_Empresa_IdEmpresaOrderByIdVeiculoAsc(
            Integer idEmpresa
    );

    Optional<Veiculo> findByIdVeiculoAndCliente_Empresa_IdEmpresa(
            Integer idVeiculo,
            Integer idEmpresa
    );

    boolean existsByPlaca(String placa);

    boolean existsByPlacaAndIdVeiculoNot(String placa, Integer idVeiculo);
}