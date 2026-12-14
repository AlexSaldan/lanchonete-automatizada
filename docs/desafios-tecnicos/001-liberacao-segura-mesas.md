# Desafio Técnico 001 — Liberação segura das mesas

## Status

**Segurança transacional, autenticação de funcionários e autorização por perfil implementadas. Testes existentes aprovados.**

A autorização individual de clientes e as validações adicionais de concorrência permanecem pendentes.

## Problema identificado

Originalmente, o método `MesaService.liberarMesa()` permitia alterar o status da mesa para `DISPONIVEL` sem verificar os pagamentos das subcomandas.

Isso poderia permitir a liberação de uma mesa com valores pendentes e provocar inconsistências entre a mesa e sua sessão.

O endpoint `PATCH /mesas/{numero}/liberar` utiliza esse serviço.

## Regra de negócio

A liberação depende da situação atual da mesa:

1. A mesa deve existir e estar com status `OCUPADA`.
2. Se não houver sessão aberta, a liberação somente é permitida
   quando a mesa possuir ocupação manual ativa.
3. Se houver sessão aberta, ela deve pertencer à mesa e continuar aberta.
4. Uma sessão aberta deve possuir pelo menos uma subcomanda.
5. Todas as subcomandas devem estar regularizadas para encerramento.

Uma subcomanda é considerada regularizada quando:

- Está com pagamento `PAGO`; ou
- Está `PENDENTE`, mas seu valor total é zero.

Pagamentos em processamento ou valores pendentes impedem
a liberação de uma mesa com sessão aberta.

A operação utiliza bloqueios pessimistas e controle transacional
para proteger a consistência dos dados.

## Solução implementada

### 1. Bloqueios pessimistas

Foram implementadas consultas com bloqueios pessimistas nos repositórios envolvidos.

Durante a liberação, o serviço utiliza bloqueios para consultar:

- A mesa.
- A sessão.
- As subcomandas vinculadas à sessão.

O objetivo é reduzir o risco de alterações concorrentes que comprometam a consistência dos dados.

### 2. Validação das subcomandas

Quando existe uma sessão aberta, o método `MesaService.liberarMesa()`
consulta as subcomandas com bloqueio pessimista.

A operação é rejeitada quando não existem subcomandas ou quando
alguma delas não está regularizada para encerramento.

A validação utiliza o método
`Subcomanda.estaRegularizadaParaEncerramento()`.

### 3. Liberação e encerramento

**Sem sessão aberta:** quando existe ocupação manual ativa,
o serviço desativa `ocupacaoManual`, altera a mesa para
`DISPONIVEL` e persiste a alteração.

**Com sessão aberta:** após validar todas as subcomandas,
o serviço encerra a sessão, desativa a ocupação manual,
altera a mesa para `DISPONIVEL` e persiste as alterações.

O processo ocorre dentro do controle transacional do serviço,
protegendo a consistência entre mesa, sessão e subcomandas.

## Testes realizados

### Testes unitários

Foram implementados testes que verificam:

- Liberação de mesa com todas as subcomandas pagas.
- Bloqueio da liberação quando existe pagamento pendente.
- Bloqueio da liberação quando não existem subcomandas.

### Testes de integração

Em uma execução histórica de `./mvnw verify`, foram registrados os seguintes resultados:

- 83 testes executados na etapa de testes unitários e de componentes.
- 4 testes de integração aprovados.
- Nenhuma falha ou erro reportado.
- Resultado final: `BUILD SUCCESS`.

Entre os cenários de integração, foi testada a execução simultânea de pagamentos em subcomandas diferentes.

Em uma execução local posterior de `./mvnw clean test`, 95 testes passaram, sem falhas, erros ou testes ignorados. Essa execução não incluiu uma nova validação dos testes de integração MySQL.

Os resultados não comprovam, isoladamente, a cobertura de todos os cenários possíveis de concorrência.

### Atualização dos resultados — 2026-11-28

A execução da suíte completa pelo JUnit 6 no STS registrou:

- 185 testes executados e aprovados.
- 26 classes de testes.
- Zero falhas.
- Zero erros.
- Tempo de execução: 28,993 segundos.

A execução incluiu as quatro classes de integração identificadas pelo sufixo IT.

[Evidência da execução dos testes](../evidencias/testes-junit-2026-11-28.png)

Os resultados anteriores permanecem registrados como evidências históricas da evolução do projeto.

O resultado da suíte completa não representa uma validação isolada de todos os cenários de liberação de mesas.

## Validações adicionais pendentes

- Testar tentativas simultâneas de liberação da mesma mesa.
- Verificar o comportamento durante pagamentos ainda em processamento.
- Validar tentativas de encerramento duplicado.
- Ampliar os testes de concorrência sobre a mesma subcomanda.
- Investigar os avisos de geração de esquema observados durante os testes com MySQL.

## Segurança de acesso — Implementada parcialmente

Na versão documentada em 28/11/2026, o projeto conta com autenticação
de funcionários e autorização por perfil utilizando Spring Security.

### Proteções implementadas

- Autenticação HTTP Basic.
- Armazenamento de senhas com BCrypt.
- Controle de acesso baseado em perfis (RBAC).
- Proteção dos endpoints de gerenciamento das mesas.
- Proteção CSRF nas operações de escrita.
- Bloqueio da autenticação de funcionários inativos.
- Restrição da liberação de mesas aos perfis GERENTE e ATENDENTE.

O perfil COZINHA não possui autorização para liberar mesas.

A autorização é verificada pelo Spring Security antes
da execução das regras de negócio do serviço.

### Proteções planejadas

- Preservação do QR Code físico permanente como identificador.
- Ativação temporária e controlada dos clientes.
- Credenciais temporárias vinculadas às sessões e subcomandas.
- Autorização individual por subcomanda.
- Invalidação das credenciais após o encerramento da sessão.
- Proteção contra acessos indevidos a recursos de outros clientes (BOLA/IDOR).
- Auditoria das operações realizadas pelos funcionários.
- Alteração e recuperação de senhas.
- Verificação de canais de contato.
- Notificações por e-mail, SMS e WhatsApp.
- Autenticação multifator.
- Limitação de tentativas de autenticação.
- Utilização de HTTPS em ambientes de produção.

A segurança de acesso complementa a segurança transacional,
sem substituir as validações das regras de negócio.

## Evolução futura — Fiado autorizado

Permitir o encerramento do atendimento presencial quando o estabelecimento autorizar formalmente a transferência de valores pendentes para contas a receber.

A dívida deverá permanecer registrada e vinculada ao cliente, sem manter a mesa fisicamente ocupada.

Essa funcionalidade ainda não foi implementada.

## Resultado

A regra de liberação segura das mesas foi implementada com validação de pagamentos, controle transacional e bloqueios pessimistas.

A implementação do Spring Security acrescentou autenticação de funcionários e autorização por perfil, restringindo a liberação de mesas aos profissionais autorizados.

Os testes unitários e de integração existentes foram executados com sucesso.

A segurança transacional e o controle de acesso dos funcionários representam etapas implementadas do desenvolvimento.

A autorização individual de clientes, a auditoria e os cenários adicionais de concorrência permanecem no planejamento.

A solução ainda requer validações e medidas complementares de segurança antes da utilização em produção.

