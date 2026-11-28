package br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.FuncionarioService;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;

@Configuration
@Profile("bootstrap-gerente")
public class FuncionarioBootstrapConfig {

    private static final Logger log =
            LoggerFactory.getLogger(FuncionarioBootstrapConfig.class);

    @Bean
    ApplicationRunner cadastrarGerenteInicial(
            FuncionarioRepository funcionarioRepository,
            FuncionarioService funcionarioService,
            Environment environment) {

        return args -> {

            if (funcionarioRepository.existsByPerfil(PerfilFuncionario.GERENTE)) {
                log.info("Gerente já cadastrado. Bootstrap ignorado.");
                return;
            }

            String nome = environment.getProperty("BOOTSTRAP_GERENTE_NOME");
            String login = environment.getProperty("BOOTSTRAP_GERENTE_LOGIN");
            String senha = environment.getProperty("BOOTSTRAP_GERENTE_SENHA");

            if (nome == null || nome.isBlank()
                    || login == null || login.isBlank()
                    || senha == null || senha.isBlank()) {

                throw new IllegalStateException(
                        "Credenciais obrigatórias para inicialização do gerente.");
            }

            funcionarioService.cadastrar(
                    nome, login, senha, PerfilFuncionario.GERENTE);

            log.info("Gerente inicial cadastrado com sucesso.");
        };
    }
}
