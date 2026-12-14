# ADR 002 — Autenticação e autorização de funcionários

**Status:** Aceito e implementado  
**Data do registro:** 2026-11-28

## Contexto

A evolução da Lanchonete Automatizada tornou necessária a proteção das operações administrativas e operacionais disponibilizadas pela API REST.

O sistema precisava identificar os funcionários, controlar suas permissões e impedir que usuários não autorizados executassem operações sensíveis.

Entre essas operações estão:

- Cadastro de funcionários.
- Cadastro e alteração da disponibilidade de produtos.
- Ocupação e liberação de mesas.
- Gerenciamento de comandas e subcomandas.
- Controle do preparo e entrega de pedidos.
- Confirmação administrativa de pagamentos.

A segurança deveria complementar as regras de negócio e os mecanismos transacionais existentes, sem concentrar todas essas responsabilidades nos controllers ou serviços.

## Decisão

Utilizar Spring Security como mecanismo centralizado de autenticação e autorização da API.

A solução adotada utiliza:

- HTTP Basic para autenticação.
- BCrypt para armazenamento de hashes de senhas.
- RBAC (Role-Based Access Control) para autorização por perfil.
- Spring Data JPA para persistência dos funcionários.
- MySQL como banco de dados relacional.
- Flyway para evolução versionada do esquema.
- Proteção CSRF nas operações de escrita.
- Swagger/OpenAPI integrado ao mecanismo de autenticação.

## Modelagem de domínio

Foi criada a entidade `Funcionario`, contendo:

| Atributo | Responsabilidade |
|---|---|
| id | Identificador do funcionário |
| nome | Nome do funcionário |
| login | Identificador único de autenticação |
| senhaHash | Hash da senha |
| perfil | Perfil de autorização |
| ativo | Indicador de atividade da conta |

Os perfis são representados pela enumeração `PerfilFuncionario`.

## Controle de acesso por perfil

### GERENTE

Responsável pelas operações administrativas e operacionais.

Possui acesso às funcionalidades de gerenciamento de funcionários, produtos, mesas, comandas, cozinha e pagamentos, incluindo a confirmação administrativa simulada.

### ATENDENTE

Responsável pelas operações relacionadas ao atendimento.

Possui acesso ao gerenciamento de mesas, comandas, lançamento de pedidos, entrega de itens, consulta e início de pagamentos.

Não possui autorização para cadastrar funcionários ou confirmar pagamentos.

### COZINHA

Responsável pelo acompanhamento e preparo dos pedidos.

Possui acesso à fila da cozinha e às operações de início de preparo, conclusão e entrega dos itens.

Não possui autorização para gerenciar funcionários, liberar mesas ou confirmar pagamentos.

### Acesso público

A consulta ao cardápio permanece disponível sem autenticação.

As demais operações são protegidas conforme as permissões configuradas.

## Arquitetura da solução

```mermaid
flowchart TD
    A[Cliente HTTP / Swagger] --> B[Spring Security]
    B --> C[Autenticacao HTTP Basic]
    C --> D[FuncionarioUserDetailsService]
    D --> E[FuncionarioRepository]
    E --> F[(MySQL)]
    C --> G[Validacao BCrypt]
    G --> H[Autorizacao por perfil]
    H --> I[Controller]
    I --> J[Service]
    J --> K[Repository]
    K --> F
```

O fluxo representa, de maneira simplificada, a autenticação de funcionários e o acesso às operações protegidas.

## Separação de responsabilidades

| Componente | Responsabilidade |
|---|---|
| SecurityConfig | Configuração da autenticação, autorização e CSRF |
| FuncionarioUserDetailsService | Carregamento dos dados de autenticação |
| FuncionarioService | Regras de negócio dos funcionários |
| FuncionarioRepository | Acesso aos dados persistidos |
| FuncionarioController | Exposição dos endpoints REST |
| FuncionarioRequest | Recebimento e validação dos dados de cadastro |
| FuncionarioResponse | Representação dos dados devolvidos pela API |
| Funcionario | Representação da entidade de domínio |
| PerfilFuncionario | Definição dos perfis disponíveis |

Essa organização mantém as responsabilidades de segurança separadas das regras de negócio.

## Proteção das senhas

As senhas são processadas utilizando BCrypt antes da persistência.

BCrypt é uma função de hash de senhas que utiliza salt e custo computacional para dificultar ataques de descoberta de credenciais.

A senha original não precisa ser recuperada para realizar a autenticação.

Durante o cadastro:

- O login é normalizado.
- A unicidade do login é verificada.
- A senha deve possuir pelo menos 12 caracteres.
- A entrada é limitada a 72 bytes UTF-8.
- A senha é convertida em hash BCrypt.
- O funcionário é persistido no banco de dados.

A senha e seu hash não são disponibilizados nos DTOs de resposta.

Funcionários inativos não podem realizar autenticação.

## Persistência e evolução do banco de dados

A tabela `funcionarios` foi introduzida pela migration Flyway V5.

O esquema possui restrição de unicidade para o login, complementando as validações realizadas na camada de serviço.

A persistência dos funcionários permite que as credenciais sejam mantidas entre reinicializações da aplicação.

As cinco migrations existentes foram aplicadas e validadas em um banco novo de laboratório.

A atualização integral de bancos legados com dados até V5 ainda requer validação específica.

## Proteção CSRF

A aplicação mantém a proteção contra Cross-Site Request Forgery nas operações de escrita.

A integração com Swagger utiliza:

- Cookie `XSRF-TOKEN`.
- Cabeçalho `X-XSRF-TOKEN`.

Requisições sujeitas à proteção CSRF devem apresentar um token válido.

A ausência de um token válido pode resultar em HTTP 403, independentemente da validade das credenciais.

## Tratamento de acessos indevidos

A aplicação utiliza os códigos HTTP apropriados conforme o tipo de rejeição:

| Código | Significado |
|---|---|
| 401 Unauthorized | Autenticação ausente ou inválida |
| 403 Forbidden | Acesso não autorizado ou rejeição pela proteção CSRF |
| 409 Conflict | Conflito no cadastro, como login duplicado |

O código retornado depende da etapa em que a requisição é rejeitada.

## Alternativas arquiteturais

### Credenciais fixas em memória

Uma configuração com usuários em memória seria suficiente para demonstrações iniciais.

Entretanto, não atenderia adequadamente à necessidade de cadastro e persistência dos funcionários.

### Autenticação baseada em JWT

JWT representa uma alternativa para arquiteturas que utilizam tokens de acesso.

Sua adoção exigiria decisões adicionais relacionadas à emissão, expiração, renovação, armazenamento e revogação de tokens.

Essa alternativa poderá ser avaliada durante a evolução das interfaces e dos mecanismos de autenticação.

### Autenticação baseada em sessão

Sessões autenticadas representam outra alternativa para aplicações web.

Sua adoção exigiria decisões relacionadas ao gerenciamento das sessões, cookies, expiração e encerramento de acessos.

### HTTP Basic

HTTP Basic foi adotado nesta etapa pela simplicidade de integração com a API REST, Spring Security e Swagger.

A escolha permite implementar e validar o controle de acesso por perfil antes de introduzir mecanismos adicionais de gerenciamento de credenciais.

HTTP Basic não fornece criptografia das credenciais por si só.

A utilização fora de ambientes locais controlados exige HTTPS.

## Consequências

### Benefícios

- Centralização das regras de controle de acesso.
- Separação entre autenticação, autorização e regras de negócio.
- Persistência dos funcionários.
- Proteção das operações administrativas.
- Armazenamento de hashes de senhas.
- Restrição de acesso por perfil.
- Integração com a documentação interativa da API.
- Possibilidade de evolução incremental da segurança.

### Custos e limitações

- Necessidade de HTTPS para proteger as credenciais em trânsito.
- Envio das credenciais nas requisições autenticadas com HTTP Basic.
- Necessidade de mecanismos adicionais contra tentativas repetidas de autenticação.
- Ausência de endpoints para alteração e recuperação de senha.
- Ausência de endpoint para desativação de funcionários.
- Ausência de autenticação multifator.
- Necessidade de auditoria das operações sensíveis.
- Ausência de autorização individual de clientes por subcomanda.

A solução implementada não representa, isoladamente, uma arquitetura de segurança completa para produção.

## Verificação

Foram implementados testes automatizados relacionados a:

- Geração e validação de hashes BCrypt.
- Autenticação de funcionários.
- Rejeição de credenciais inválidas.
- Bloqueio de funcionários inativos.
- Controle de acesso por perfil.
- Cadastro e consulta de funcionários.
- Validação de senhas.
- Tratamento de logins duplicados.
- Inicialização do primeiro gerente.
- Proteção da documentação Swagger.
- Validação de requisições com proteção CSRF.

Também foram realizadas verificações manuais em ambiente de laboratório utilizando MySQL e Swagger.

### Resultado da suíte completa — 2026-11-28

| Indicador | Resultado |
|---|---:|
| Classes de testes | 26 |
| Testes executados | 185 |
| Falhas | 0 |
| Erros | 0 |
| Tempo de execução | 28,993 segundos |

A execução foi realizada pelo JUnit 6 no STS e incluiu as quatro classes de integração identificadas pelo sufixo IT.

[Evidência da execução dos testes](../evidencias/testes-junit-2026-11-28.png)

Os resultados correspondem à suíte completa do projeto, não exclusivamente ao módulo de segurança.

A aprovação dos testes não elimina a necessidade de validações adicionais de segurança.

## Evoluções planejadas

- Alteração de senha mediante autenticação.
- Recuperação segura de senha.
- Verificação de canais de contato.
- Notificações por e-mail.
- Notificações por SMS.
- Integração com WhatsApp.
- Autenticação multifator.
- Limitação de tentativas de autenticação.
- Auditoria de operações administrativas.
- Gerenciamento do ciclo de vida das contas.
- Proteção individual das subcomandas dos clientes.
- Avaliação de mecanismos de autenticação baseados em tokens.
- Configuração segura de ambientes de produção.

## Referências internas

- `SecurityConfig`
- `FuncionarioUserDetailsService`
- `FuncionarioService`
- `FuncionarioRepository`
- `FuncionarioController`
- `Funcionario`
- `PerfilFuncionario`
- `FuncionarioAutenticacaoTest`
- `BCryptPasswordEncoderTest`
- `SwaggerSegurancaIntegrationTest`
- [ADR 001 — Controle transacional na liberação de mesas](001-controle-transacional-liberacao-mesas.md)
- [Desafio Técnico 001 — Liberação segura das mesas](../desafios-tecnicos/001-liberacao-segura-mesas.md)
- [README principal](../../README.md)