package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.dto;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.entity.Funcionario;
import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;

public record FuncionarioResponse(
        Long id,
        String nome,
        String login,
        PerfilFuncionario perfil,
        Boolean ativo
) {
    public static FuncionarioResponse fromEntity(Funcionario funcionario) {
        return new FuncionarioResponse(
                funcionario.getId(),
                funcionario.getNome(),
                funcionario.getLogin(),
                funcionario.getPerfil(),
                funcionario.getAtivo()
        );
    }
}
