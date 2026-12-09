package com.example.demo.repository;

import com.example.demo.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClienteRepository extends JpaRepository<Cliente, Integer> {

    List<Cliente> findAllByEmpresa_IdEmpresaOrderByIdClienteAsc(Integer idEmpresa);

    Optional<Cliente> findByIdClienteAndEmpresa_IdEmpresa(
            Integer idCliente,
            Integer idEmpresa
    );
}