package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.controller;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.PagamentoService;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Subcomanda;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.StatusPagamento;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.exception.SubcomandaNaoEncontradaException;
import br.com.alexandrosaldan.lanchonete_automatizada.interfaces.exception.GlobalExceptionHandler;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config.SecurityConfig;
import org.springframework.security.test.context.support.WithMockUser;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import org.springframework.security.test.context.support.WithAnonymousUser;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(PagamentoController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
@WithMockUser(username = "joao", roles = "GERENTE")
class PagamentoControllerWebMvcTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PagamentoService pagamentoService;

    @Test
    @DisplayName("Deve consultar pagamento existente com HTTP 200")
    void deveConsultarPagamentoComSucesso() throws Exception {
        Subcomanda subcomanda = criarSubcomanda(StatusPagamento.PENDENTE);

        when(pagamentoService.consultarSubcomanda(1L))
                .thenReturn(subcomanda);

        mockMvc.perform(get("/pagamentos/subcomandas/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subcomandaId").value(1))
                .andExpect(jsonPath("$.nomeCliente").value("João"))
                .andExpect(jsonPath("$.valorTotal").value(45.80))
                .andExpect(jsonPath("$.statusPagamento").value("PENDENTE"))
                .andExpect(jsonPath("$.cpfCliente").doesNotExist());
    }

    @Test
    @DisplayName("Deve iniciar pagamento com HTTP 200")
    void deveIniciarPagamentoComSucesso() throws Exception {
        Subcomanda subcomanda = criarSubcomanda(StatusPagamento.PROCESSANDO);

        when(pagamentoService.iniciarPagamento(1L))
                .thenReturn(subcomanda);

        mockMvc.perform(patch("/pagamentos/subcomandas/1/iniciar").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subcomandaId").value(1))
                .andExpect(jsonPath("$.valorTotal").value(45.80))
                .andExpect(jsonPath("$.statusPagamento").value("PROCESSANDO"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 404 quando subcomanda não existir")
    void deveRetornar404QuandoSubcomandaNaoExistir() throws Exception {
        when(pagamentoService.consultarSubcomanda(999L))
                .thenThrow(new SubcomandaNaoEncontradaException(
                        "Subcomanda não encontrada: 999"
                ));

        mockMvc.perform(get("/pagamentos/subcomandas/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Subcomanda Não Encontrada"))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }
    @Test
    @DisplayName("Deve bloquear rota sem autorizacao explicita com HTTP 403")
    void deveBloquearRotaSemAutorizacaoExplicita() throws Exception {
        mockMvc.perform(get("/rota-inexistente"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @DisplayName("Deve retornar HTTP 409 quando pagamento estiver em estado inválido")
    void deveRetornar409QuandoPagamentoEstiverEmEstadoInvalido() throws Exception {
        when(pagamentoService.iniciarPagamento(1L))
                .thenThrow(new IllegalStateException(
                        "Somente subcomandas pendentes podem iniciar pagamento."
                ));

        mockMvc.perform(patch("/pagamentos/subcomandas/1/iniciar").with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito de Regra de Negócio"))
                .andExpect(jsonPath("$.message").value(
                        "Somente subcomandas pendentes podem iniciar pagamento."
                ));
    }

    @Test
    @DisplayName("Deve confirmar pagamento com HTTP 200")
    void deveConfirmarPagamentoComSucesso() throws Exception {
        Subcomanda subcomanda = criarSubcomanda(StatusPagamento.PAGO);

        when(pagamentoService.confirmarPagamento(1L))
                .thenReturn(subcomanda);

        mockMvc.perform(patch("/pagamentos/subcomandas/1/confirmar").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subcomandaId").value(1))
                .andExpect(jsonPath("$.valorTotal").value(45.80))
                .andExpect(jsonPath("$.statusPagamento").value("PAGO"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 409 ao confirmar pagamento em estado inválido")
    void deveRetornar409AoConfirmarPagamentoEmEstadoInvalido() throws Exception {
        when(pagamentoService.confirmarPagamento(1L))
                .thenThrow(new IllegalStateException(
                        "Somente pagamentos em processamento podem ser confirmados."
                ));

        mockMvc.perform(patch("/pagamentos/subcomandas/1/confirmar").with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflito de Regra de Negócio"))
                .andExpect(jsonPath("$.message").value(
                        "Somente pagamentos em processamento podem ser confirmados."
                ));
    }

    @Test
    @DisplayName("Deve retornar HTTP 404 ao iniciar pagamento de subcomanda inexistente")
    void deveRetornar404AoIniciarPagamentoDeSubcomandaInexistente() throws Exception {
        when(pagamentoService.iniciarPagamento(999L))
                .thenThrow(new SubcomandaNaoEncontradaException(
                        "Subcomanda não encontrada: 999"
                ));

        mockMvc.perform(patch("/pagamentos/subcomandas/999/iniciar").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Subcomanda Não Encontrada"))
                .andExpect(jsonPath("$.message").value("Subcomanda não encontrada: 999"));
    }

    @Test
    @DisplayName("Deve retornar HTTP 404 ao confirmar pagamento de subcomanda inexistente")
    void deveRetornar404AoConfirmarPagamentoDeSubcomandaInexistente() throws Exception {
        when(pagamentoService.confirmarPagamento(999L))
                .thenThrow(new SubcomandaNaoEncontradaException(
                        "Subcomanda não encontrada: 999"
                ));

        mockMvc.perform(patch("/pagamentos/subcomandas/999/confirmar").with(csrf()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Subcomanda Não Encontrada"))
                .andExpect(jsonPath("$.message").value("Subcomanda não encontrada: 999"));
    }
    @Test
    @DisplayName("Deve retornar HTTP 409 ao iniciar pagamento sem valor")
    void deveRetornar409AoIniciarPagamentoSemValor() throws Exception {

        when(pagamentoService.iniciarPagamento(1L))
                .thenThrow(new IllegalStateException(
                        "Não é possível pagar uma subcomanda sem valor."
                ));

        mockMvc.perform(patch("/pagamentos/subcomandas/1/iniciar").with(csrf()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error")
                        .value("Conflito de Regra de Negócio"))
                .andExpect(jsonPath("$.message")
                        .value("Não é possível pagar uma subcomanda sem valor."));
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void devePermitirAtendenteConsultarPagamento() throws Exception {
        when(pagamentoService.consultarSubcomanda(1L))
                .thenReturn(criarSubcomanda(StatusPagamento.PENDENTE));

        mockMvc.perform(get("/pagamentos/subcomandas/1"))
                .andExpect(status().isOk());

        verify(pagamentoService).consultarSubcomanda(1L);
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void devePermitirAtendenteIniciarPagamento() throws Exception {
        when(pagamentoService.iniciarPagamento(1L))
                .thenReturn(criarSubcomanda(StatusPagamento.PROCESSANDO));

        mockMvc.perform(patch("/pagamentos/subcomandas/1/iniciar").with(csrf()))
                .andExpect(status().isOk());

        verify(pagamentoService).iniciarPagamento(1L);
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void deveBloquearAtendenteConfirmarPagamento() throws Exception {
        mockMvc.perform(patch("/pagamentos/subcomandas/1/confirmar").with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithMockUser(username = "carlos", roles = "COZINHA")
    void deveBloquearCozinhaConsultarPagamento() throws Exception {
        mockMvc.perform(get("/pagamentos/subcomandas/1"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithMockUser(username = "carlos", roles = "COZINHA")
    void deveBloquearCozinhaIniciarPagamento() throws Exception {
        mockMvc.perform(patch("/pagamentos/subcomandas/1/iniciar").with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithMockUser(username = "carlos", roles = "COZINHA")
    void deveBloquearCozinhaConfirmarPagamento() throws Exception {
        mockMvc.perform(patch("/pagamentos/subcomandas/1/confirmar").with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithAnonymousUser
    void deveBloquearVisitanteConsultarPagamento() throws Exception {
        mockMvc.perform(get("/pagamentos/subcomandas/1"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithAnonymousUser
    void deveBloquearVisitanteIniciarPagamento() throws Exception {
        mockMvc.perform(patch("/pagamentos/subcomandas/1/iniciar").with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithAnonymousUser
    void deveBloquearVisitanteConfirmarPagamento() throws Exception {
        mockMvc.perform(patch("/pagamentos/subcomandas/1/confirmar").with(csrf()))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    void deveBloquearGerenteConfirmarPagamentoSemCsrf() throws Exception {
        mockMvc.perform(patch("/pagamentos/subcomandas/1/confirmar"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    void deveBloquearAcessoDiretoRotaError() throws Exception {
        mockMvc.perform(get("/error"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithAnonymousUser
    void deveBloquearVisitanteNaRotaError() throws Exception {
        mockMvc.perform(get("/error"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    void devePermitirDespachoInternoDeErro() throws Exception {
        mockMvc.perform(get("/rota-inexistente").with(request -> {
                    request.setDispatcherType(jakarta.servlet.DispatcherType.ERROR);
                    return request;
                }))
                .andExpect(status().isNotFound());

        verifyNoInteractions(pagamentoService);
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void deveBloquearAtendenteEmRotaSemAutorizacao() throws Exception {
        mockMvc.perform(get("/rota-inexistente"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(pagamentoService);
    }

    private Subcomanda criarSubcomanda(StatusPagamento status) {
        Subcomanda subcomanda = new Subcomanda("João", null);
        subcomanda.setId(1L);
        subcomanda.setValorTotal(new BigDecimal("45.80"));
        subcomanda.setStatusPagamento(status);

        return subcomanda;
    }
}
