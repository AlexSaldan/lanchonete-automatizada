package br.com.alexandrosaldan.lanchonete_automatizada.domain.entity;

import br.com.alexandrosaldan.lanchonete_automatizada.domain.enums.PerfilFuncionario;
import jakarta.persistence.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "funcionarios")
public class Funcionario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, length = 100)
    private String nome;

    @NotBlank
    @Column(nullable = false, unique = true, length = 100)
    private String login;

    @NotBlank
    @Column(name = "senha_hash", nullable = false, length = 255)
    private String senhaHash;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PerfilFuncionario perfil;

    @Column(nullable = false)
    private Boolean ativo = true;

    protected Funcionario() {
    }

    public Funcionario(String nome, String login, String senhaHash,
                       PerfilFuncionario perfil) {
        this.nome = nome;
        this.login = login;
        this.senhaHash = senhaHash;
        this.perfil = perfil;
        this.ativo = true;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getLogin() {
        return login;
    }

    @JsonIgnore
    public String getSenhaHash() {
        return senhaHash;
    }

    public PerfilFuncionario getPerfil() {
        return perfil;
    }

    public Boolean getAtivo() {
        return ativo;
    }

    public void desativar() {
        this.ativo = false;
    }
}
