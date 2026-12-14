package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.controller;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.FuncionarioUserDetailsService;
import br.com.alexandrosaldan.lanchonete_automatizada.application.service.ProdutoService;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.repository.FuncionarioRepository;
import br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProdutoController.class)
@Import({SecurityConfig.class, FuncionarioUserDetailsService.class})
class FuncionarioAutenticacaoTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private FuncionarioRepository funcionarioRepository;

    @MockitoBean
    private ProdutoService produtoService;

    private Funcionario criarFuncionario(String login, PerfilFuncionario perfil) {
        return new Funcionario(
                login,
                login,
                passwordEncoder.encode("Hamburguer123"),
                perfil
        );
    }

    @Test
    void deveAutenticarGerenteComSenhaCorreta() throws Exception {
        Funcionario joao = criarFuncionario("joao", PerfilFuncionario.GERENTE);

        when(funcionarioRepository.findByLogin("joao"))
                .thenReturn(Optional.of(joao));

        mockMvc.perform(patch("/produtos/1/disponivel")
                        .with(httpBasic("joao", "Hamburguer123"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        verify(funcionarioRepository).findByLogin("joao");
        verify(produtoService).desativarProduto(1L);
    }

    @Test
    void deveRejeitarSenhaIncorreta() throws Exception {
        Funcionario joao = criarFuncionario("joao", PerfilFuncionario.GERENTE);

        when(funcionarioRepository.findByLogin("joao"))
                .thenReturn(Optional.of(joao));

        mockMvc.perform(patch("/produtos/1/disponivel")
                        .with(httpBasic("joao", "SenhaErrada"))
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(funcionarioRepository).findByLogin("joao");
        verifyNoInteractions(produtoService);
    }

    @Test
    void deveRejeitarFuncionarioInexistente() throws Exception {
        when(funcionarioRepository.findByLogin("desconhecido"))
                .thenReturn(Optional.empty());

        mockMvc.perform(patch("/produtos/1/disponivel")
                        .with(httpBasic("desconhecido", "Hamburguer123"))
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(funcionarioRepository).findByLogin("desconhecido");
        verifyNoInteractions(produtoService);
    }

    @Test
    void deveRejeitarFuncionarioDesativado() throws Exception {
        Funcionario joao = criarFuncionario("joao", PerfilFuncionario.GERENTE);
        joao.desativar();

        when(funcionarioRepository.findByLogin("joao"))
                .thenReturn(Optional.of(joao));

        mockMvc.perform(patch("/produtos/1/disponivel")
                        .with(httpBasic("joao", "Hamburguer123"))
                        .with(csrf()))
                .andExpect(status().isUnauthorized());

        verify(funcionarioRepository).findByLogin("joao");
        verifyNoInteractions(produtoService);
    }

    @Test
    void deveImpedirCozinhaAutenticadaDeDesativarProduto() throws Exception {
        Funcionario carlos = criarFuncionario("carlos", PerfilFuncionario.COZINHA);

        when(funcionarioRepository.findByLogin("carlos"))
                .thenReturn(Optional.of(carlos));

        mockMvc.perform(patch("/produtos/1/disponivel")
                        .with(httpBasic("carlos", "Hamburguer123"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        verify(funcionarioRepository).findByLogin("carlos");
        verifyNoInteractions(produtoService);
    }
}
