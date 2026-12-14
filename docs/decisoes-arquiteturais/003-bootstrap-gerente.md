# ADR 003 — Inicialização segura do primeiro gerente

**Status:** Aceito e implementado  
**Data do registro:** 2026-11-28

## Contexto

A implementação da autenticação e autorização de funcionários introduziu uma dependência inicial no sistema.

Somente funcionários autenticados com o perfil GERENTE possuem autorização para cadastrar novos funcionários.

Entretanto, em uma instalação inicial, a tabela `funcionarios` pode estar vazia.

Sem um gerente previamente cadastrado, não seria possível utilizar o endpoint de cadastro de funcionários.

O sistema precisava de um mecanismo controlado para inicializar a primeira conta administrativa, evitando credenciais fixas no código-fonte ou endpoints públicos de cadastro administrativo.

## Decisão

Implementar um mecanismo de inicialização do primeiro gerente utilizando:

- Spring Profiles.
- ApplicationRunner.
- Variáveis de ambiente.
- FuncionarioRepository.
- FuncionarioService.
- BCrypt.

A inicialização é realizada pela classe `FuncionarioBootstrapConfig`, ativada exclusivamente pelo perfil `bootstrap-gerente`.

O mecanismo reutiliza as regras de cadastro existentes na camada de serviço, evitando duplicação de lógica e persistência direta de senhas.

## Configuração

O perfil utilizado para ativação do mecanismo é:

```text
bootstrap-gerente
```

As informações necessárias são fornecidas pelas seguintes variáveis de ambiente:

| Variável | Finalidade |
|---|---|
| BOOTSTRAP_GERENTE_NOME | Nome do primeiro gerente |
| BOOTSTRAP_GERENTE_LOGIN | Login de autenticação |
| BOOTSTRAP_GERENTE_SENHA | Senha inicial |

Os valores não devem ser armazenados no código-fonte, publicados no repositório ou registrados em capturas de tela.

## Fluxo de inicialização

Durante a inicialização da aplicação com o perfil específico:

1. O Spring ativa a configuração `FuncionarioBootstrapConfig`.
2. O componente `ApplicationRunner` executa a rotina de inicialização.
3. O repositório verifica se existe algum funcionário com o perfil GERENTE.
4. Caso exista, a inicialização administrativa é ignorada.
5. Caso não exista, as variáveis de ambiente são consultadas.
6. A ausência de informações obrigatórias interrompe a inicialização.
7. O cadastro é encaminhado ao `FuncionarioService`.
8. As regras de validação do funcionário são aplicadas.
9. A senha é convertida em hash BCrypt.
10. O primeiro gerente é persistido no banco de dados.

## Diagrama de funcionamento

```mermaid
flowchart TD
    A[Inicializacao da aplicacao] --> B{Perfil bootstrap-gerente ativo?}
    B -->|Nao| C[Execucao normal]
    B -->|Sim| D{Existe gerente?}
    D -->|Sim| E[Ignorar bootstrap]
    D -->|Nao| F{Variaveis obrigatorias presentes?}
    F -->|Nao| G[Interromper inicializacao]
    F -->|Sim| H[FuncionarioService]
    H --> I[Validacao dos dados]
    I --> J[Geracao do hash BCrypt]
    J --> K[(MySQL)]
    K --> L[Gerente cadastrado]
```

O diagrama representa o fluxo principal da inicialização. Falhas de validação ou persistência também podem interromper o processo.

## Separação de responsabilidades

| Componente | Responsabilidade |
|---|---|
| FuncionarioBootstrapConfig | Coordenar a inicialização administrativa |
| Spring Profiles | Controlar a ativação da configuração |
| ApplicationRunner | Executar a rotina durante a inicialização |
| Environment | Consultar as variáveis de ambiente |
| FuncionarioRepository | Verificar a existência de gerente |
| FuncionarioService | Aplicar as regras de cadastro |
| BCryptPasswordEncoder | Gerar o hash da senha |
| MySQL | Persistir a conta administrativa |

## Proteções implementadas

- Ativação explícita por perfil.
- Ausência de credenciais administrativas fixas no código.
- Verificação da existência de gerente.
- Validação das informações obrigatórias.
- Reutilização das regras de negócio do cadastro.
- Armazenamento da senha como hash BCrypt.
- Ausência de endpoint público destinado ao bootstrap.
- Registro de mensagens operacionais sem exposição da senha pelo inicializador.

## Comportamento em reinicializações

Quando já existe um funcionário com o perfil GERENTE, o mecanismo não realiza um novo cadastro administrativo.

A verificação considera a existência do perfil, independentemente de o funcionário estar ativo ou inativo.

Esse comportamento evita a criação automática de outro gerente durante reinicializações sequenciais.

Entretanto, a verificação de existência não constitui uma garantia de exclusão mútua entre múltiplas instâncias da aplicação.

O bootstrap deve ser executado em uma única instância, dentro de um ambiente controlado.

## Alternativas arquiteturais

### Credenciais administrativas fixas

Cadastrar automaticamente um gerente com login e senha definidos no código simplificaria a instalação inicial.

Entretanto, essa abordagem introduziria riscos relacionados à exposição e reutilização de credenciais.

Essa alternativa não foi adotada.

### Cadastro administrativo público

Disponibilizar um endpoint público para cadastrar o primeiro gerente permitiria a inicialização por meio de requisições HTTP.

Essa abordagem exigiria controles adicionais para impedir que usuários não autorizados assumissem a administração do sistema.

Essa alternativa não foi adotada.

### Inserção manual no banco de dados

A criação direta de um gerente por comandos SQL seria possível, desde que fossem respeitadas as restrições do banco e utilizado um hash de senha válido.

Entretanto, essa abordagem poderia contornar as validações existentes na camada de serviço.

### Inicialização controlada por perfil

A utilização de um perfil específico permite ativar temporariamente a rotina administrativa e reutilizar as regras de negócio existentes.

Essa foi a abordagem adotada nesta etapa do projeto.

## Procedimento operacional recomendado

Em ambiente local de laboratório:

1. Configurar a conexão com o banco de dados correto.
2. Confirmar que o esquema foi atualizado pelas migrations Flyway.
3. Configurar as variáveis de ambiente obrigatórias.
4. Restringir o acesso ao servidor ao endereço `127.0.0.1`.
5. Ativar temporariamente o perfil `bootstrap-gerente`.
6. Executar uma única instância da aplicação.
7. Confirmar a criação do primeiro gerente.
8. Encerrar a aplicação.
9. Remover o perfil e as variáveis de ambiente de bootstrap.
10. Reiniciar a aplicação em sua configuração normal.
11. Validar a autenticação do gerente.
12. Utilizar o gerente autenticado para cadastrar os demais funcionários.

As credenciais utilizadas em laboratório não devem ser reutilizadas em produção.

## Consequências

### Benefícios

- Inicialização administrativa controlada.
- Reutilização das regras de negócio.
- Separação entre configuração e lógica de cadastro.
- Ausência de senha administrativa padrão no código-fonte.
- Persistência das credenciais entre reinicializações.
- Redução do risco de exposição de um endpoint administrativo público.

### Custos e limitações

- Necessidade de configuração inicial pelo responsável pela instalação.
- Necessidade de proteção das variáveis de ambiente.
- Necessidade de execução controlada em uma única instância.
- Ausência de garantia específica contra inicializações concorrentes.
- Ausência de mecanismo de recuperação de contas administrativas.
- Ausência de fluxo para recuperação quando todos os gerentes estiverem inativos.

O bootstrap não deve ser utilizado como mecanismo de recuperação de senha ou substituição de gerentes existentes.

## Verificação

A classe `FuncionarioBootstrapConfigTest` possui testes automatizados para verificar:

- Cadastro inicial quando não existe gerente.
- Ausência de novo cadastro quando já existe gerente.
- Rejeição da inicialização quando faltam informações obrigatórias.

Também foram realizadas verificações manuais em ambiente de laboratório utilizando MySQL e Swagger.

Durante essas verificações:

- As cinco migrations Flyway foram aplicadas em um banco novo.
- O primeiro gerente foi cadastrado pelo bootstrap.
- A senha foi persistida como hash BCrypt.
- A aplicação foi reiniciada sem o perfil de bootstrap.
- O gerente realizou autenticação com sucesso.
- O gerente cadastrou funcionários com os perfis ATENDENTE e COZINHA.
- Foram verificadas restrições de acesso conforme os perfis dos funcionários.

### Resultado da suíte completa — 2026-11-28

| Indicador | Resultado |
|---|---:|
| Classes de testes | 26 |
| Testes executados | 185 |
| Falhas | 0 |
| Erros | 0 |
| Tempo de execução | 28,993 segundos |

A execução foi realizada pelo JUnit 6 no STS.

[Evidência da execução dos testes](../evidencias/testes-junit-2026-11-28.png)

Os resultados representam a suíte completa do projeto, não exclusivamente os testes do mecanismo de bootstrap.

## Evoluções planejadas

- Alteração e recuperação segura de senhas.
- Verificação de canais de contato.
- Notificações por e-mail, SMS e WhatsApp.
- Autenticação multifator para contas administrativas.
- Auditoria das operações administrativas.
- Gerenciamento do ciclo de vida das contas.
- Proteção contra a desativação do último gerente ativo.
- Gerenciamento seguro de segredos em produção.
- Avaliação de mecanismos de inicialização em ambientes com múltiplas instâncias.

Essas evoluções não fazem parte do mecanismo atualmente implementado.

## Referências internas

- `FuncionarioBootstrapConfig`
- `FuncionarioBootstrapConfigTest`
- `FuncionarioService`
- `FuncionarioRepository`
- `Funcionario`
- `PerfilFuncionario`
- `SecurityConfig`
- [ADR 002 — Autenticação e autorização de funcionários](002-autenticacao-autorizacao-funcionarios.md)
- [README principal](../../README.md)