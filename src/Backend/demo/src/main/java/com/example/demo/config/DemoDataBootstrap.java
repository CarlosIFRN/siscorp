package com.example.demo.config;

import com.example.demo.model.Empresa;
import com.example.demo.repository.EmpresaRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
public class DemoDataBootstrap implements ApplicationRunner {
    private static final String CNPJ = "99.999.999/0001-99";
    private final EmpresaRepository empresas;

    public DemoDataBootstrap(EmpresaRepository empresas) {
        this.empresas = empresas;
    }

    @Override
    public void run(ApplicationArguments args) {
        empresas.findByCnpj(CNPJ).orElseGet(() -> {
            Empresa nova = new Empresa();
            nova.setNomeEmpresa("Lava Jato CWOS Demo");
            nova.setCnpj(CNPJ);
            return empresas.save(nova);
        });
    }
}
