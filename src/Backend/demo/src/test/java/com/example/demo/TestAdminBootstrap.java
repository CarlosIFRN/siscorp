package com.example.demo;

import com.example.demo.model.Empresa;
import com.example.demo.model.TipoUsuario;
import com.example.demo.model.Usuario;
import com.example.demo.repository.EmpresaRepository;
import com.example.demo.repository.UsuarioRepository;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.security.crypto.password.PasswordEncoder;

@TestConfiguration(proxyBeanMethods = false)
class TestAdminBootstrap {
    @Bean
    ApplicationRunner criarAdminDeTeste(
            UsuarioRepository usuarios,
            EmpresaRepository empresas,
            PasswordEncoder encoder,
            @Value("${cwos.bootstrap-admin.email}") String email,
            @Value("${cwos.bootstrap-admin.password}") String senha) {
        return args -> {
            if (usuarios.existsByTipoUsuarioAndAtivoTrue(TipoUsuario.Admin)) return;
            String normalizado = email.trim().toLowerCase(Locale.ROOT);
            Empresa empresa = empresas.findAll().stream().findFirst().orElseGet(() -> {
                Empresa nova = new Empresa();
                nova.setNomeEmpresa("Empresa de Teste CWOS");
                nova.setCnpj("00000000000000");
                return empresas.saveAndFlush(nova);
            });
            Usuario admin = new Usuario();
            admin.setNomeUsuario("Administrador de Teste");
            admin.setEmailUsuario(normalizado);
            admin.setSenhaHash(encoder.encode(senha));
            admin.setTelefone("00000000000");
            admin.setTipoUsuario(TipoUsuario.Admin);
            admin.setEmpresa(empresa);
            usuarios.saveAndFlush(admin);
        };
    }
}
