package br.com.alexandrosaldan.lanchonete_automatizada.interfaces.controller;

import br.com.alexandrosaldan.lanchonete_automatizada.application.service.FuncionarioService;
import br.com.alexandrosaldan.lanchonete_automatizada.interfaces.dto.FuncionarioRequest;
import br.com.alexandrosaldan.lanchonete_automatizada.interfaces.dto.FuncionarioResponse;

import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@SecurityRequirement(name = "basicAuth")
@RestController
@RequestMapping("/funcionarios")
public class FuncionarioController {

    private final FuncionarioService funcionarioService;

    public FuncionarioController(FuncionarioService funcionarioService) {
        this.funcionarioService = funcionarioService;
    }

    @ApiResponse(
            responseCode = "201",
            description = "Funcionário cadastrado com sucesso.",
            useReturnTypeSchema = true
    )
    @PostMapping
    public ResponseEntity<FuncionarioResponse> cadastrar(
            @Valid @RequestBody FuncionarioRequest request) {

        var funcionario = funcionarioService.cadastrar(
                request.nome(),
                request.login(),
                request.senha(),
                request.perfil()
        );

        var response = FuncionarioResponse.fromEntity(funcionario);

        return ResponseEntity
                .created(URI.create("/funcionarios/" + response.id()))
                .body(response);
    }

    @GetMapping
    public ResponseEntity<List<FuncionarioResponse>> listar() {
        var funcionarios = funcionarioService.listarFuncionarios()
                .stream()
                .map(FuncionarioResponse::fromEntity)
                .toList();

        return ResponseEntity.ok(funcionarios);
    }

    @GetMapping("/{id}")
    public ResponseEntity<FuncionarioResponse> buscarPorId(
            @PathVariable Long id) {

        var funcionario = funcionarioService.buscarPorId(id);

        return ResponseEntity.ok(
                FuncionarioResponse.fromEntity(funcionario));
    }
}
