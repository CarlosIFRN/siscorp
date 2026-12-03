package com.example.demo.controller;

import com.example.demo.dto.VeiculoRequestDTO;
import com.example.demo.dto.VeiculoResponseDTO;
import com.example.demo.service.VeiculoService;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Profile("db")
@RestController
@RequestMapping("/api/veiculos")
public class VeiculoController {

    private final VeiculoService veiculoService;

    public VeiculoController(VeiculoService veiculoService) {
        this.veiculoService = veiculoService;
    }

    @GetMapping
    public List<VeiculoResponseDTO> listarTodos() {
        return veiculoService.listarTodos();
    }

    @GetMapping("/{id}")
    public VeiculoResponseDTO buscarPorId(@PathVariable Integer id) {
        return veiculoService.buscarPorId(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VeiculoResponseDTO cadastrar(
            @Valid @RequestBody VeiculoRequestDTO dto
    ) {
        return veiculoService.cadastrar(dto);
    }

    @PutMapping("/{id}")
    public VeiculoResponseDTO atualizar(
            @PathVariable Integer id,
            @Valid @RequestBody VeiculoRequestDTO dto
    ) {
        return veiculoService.atualizar(id, dto);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Integer id) {
        veiculoService.excluir(id);
    }
}