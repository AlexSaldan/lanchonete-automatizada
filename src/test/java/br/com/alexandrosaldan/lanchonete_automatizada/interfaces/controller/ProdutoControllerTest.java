package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.controller;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.ProdutoService;
import br.com.alexandrosaldan.lanchonete_automatizada.interfaces.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Produto;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.CategoriaProduto;
import java.math.BigDecimal;
import static org.mockito.ArgumentMatchers.any;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config.SecurityConfig;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProdutoController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class ProdutoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProdutoService produtoService;

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void deveRetornar400QuandoBeanValidationFalhar() throws Exception {
        String payloadInvalido = """
                {
                  "nome": "",
                  "descricao": "teste",
                  "categoria": "LANCHE",
                  "preco": 0,
                  "tempoPreparoMinutos": -1
                }
                """;

        mockMvc.perform(post("/produtos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloadInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Requisição Inválida"))
                .andExpect(jsonPath("$.message").value("Um ou mais campos estão inválidos"))
                .andExpect(jsonPath("$.messages", hasItem(containsString("nome:"))))
                .andExpect(jsonPath("$.messages", hasItem(containsString("preco:"))))
                .andExpect(jsonPath("$.messages", hasItem(containsString("tempoPreparoMinutos:"))));
    }

    @Test
    void deveRetornar401QuandoUsuarioNaoAutenticado() throws Exception {
        mockMvc.perform(post("/produtos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void deveRetornar403QuandoAtendenteCadastrarProduto() throws Exception {
        mockMvc.perform(post("/produtos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "carlos", roles = "COZINHA")
    void deveRetornar403QuandoCozinhaCadastrarProduto() throws Exception {
        mockMvc.perform(post("/produtos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void devePermitirConsultaPublicaDoCardapio() throws Exception {
        when(produtoService.listarDisponiveis())
                .thenReturn(java.util.List.of());

        mockMvc.perform(get("/produtos"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(produtoService).listarDisponiveis();
    }

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void devePermitirGerenteDesativarProduto() throws Exception {
        mockMvc.perform(patch("/produtos/1/disponivel").with(csrf()))
                .andExpect(status().isNoContent());

        verify(produtoService).desativarProduto(1L);
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void deveImpedirAtendenteDeDesativarProduto() throws Exception {
        mockMvc.perform(patch("/produtos/1/disponivel").with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(produtoService);
    }

    @Test
    void deveImpedirVisitanteDeDesativarProduto() throws Exception {
        mockMvc.perform(patch("/produtos/1/disponivel").with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(produtoService);
    }

    private Produto criarProdutoSimulado() {
        Produto produto = new Produto(
                "X-Bacon",
                "Hamburguer com bacon",
                CategoriaProduto.LANCHE,
                new BigDecimal("25.90"),
                15
        );
        produto.setId(1L);
        return produto;
    }

    @Test
    void devePermitirConsultaPublicaPorId() throws Exception {
        when(produtoService.buscarPorId(1L))
                .thenReturn(criarProdutoSimulado());

        mockMvc.perform(get("/produtos/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nome").value("X-Bacon"));

        verify(produtoService).buscarPorId(1L);
    }

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void devePermitirGerenteCadastrarProdutoValido() throws Exception {
        when(produtoService.criarProduto(any(Produto.class)))
                .thenReturn(criarProdutoSimulado());

        String payload = """
                {
                  "nome": "X-Bacon",
                  "descricao": "Hamburguer com bacon",
                  "categoria": "LANCHE",
                  "preco": 25.90,
                  "tempoPreparoMinutos": 15
                }
                """;

        mockMvc.perform(post("/produtos").with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/produtos/1"))
                .andExpect(jsonPath("$.nome").value("X-Bacon"));

        verify(produtoService).criarProduto(any(Produto.class));
    }

    @Test
    @WithMockUser(username = "carlos", roles = "COZINHA")
    void deveImpedirCozinhaDeDesativarProduto() throws Exception {
        mockMvc.perform(patch("/produtos/1/disponivel").with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(produtoService);
    }

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void deveImpedirDesativacaoSemCsrf() throws Exception {
        mockMvc.perform(patch("/produtos/1/disponivel"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(produtoService);
    }
}
