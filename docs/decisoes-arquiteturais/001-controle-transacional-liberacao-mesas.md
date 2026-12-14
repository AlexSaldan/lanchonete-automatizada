# ADR 001 — Controle transacional na liberação de mesas

**Status:** Aceito e implementado
**Data:** 2026-11-12

## Contexto

A liberação de uma mesa envolve entidades relacionadas:
`Mesa`, `SessaoMesa` e `Subcomanda`.

Operações concorrentes de pagamento, encerramento de sessão
e liberação de mesa podem comprometer a consistência dos dados.

Uma mesa não deve ficar disponível enquanto existir uma sessão
aberta com subcomandas não regularizadas.

## Decisão

Utilizar transações gerenciadas pelo Spring e consultas com
bloqueio pessimista (`PESSIMISTIC_WRITE`) nas operações críticas.

O método `MesaService.liberarMesa()`:

1. Obtém a mesa com bloqueio pessimista.
2. Verifica se ela está ocupada.
3. Consulta a existência de uma sessão aberta.
4. Permite liberar uma ocupação manual sem sessão aberta.
5. Quando existe sessão, obtém a sessão e as subcomandas com bloqueio.
6. Impede o encerramento quando existem subcomandas não regularizadas.
7. Encerra a sessão e libera a mesa.

A regularização das subcomandas é verificada pelo método
`Subcomanda.estaRegularizadaParaEncerramento()`.

## Persistência e evolução do banco de dados

A ocupação manual é persistida na tabela `mesas` por meio
da coluna `ocupacao_manual`.

A alteração foi introduzida pela migration Flyway
`V4__add_ocupacao_manual_to_mesas.sql`.

A migration adiciona uma coluna do tipo `BOOLEAN`,
com restrição `NOT NULL` e valor padrão `FALSE`.

Essa evolução permite registrar a ocupação manual
sem alterar diretamente o esquema do banco fora
do processo de migrações versionadas.

## Alternativas consideradas

### Apenas validar os estados antes de salvar

Uma validação sem bloqueios poderia permitir alterações
concorrentes entre a consulta e a persistência.

### Bloqueio otimista

O bloqueio otimista é uma alternativa possível, mas exigiria
tratamento específico de conflitos e tentativas de repetição.

### Bloqueio pessimista

Foi escolhido para serializar o acesso aos registros críticos
durante as operações transacionais.

## Consequências

### Benefícios

- Maior proteção contra alterações concorrentes.
- Preservação das regras de encerramento.
- Consistência entre mesa, sessão e subcomandas.
- Centralização das regras de negócio na camada de serviço.

### Custos e limitações

- Bloqueios podem aumentar a espera entre transações.
- Operações concorrentes exigem atenção à ordem dos bloqueios.
- O comportamento depende do banco de dados e do isolamento transacional.
- Testes adicionais de concorrência continuam necessários.
- A solução não substitui autenticação e autorização.

## Verificação

O projeto possui testes automatizados das regras de negócio
e testes de integração com MySQL para operações concorrentes.

Na execução local de `./mvnw clean test`, foram aprovados
95 testes, sem falhas ou erros.

Essa execução não representa uma nova validação dos testes
de integração MySQL.

## Evolução arquitetural — 2026-11-28

A implementação da autenticação de funcionários com Spring Security
complementou a proteção transacional descrita neste ADR.

A operação PATCH `/mesas/{numero}/liberar` passou a exigir
autenticação e autorização por perfil.

Somente funcionários com os perfis GERENTE ou ATENDENTE
possuem permissão para executar essa operação.

As responsabilidades permanecem separadas:

- Spring Security: autenticação e autorização.
- MesaService: validação das regras de negócio.
- Spring Transaction Management: controle transacional.
- Bloqueio pessimista: controle de concorrência.
- MySQL: persistência dos dados.

A autenticação não substitui as validações transacionais,
assim como os bloqueios não substituem o controle de acesso.

### Atualização das evidências de testes

Em 28/11/2026, a suíte de testes executada pelo JUnit 6
no STS apresentou os seguintes resultados:

- 185 testes executados.
- Zero falhas.
- Zero erros.
- 26 classes de testes.
- Tempo de execução: 28,993 segundos.

A execução incluiu as quatro classes de integração
identificadas pelo sufixo IT.

[Evidência da execução dos testes](../evidencias/testes-junit-2026-11-28.png)

O resultado anterior de 95 testes permanece registrado
como evidência histórica da decisão original.

### Limitações remanescentes

- Autorização individual de clientes por subcomanda.
- Auditoria das operações realizadas pelos funcionários.
- Ampliação da cobertura de cenários concorrentes específicos.
- Validação da atualização integral de bancos legados até V5.

A decisão arquitetural original permanece aceita e implementada.

## Referências internas

- `MesaService`
- `Subcomanda.estaRegularizadaParaEncerramento()`
- `docs/desafios-tecnicos/001-liberacao-segura-mesas.md`
