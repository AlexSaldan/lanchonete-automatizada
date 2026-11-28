# Desafio Técnico 002 — Segurança e autenticação de funcionários

## Status

**Autenticação de funcionários, autorização por perfil e inicialização do primeiro gerente implementadas. Testes existentes aprovados.**

A evolução dos mecanismos de segurança permanece no planejamento do projeto.

## Problema identificado

A API REST da Lanchonete Automatizada disponibilizava operações administrativas e operacionais que precisavam de controle de acesso.

Sem autenticação e autorização adequadas, usuários não autorizados poderiam executar operações sensíveis, como:

- Cadastrar produtos.
- Alterar a disponibilidade de produtos.
- Ocupar ou liberar mesas.
- Gerenciar comandas e subcomandas.
- Alterar o status de preparo dos pedidos.
- Confirmar pagamentos.

Além disso, o sistema precisava identificar os funcionários e estabelecer permissões de acordo com suas responsabilidades dentro do estabelecimento.

A solução deveria preservar as regras de negócio, os mecanismos transacionais e a arquitetura existente.

## Objetivos

- Implementar autenticação de funcionários.
- Persistir as contas no banco de dados.
- Proteger as senhas armazenadas.
- Restringir operações conforme o perfil do funcionário.
- Inicializar a primeira conta administrativa de maneira controlada.
- Integrar a segurança com Swagger/OpenAPI.
- Preservar o acesso público ao cardápio.
- Validar os mecanismos implementados por meio de testes automatizados e verificações manuais.

## Desafio 1 — Persistência dos funcionários

### Problema

O sistema precisava manter as credenciais dos funcionários entre reinicializações da aplicação.

Credenciais fixas no código-fonte ou exclusivamente armazenadas em memória não atenderiam adequadamente à necessidade de gerenciamento dos funcionários.

### Solução

Foram implementados os seguintes componentes:

- Entidade `Funcionario`.
- Enumeração `PerfilFuncionario`.
- Interface `FuncionarioRepository`.
- Serviço `FuncionarioService`.
- Migration Flyway V5.

A tabela `funcionarios` armazena os dados necessários para identificação, autenticação e autorização.

O banco de dados possui uma restrição de unicidade para o login.

A camada de serviço complementa essa restrição com normalização e validação dos dados.

### Resultado

As contas dos funcionários passaram a ser persistidas no MySQL e podem ser utilizadas após reinicializações da aplicação.

## Desafio 2 — Proteção das senhas

### Problema

O armazenamento de senhas em texto puro poderia expor as credenciais dos funcionários em caso de acesso indevido ao banco de dados.

Também era necessário impedir a exposição das senhas nas respostas da API.

### Solução

Foi utilizado BCrypt como mecanismo de hash de senhas.

O cadastro de funcionários passou a incluir:

- Validação dos dados obrigatórios.
- Normalização do login.
- Senha com comprimento mínimo de 12 caracteres, conforme a validação implementada.
- Limitação da senha a 72 bytes UTF-8.
- Geração do hash BCrypt antes da persistência.
- Utilização de DTOs de resposta sem senha ou hash.

O DTO `FuncionarioRequest` também possui proteção contra exposição acidental de seus dados por meio do método `toString()`.

### Resultado

A senha original não é armazenada diretamente na tabela de funcionários.

Durante a autenticação, o Spring Security utiliza o mecanismo de comparação fornecido pelo BCrypt.

O hash armazenado também não é disponibilizado nas respostas de cadastro e consulta de funcionários.

## Desafio 3 — Autenticação de funcionários

### Problema

O sistema precisava reconhecer os funcionários cadastrados no banco de dados e rejeitar credenciais inválidas.

Também precisava impedir a autenticação de funcionários inativos.

### Solução

Foi implementada a classe `FuncionarioUserDetailsService`, responsável por carregar os dados de autenticação dos funcionários.

A integração utiliza:

- Spring Security.
- HTTP Basic.
- UserDetailsService.
- FuncionarioRepository.
- BCryptPasswordEncoder.

O login é normalizado antes da consulta ao repositório.

O estado de atividade do funcionário é considerado durante a construção dos dados de autenticação.

### Resultado

Funcionários cadastrados e ativos podem realizar autenticação mediante credenciais válidas.

Credenciais inválidas, contas inexistentes e funcionários inativos são rejeitados.

## Desafio 4 — Controle de acesso por perfil

### Problema

Os funcionários possuem responsabilidades diferentes dentro da lanchonete.

Um funcionário da cozinha, por exemplo, não deve possuir autorização para cadastrar funcionários ou confirmar pagamentos.

### Solução

Foi implementado o controle de acesso baseado em perfis, conhecido como RBAC (Role-Based Access Control).

Os perfis definidos foram:

- GERENTE.
- ATENDENTE.
- COZINHA.

As permissões foram centralizadas na classe `SecurityConfig`.

### Matriz resumida de permissões

| Operação | GERENTE | ATENDENTE | COZINHA |
|---|---|---|---|
| Cadastrar funcionários | Sim | Não | Não |
| Consultar funcionários | Sim | Não | Não |
| Cadastrar produtos | Sim | Não | Não |
| Alterar disponibilidade de produtos | Sim | Não | Não |
| Consultar mesas | Sim | Sim | Não |
| Ocupar mesas | Sim | Sim | Não |
| Liberar mesas | Sim | Sim | Não |
| Gerenciar comandas | Sim | Sim | Não |
| Consultar fila da cozinha | Sim | Não | Sim |
| Iniciar preparo | Sim | Não | Sim |
| Finalizar preparo | Sim | Não | Sim |
| Entregar itens | Sim | Sim | Sim |
| Consultar pagamentos | Sim | Sim | Não |
| Iniciar pagamentos | Sim | Sim | Não |
| Confirmar pagamentos | Sim | Não | Não |
| Acessar Swagger | Sim | Não | Não |

A consulta pública ao cardápio permanece disponível sem autenticação.

As permissões representam as regras configuradas na versão documentada em 28/11/2026.

### Resultado

O acesso às operações protegidas passou a depender da autenticação e das permissões do funcionário.

As regras de negócio continuam sendo verificadas pelos serviços responsáveis, independentemente da autorização concedida pelo Spring Security.

## Desafio 5 — Cadastro do primeiro gerente

### Problema

Somente um gerente autenticado possui autorização para cadastrar funcionários.

Entretanto, uma instalação inicial pode possuir uma tabela de funcionários vazia.

Isso introduziu uma dependência inicial: a necessidade de cadastrar o primeiro gerente antes de utilizar o endpoint administrativo.

### Solução

Foi implementada a classe `FuncionarioBootstrapConfig`.

A configuração utiliza:

- Perfil `bootstrap-gerente`.
- ApplicationRunner.
- Variáveis de ambiente.
- FuncionarioRepository.
- FuncionarioService.

O mecanismo verifica se existe algum funcionário com o perfil GERENTE antes de realizar o cadastro.

Quando já existe um gerente, a rotina não cria automaticamente outro.

Quando não existe gerente, as informações obrigatórias são obtidas das variáveis de ambiente e encaminhadas ao serviço de cadastro.

### Resultado

O primeiro gerente pode ser criado em ambiente controlado sem a necessidade de credenciais administrativas fixas no código-fonte ou de um endpoint público de inicialização.

O mecanismo deve ser executado em uma única instância da aplicação.

A proteção específica contra inicializações concorrentes permanece como possibilidade de evolução.

## Desafio 6 — Tratamento de logins duplicados

### Problema

Dois funcionários não devem possuir o mesmo identificador de autenticação.

Apenas consultar a existência de um login antes do cadastro não elimina a possibilidade de conflitos entre requisições concorrentes.

### Solução

Foram utilizadas duas camadas complementares de proteção:

1. Verificação da existência do login na camada de serviço.
2. Restrição de unicidade no banco de dados.

A restrição introduzida pela migration V5 é identificada como `uk_funcionarios_login`.

O serviço utiliza `saveAndFlush()` para persistir os dados e antecipar a identificação de possíveis violações da restrição.

A violação identificada como conflito de unicidade do login é convertida em uma exceção de negócio específica.

A API utiliza HTTP 409 Conflict para representar esse conflito.

Outras violações de integridade não são automaticamente classificadas como duplicidade de login.

### Resultado

O cadastro possui validação de duplicidade tanto na aplicação quanto no banco de dados.

A validação específica de cadastros simultâneos com o mesmo login em MySQL permanece pendente.

## Desafio 7 — Integração do Swagger com Spring Security

### Problema

A proteção dos endpoints exigiu a adaptação da documentação interativa da API.

Era necessário permitir que o gerente autenticado utilizasse o Swagger para executar operações administrativas sem desativar os mecanismos de segurança.

### Solução

Foi configurado um esquema de autenticação HTTP Basic no OpenAPI.

Os endpoints protegidos passaram a declarar os requisitos de segurança correspondentes.

A documentação Swagger foi restringida ao perfil GERENTE.

Também foi mantida a proteção CSRF nas operações de escrita.

A integração utiliza:

- Cookie `XSRF-TOKEN`.
- Cabeçalho `X-XSRF-TOKEN`.

### Resultado

O gerente pode utilizar a documentação interativa para realizar operações autorizadas.

A proteção CSRF permanece ativa, inclusive durante a utilização do Swagger.

Os endpoints públicos de consulta ao cardápio continuam disponíveis sem autenticação.

## Desafio 8 — Preservação das regras de negócio

### Problema

A implementação da segurança não deveria substituir as validações existentes nos serviços de domínio e aplicação.

Um funcionário autorizado a liberar mesas, por exemplo, não deve conseguir liberar uma mesa com pagamentos pendentes apenas por possuir o perfil adequado.

### Solução

Foram preservadas as responsabilidades das diferentes camadas:

| Camada ou componente | Responsabilidade |
|---|---|
| Spring Security | Autenticação e autorização |
| Controller | Recebimento das requisições HTTP |
| Service | Aplicação das regras de negócio |
| Entidades de domínio | Representação e comportamento do domínio |
| Repository | Persistência e consultas |
| Banco de dados | Integridade dos dados |
| Controle transacional | Consistência das operações |

### Resultado

A autorização de acesso complementa as regras de negócio, sem substituí-las.

A liberação de mesas continua dependendo das validações de sessões, subcomandas e pagamentos.

## Validação manual em laboratório

Foram realizadas verificações utilizando MySQL e Swagger em ambiente de laboratório.

Os funcionários utilizados nos cenários foram:

| Funcionário | Perfil |
|---|---|
| João | GERENTE |
| Maria | ATENDENTE |
| Carlos | COZINHA |

Os nomes representam contas utilizadas para validação do sistema.

### Cenários verificados

| Cenário | Resultado observado |
|---|---|
| Inicialização do primeiro gerente | Cadastro realizado |
| Reinicialização sem bootstrap | Aplicação iniciada |
| João consulta funcionários | HTTP 200 |
| João cadastra Maria | HTTP 201 |
| João cadastra Carlos | HTTP 201 |
| Maria tenta consultar funcionários | HTTP 403 |
| Carlos tenta consultar funcionários | HTTP 403 |
| Carlos consulta a fila da cozinha | HTTP 200 |
| Maria utiliza senha incorreta | HTTP 401 |
| Maria consulta uma mesa inexistente com credenciais válidas | HTTP 404 |
| Consulta pública ao cardápio | HTTP 200 |

A resposta HTTP 404 no cenário de consulta da mesa ocorreu porque o recurso solicitado não existia no banco utilizado para validação.

Esse resultado demonstra que a requisição autenticada e autorizada alcançou a lógica responsável pela consulta.

As credenciais utilizadas durante os testes não são reproduzidas neste documento.

## Testes automatizados

A implementação da segurança foi acompanhada pela criação e adaptação de testes automatizados.

Entre as classes relacionadas diretamente ao módulo estão:

| Classe | Responsabilidade |
|---|---|
| BCryptPasswordEncoderTest | Verificação de hashes de senhas |
| FuncionarioTest | Comportamento da entidade |
| FuncionarioRepositoryTest | Persistência dos funcionários |
| FuncionarioServiceTest | Regras de cadastro e consulta |
| FuncionarioUserDetailsServiceTest | Carregamento dos dados de autenticação |
| FuncionarioAutenticacaoTest | Autenticação e controle de acesso |
| FuncionarioControllerTest | Comportamento dos endpoints |
| FuncionarioBootstrapConfigTest | Inicialização do primeiro gerente |
| SwaggerSegurancaIntegrationTest | Segurança do Swagger e proteção CSRF |

Os testes existentes dos demais módulos também foram adaptados, quando necessário, para considerar as novas regras de segurança.

### Resultado da suíte completa — 2026-11-28

| Indicador | Resultado |
|---|---:|
| Classes de testes | 26 |
| Testes executados | 185 |
| Falhas | 0 |
| Erros | 0 |
| Tempo de execução | 28,993 segundos |

A execução foi realizada pelo JUnit 6 no Spring Tool Suite (STS).

A suíte incluiu as quatro classes de integração identificadas pelo sufixo IT.

[Evidência da execução dos testes](../evidencias/testes-junit-2026-11-28.png)

Os 185 testes correspondem à suíte completa da Lanchonete Automatizada, não exclusivamente ao módulo de segurança.

A aprovação da suíte não comprova a ausência de vulnerabilidades nem substitui uma avaliação específica de segurança.

## Limitações conhecidas

- HTTP Basic não fornece criptografia das credenciais por si só.
- A utilização fora de ambientes locais controlados exige HTTPS.
- Não existe endpoint para alteração ou recuperação de senha.
- Não existe endpoint para desativação de funcionários.
- Não existe autenticação multifator.
- Não existe limitação específica de tentativas de autenticação.
- A auditoria das operações administrativas permanece pendente.
- O bootstrap não possui garantia específica contra inicializações concorrentes.
- A autorização individual dos clientes por subcomanda ainda não foi implementada.
- Os pagamentos permanecem simulados.
- A atualização integral de bancos legados com dados até a migration V5 ainda requer validação específica.

## Evoluções planejadas

### Gerenciamento de credenciais

- Alteração de senha mediante autenticação.
- Recuperação segura de senha.
- Tokens de recuperação com validade limitada e utilização única.
- Verificação de canais de contato.
- Notificações por e-mail, SMS e WhatsApp.
- Autenticação multifator.
- Limitação de tentativas de autenticação.

### Gerenciamento de funcionários

- Desativação controlada de contas.
- Proteção contra a desativação do último gerente ativo.
- Auditoria de operações administrativas.
- Registro de eventos relevantes de segurança.

### Segurança dos clientes

- Ativação temporária de clientes por sessão.
- Credenciais vinculadas às subcomandas.
- Autorização individual de acesso aos pedidos e pagamentos.
- Proteção contra acessos indevidos a recursos de outros clientes (BOLA/IDOR).
- Invalidação das credenciais após o encerramento da sessão.

### Preparação para produção

- Configuração de HTTPS.
- Gerenciamento seguro de segredos.
- Utilização de usuários de banco de dados com privilégios restritos.
- Monitoramento de eventos de segurança.
- Estratégias de backup e recuperação.
- Avaliação de segurança e privacidade dos dados.
- Validação em ambiente de homologação.

Essas funcionalidades representam evoluções planejadas e não devem ser consideradas implementadas na versão atual.

## Aprendizados técnicos

A implementação permitiu aplicar conceitos relacionados a:

- Autenticação e autorização.
- Controle de acesso baseado em perfis.
- Hash de senhas.
- Configuração externa de credenciais.
- Inicialização controlada de aplicações.
- Proteção CSRF.
- Segurança de APIs REST.
- Restrições de integridade no banco de dados.
- Separação de responsabilidades.
- Testes unitários e de integração.
- Evolução incremental da arquitetura.
- Documentação de decisões arquiteturais.

## Resultado

A Lanchonete Automatizada passou a contar com autenticação de funcionários persistidos no MySQL, armazenamento de hashes de senhas e autorização por perfil.

A inicialização do primeiro gerente foi implementada por meio de um mecanismo controlado e ativado explicitamente.

A integração com Swagger permite validar operações protegidas sem desativar os mecanismos de segurança.

As regras de negócio e os controles transacionais existentes foram preservados.

A suíte completa registrou 185 testes executados e aprovados, sem falhas ou erros.

A implementação representa uma etapa importante da evolução arquitetural do projeto, mas ainda requer medidas complementares antes da utilização em produção.

## Referências internas

- [ADR 001 — Controle transacional na liberação de mesas](../decisoes-arquiteturais/001-controle-transacional-liberacao-mesas.md)
- [ADR 002 — Autenticação e autorização de funcionários](../decisoes-arquiteturais/002-autenticacao-autorizacao-funcionarios.md)
- [ADR 003 — Inicialização segura do primeiro gerente](../decisoes-arquiteturais/003-bootstrap-gerente.md)
- [Desafio Técnico 001 — Liberação segura das mesas](001-liberacao-segura-mesas.md)
- [Evidência da execução dos testes](../evidencias/testes-junit-2026-11-28.png)
- [README principal](../../README.md)