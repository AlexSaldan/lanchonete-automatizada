package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.controller;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.FuncionarioService;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import br.com.alexandrosaldan.lanchonete_automatizada.infrastructure.config.SecurityConfig;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.http.MediaType;

import java.util.List;

import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(FuncionarioController.class)
@Import(SecurityConfig.class)
class FuncionarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FuncionarioService funcionarioService;

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void devePermitirCadastroSemExporSenha() throws Exception {

        Funcionario maria = new Funcionario(
                "Maria", "maria", "hash-simulado",
                PerfilFuncionario.ATENDENTE);

        when(funcionarioService.cadastrar(
                "Maria", "maria", "Hamburguer123",
                PerfilFuncionario.ATENDENTE))
                .thenReturn(maria);

        mockMvc.perform(post("/funcionarios")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                    "nome": "Maria",
                                    "login": "maria",
                                    "senha": "Hamburguer123",
                                    "perfil": "ATENDENTE"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.login").value("maria"))
                .andExpect(jsonPath("$.perfil").value("ATENDENTE"))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andExpect(jsonPath("$.senhaHash").doesNotExist());

        verify(funcionarioService).cadastrar(
                "Maria", "maria", "Hamburguer123",
                PerfilFuncionario.ATENDENTE);
    }

    @Test
    @WithMockUser(username = "maria", roles = "ATENDENTE")
    void deveImpedirAtendenteDeCadastrarFuncionario() throws Exception {

        mockMvc.perform(post("/funcionarios").with(csrf()))
                .andExpect(status().isForbidden());

        verifyNoInteractions(funcionarioService);
    }

    @Test
    @WithMockUser(username = "carlos", roles = "COZINHA")
    void deveImpedirCozinhaDeListarFuncionarios() throws Exception {

        mockMvc.perform(get("/funcionarios"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(funcionarioService);
    }

    @Test
    void deveBloquearVisitante() throws Exception {

        mockMvc.perform(get("/funcionarios"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(funcionarioService);
    }

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void devePermitirGerenteListarFuncionarios() throws Exception {

        when(funcionarioService.listarFuncionarios())
                .thenReturn(List.of());

        mockMvc.perform(get("/funcionarios"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray());

        verify(funcionarioService).listarFuncionarios();
    }

    @Test
    @WithMockUser(username = "joao", roles = "GERENTE")
    void deveBloquearCadastroSemCsrf() throws Exception {

        mockMvc.perform(post("/funcionarios"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(funcionarioService);
    }
}
