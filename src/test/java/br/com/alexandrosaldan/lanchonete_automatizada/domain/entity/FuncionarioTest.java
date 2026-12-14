package br.com.alexandrosaldan.lanchonete_automatizada.domain.entity;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FuncionarioTest {

    @Test
    void deveCriarFuncionarioAtivo() {
        // Arrange
        Funcionario funcionario = new Funcionario(
                "Joao",
                "joao",
                "hash-ficticio-para-teste",
                PerfilFuncionario.ATENDENTE
        );

        // Act
        Boolean ativo = funcionario.getAtivo();

        // Assert
        assertTrue(ativo);
        assertEquals("joao", funcionario.getLogin());
        assertEquals(PerfilFuncionario.ATENDENTE, funcionario.getPerfil());
    }

    @Test
    void deveDesativarFuncionario() {
        // Arrange
        Funcionario funcionario = new Funcionario(
                "Maria",
                "maria",
                "hash-ficticio-para-teste",
                PerfilFuncionario.GERENTE
        );

        // Act
        funcionario.desativar();

        // Assert
        assertFalse(funcionario.getAtivo());
    }
}
