package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.dto;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record FuncionarioRequest(

        @NotBlank(message = "Nome obrigatório.")
        @Size(max = 100)
        String nome,

        @NotBlank(message = "Login obrigatório.")
        @Size(max = 100)
        String login,

        @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
        @NotBlank(message = "Senha obrigatória.")
        @Size(min = 12, max = 72)
        String senha,

        @NotNull(message = "Perfil obrigatório.")
        PerfilFuncionario perfil

) {
    @Override
    public String toString() {
        return "FuncionarioRequest[dados protegidos]";
    }
}
