package br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.FuncionarioService;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.mock.env.MockEnvironment;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FuncionarioBootstrapConfigTest {

    @Mock
    private FuncionarioRepository funcionarioRepository;

    @Mock
    private FuncionarioService funcionarioService;

    private final FuncionarioBootstrapConfig config =
            new FuncionarioBootstrapConfig();

    @Test
    void deveCadastrarPrimeiroGerente() throws Exception {

        MockEnvironment ambiente = new MockEnvironment()
                .withProperty("BOOTSTRAP_GERENTE_NOME", "Joao")
                .withProperty("BOOTSTRAP_GERENTE_LOGIN", "joao")
                .withProperty("BOOTSTRAP_GERENTE_SENHA", "Hamburguer123");

        when(funcionarioRepository.existsByPerfil(PerfilFuncionario.GERENTE))
                .thenReturn(false);

        config.cadastrarGerenteInicial(
                funcionarioRepository, funcionarioService, ambiente)
                .run(new DefaultApplicationArguments());

        verify(funcionarioService).cadastrar(
                "Joao", "joao", "Hamburguer123",
                PerfilFuncionario.GERENTE);
    }

    @Test
    void deveIgnorarBootstrapQuandoGerenteJaExiste() throws Exception {

        when(funcionarioRepository.existsByPerfil(PerfilFuncionario.GERENTE))
                .thenReturn(true);

        config.cadastrarGerenteInicial(
                funcionarioRepository, funcionarioService,
                new MockEnvironment())
                .run(new DefaultApplicationArguments());

        verifyNoInteractions(funcionarioService);
    }

    @Test
    void deveRejeitarBootstrapSemCredenciais() {

        when(funcionarioRepository.existsByPerfil(PerfilFuncionario.GERENTE))
                .thenReturn(false);

        var runner = config.cadastrarGerenteInicial(
                funcionarioRepository, funcionarioService,
                new MockEnvironment());

        assertThrows(IllegalStateException.class,
                () -> runner.run(new DefaultApplicationArguments()));

        verifyNoInteractions(funcionarioService);
    }
}
