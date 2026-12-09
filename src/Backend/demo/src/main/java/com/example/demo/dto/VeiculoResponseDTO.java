package com.example.demo.dto;

import com.example.demo.model.TipoVeiculo;
import com.example.demo.model.Veiculo;

public record VeiculoResponseDTO(
        Integer idVeiculo,
        String placa,
        String marca,
        String modelo,
        Integer ano,
        String cor,
        TipoVeiculo tipoVeiculo,
        String observacoes,
        Boolean ativo,
        Integer idCliente,
        String nomeCliente
) {

    public static VeiculoResponseDTO de(Veiculo veiculo) {
        return new VeiculoResponseDTO(
                veiculo.getIdVeiculo(),
                veiculo.getPlaca(),
                veiculo.getMarca(),
                veiculo.getModelo(),
                veiculo.getAno(),
                veiculo.getCor(),
                veiculo.getTipoVeiculo(),
                veiculo.getObservacoes(),
                veiculo.getAtivo(),
                veiculo.getCliente().getIdCliente(),
                veiculo.getCliente().getNomeCliente()
        );
    }
}