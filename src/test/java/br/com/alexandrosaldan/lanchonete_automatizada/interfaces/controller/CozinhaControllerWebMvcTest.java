package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.controller;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.test.context.support.WithAnonymousUser;
import static org.mockito.Mockito.verifyNoInteractions;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config.SecurityConfig;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.CozinhaService;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.StatusPreparo;
import br.com.alexandrosaldan.lanchonete_automatizada.interfaces.dto.FilaCozinhaResponse;

@WebMvcTest(CozinhaController.class)
@Import(SecurityConfig.class)
@WithMockUser(username = "carlos", roles = "COZINHA")
class CozinhaControllerWebMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private CozinhaService cozinhaService;

	@Test
	void deveIniciarPreparoERetornar204() throws Exception {
		mockMvc.perform(patch("/cozinha/itens/1/iniciar").with(csrf())).andExpect(status().isNoContent());

		verify(cozinhaService).iniciarPreparo(1L);
	}

	@Test
	void deveMarcarPedidoComoProntoERetornar204() throws Exception {

		mockMvc.perform(patch("/cozinha/itens/1/pronto").with(csrf())).andExpect(status().isNoContent());

		verify(cozinhaService).marcarComoPronto(1L);
	}

	@Test
	void deveEntregarPedidoERetornar204() throws Exception {

		mockMvc.perform(patch("/cozinha/itens/1/entregar").with(csrf())).andExpect(status().isNoContent());

		verify(cozinhaService).marcarComoEntregue(1L);
	}

	@Test
	void deveConsultarFilaERetornar200() throws Exception {

		FilaCozinhaResponse pedido = new FilaCozinhaResponse(1L, "Hambúrguer", 2, "Sem cebola", StatusPreparo.RECEBIDO,
				LocalDateTime.of(2026, 10, 21, 8, 30));

		when(cozinhaService.consultarFila()).thenReturn(List.of(pedido));

		mockMvc.perform(get("/cozinha/fila")).andExpect(status().isOk()).andExpect(jsonPath("$[0].itemId").value(1))
				.andExpect(jsonPath("$[0].nomeProduto").value("Hambúrguer"))
				.andExpect(jsonPath("$[0].quantidade").value(2))
				.andExpect(jsonPath("$[0].observacao").value("Sem cebola"))
				.andExpect(jsonPath("$[0].statusPreparo").value("RECEBIDO"));

		verify(cozinhaService).consultarFila();
	}

	@Test
	void deveRetornarListaVaziaQuandoNaoExistiremPedidos() throws Exception {

		when(cozinhaService.consultarFila()).thenReturn(List.of());

		mockMvc.perform(get("/cozinha/fila")).andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());

		verify(cozinhaService).consultarFila();
	}

        @Test
        @WithMockUser(roles = "ATENDENTE")
        void deveBloquearAtendenteAoIniciarPreparo() throws Exception {
                mockMvc.perform(patch("/cozinha/itens/1/iniciar").with(csrf()))
                        .andExpect(status().isForbidden());

                verifyNoInteractions(cozinhaService);
        }

        @Test
        @WithMockUser(roles = "ATENDENTE")
        void deveBloquearAtendenteAoMarcarComoPronto() throws Exception {
                mockMvc.perform(patch("/cozinha/itens/1/pronto").with(csrf()))
                        .andExpect(status().isForbidden());

                verifyNoInteractions(cozinhaService);
        }

        @Test
        @WithMockUser(roles = "ATENDENTE")
        void deveBloquearAtendenteAoConsultarFila() throws Exception {
                mockMvc.perform(get("/cozinha/fila"))
                        .andExpect(status().isForbidden());

                verifyNoInteractions(cozinhaService);
        }

        @Test
        @WithMockUser(username = "maria", roles = "ATENDENTE")
        void devePermitirAtendenteEntregarPedido() throws Exception {
                mockMvc.perform(patch("/cozinha/itens/1/entregar").with(csrf()))
                        .andExpect(status().isNoContent());

                verify(cozinhaService).marcarComoEntregue(1L);
        }

        @Test
        @WithMockUser(username = "joao", roles = "GERENTE")
        void devePermitirGerenteConsultarFila() throws Exception {
                when(cozinhaService.consultarFila()).thenReturn(List.of());

                mockMvc.perform(get("/cozinha/fila"))
                        .andExpect(status().isOk());

                verify(cozinhaService).consultarFila();
        }

        @Test
        @WithMockUser(roles = "GERENTE")
        void devePermitirGerenteIniciarPreparo() throws Exception {
                mockMvc.perform(patch("/cozinha/itens/1/iniciar").with(csrf()))
                        .andExpect(status().isNoContent());

                verify(cozinhaService).iniciarPreparo(1L);
        }

        @Test
        @WithAnonymousUser
        void deveBloquearVisitanteAoConsultarFila() throws Exception {
                mockMvc.perform(get("/cozinha/fila"))
                        .andExpect(status().isUnauthorized());

                verifyNoInteractions(cozinhaService);
        }

        @Test
        @WithAnonymousUser
        void deveBloquearVisitanteAoEntregarPedido() throws Exception {
                mockMvc.perform(patch("/cozinha/itens/1/entregar").with(csrf()))
                        .andExpect(status().isUnauthorized());

                verifyNoInteractions(cozinhaService);
        }

        @Test
        void deveBloquearCozinheiroSemCsrf() throws Exception {
                mockMvc.perform(patch("/cozinha/itens/1/pronto"))
                        .andExpect(status().isForbidden());

                verifyNoInteractions(cozinhaService);
        }

}
