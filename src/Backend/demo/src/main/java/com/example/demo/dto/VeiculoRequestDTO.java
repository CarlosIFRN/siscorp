package com.example.demo.dto;

import com.example.demo.model.TipoVeiculo;
import com.example.demo.model.Veiculo;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record VeiculoRequestDTO(

        @NotBlank
        String placa,

        @NotBlank
        String marca,

        @NotBlank
        String modelo,

        @Min(1886)
        Integer ano,

        String cor,

        @NotNull
        TipoVeiculo tipoVeiculo,

        String observacoes,

        @NotNull
        Integer idCliente

) {

    public Veiculo toEntity() {
        Veiculo veiculo = new Veiculo();

        veiculo.setPlaca(placa);
        veiculo.setMarca(marca);
        veiculo.setModelo(modelo);
        veiculo.setAno(ano);
        veiculo.setCor(cor);
        veiculo.setTipoVeiculo(tipoVeiculo);
        veiculo.setObservacoes(observacoes);

        return veiculo;
    }
}