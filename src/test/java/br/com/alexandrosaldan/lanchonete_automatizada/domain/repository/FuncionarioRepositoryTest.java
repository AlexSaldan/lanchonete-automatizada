package br.com.alexandrosaldan.lanchonete_automatizada.domain.repository;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class FuncionarioRepositoryTest {

    @Autowired
    private FuncionarioRepository funcionarioRepository;

    @Test
    void deveBuscarFuncionarioPeloLogin() {
        // Arrange
        Funcionario funcionario = new Funcionario(
                "Joao",
                "joao",
                "hash-ficticio-para-teste",
                PerfilFuncionario.ATENDENTE
        );

        funcionarioRepository.saveAndFlush(funcionario);

        // Act
        Optional<Funcionario> resultado =
                funcionarioRepository.findByLogin("joao");

        // Assert
        assertTrue(resultado.isPresent());
        assertEquals("Joao", resultado.orElseThrow().getNome());
        assertEquals(PerfilFuncionario.ATENDENTE,
                resultado.orElseThrow().getPerfil());
    }

    @Test
    void deveRetornarVazioQuandoLoginNaoExiste() {
        // Act
        Optional<Funcionario> resultado =
                funcionarioRepository.findByLogin("inexistente");

        // Assert
        assertTrue(resultado.isEmpty());
    }

    @Test
    void deveIdentificarLoginJaCadastrado() {
        // Arrange
        Funcionario funcionario = new Funcionario(
                "Maria",
                "maria",
                "hash-ficticio-para-teste",
                PerfilFuncionario.GERENTE
        );

        funcionarioRepository.saveAndFlush(funcionario);

        // Act
        boolean existe = funcionarioRepository.existsByLogin("maria");

        // Assert
        assertTrue(existe);
    }
}
