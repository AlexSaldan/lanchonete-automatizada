# Migração do banco legado para Flyway

## Objetivo

Adaptar um banco MySQL legado, originalmente gerenciado pelo Hibernate, para uma estrutura compatível com as migrações Flyway V1, V2 e V3, preservando os dados existentes.

## Estado da validação

Procedimento testado em 30/10/2026 no banco de laboratório `lanchonete_script_teste`.

Resultados:
- Estrutura adaptada com sucesso.
- Compatibilidade validada pelo Hibernate (`ddl-auto=validate`).
- Baseline Flyway registrado na versão 3.
- Histórico validado pelo Flyway 12.4.0.
- Nove registros preservados nas cinco tabelas da aplicação.

## Validação da evolução V3–V5

Procedimento realizado em 14/12/2026, utilizando uma cópia
do banco legado em ambiente isolado.

### Ambiente utilizado

- Banco de origem: `lanchonete_script_teste`.
- Banco de validação: `lanchonete_validacao_v5_20261214`.
- Spring Boot 4.2.0.
- Java 25.
- MySQL 8.4.7.
- Hibernate 7.4.15.Final.
- API Docker disponível localmente na porta 8081.
- Hibernate configurado com `ddl-auto: validate`.

### Resultados

| Validação | Resultado |
|---|---|
| Backup e restauração | Aprovado |
| Baseline V3 | Preservado |
| Migração V4 | Aprovado |
| Migração V5 | Aprovado |
| Validação Hibernate | Aprovado |
| Inicialização da API Docker | Aprovado |
| GET /produtos | HTTP 200 |
| GET /funcionarios sem autenticação | HTTP 401 |

### Preservação dos dados

| Tabela | Antes | Depois |
|---|---:|---:|
| mesas | 5 | 5 |
| produtos | 1 | 1 |
| sessoes_mesa | 1 | 1 |
| subcomandas | 1 | 1 |
| itens_pedido | 1 | 1 |
| funcionarios | Inexistente | 0 |
| Total | 9 | 9 |

### Verificação de integridade

| Tabela | Checksum antes | Checksum depois |
|---|---:|---:|
| produtos | 1912913398 | 1912913398 |
| sessoes_mesa | 1328049607 | 1328049607 |
| subcomandas | 814213257 | 814213257 |
| itens_pedido | 1474430928 | 1474430928 |

As sete colunas originais da tabela `mesas` foram comparadas
diretamente. Os cinco registros apresentaram valores idênticos.

A coluna `ocupacao_manual`, adicionada pela migração V4,
foi inicializada com `false` nos cinco registros.

O Flyway aplicou somente as migrações V4 e V5.
A aplicação iniciou em 12,745 segundos e o DataLoader
ignorou a carga inicial porque o banco já possuía dados.

O banco de origem permaneceu preservado.

### Evidência

- [Log da migração V3–V5](../../docs/evidencias/migracao-legado-v3-v5-2026-12-14.log).

A validação foi realizada em laboratório e não constitui
autorização para implantação em produção.

## Arquivos

- `01_adaptar_schema_legado.sql`: adapta os tipos, as colunas de auditoria e os índices do esquema legado.
- `../../src/main/resources/db/migration/`: contém as migrações versionadas V1, V2 e V3.

## Procedimento seguro

1. Criar um backup completo do banco legado.
2. Restaurar o backup em um banco de laboratório separado.
3. Confirmar a integridade dos dados restaurados.
4. Revisar o esquema e confirmar que corresponde ao legado testado.
5. Executar `01_adaptar_schema_legado.sql` somente na cópia restaurada.
6. Comparar a estrutura adaptada com a estrutura criada pelas migrações Flyway V1-V3.
7. Validar a compatibilidade com Hibernate usando `ddl-auto=validate`.
8. Registrar explicitamente o baseline Flyway na versão 3.
9. Executar `flyway:validate`.
10. Conferir novamente os registros e a integridade dos dados.

## Cuidados obrigatórios

- Não executar o script diretamente no banco principal sem um plano de implantação e recuperação aprovado.
- O script não é idempotente: não deve ser executado duas vezes no mesmo banco.
- Não executar as migrações V1-V3 sobre as tabelas legadas existentes.
- Não habilitar `baselineOnMigrate` automaticamente.
- Não utilizar `flyway:clean` no banco principal.
- Não alterar os arquivos V1-V3 já versionados.
- Não incluir backups com dados reais, senhas ou tokens no Git.
- O baseline registra uma versão inicial; não substitui a validação da estrutura.
- O procedimento de laboratório não constitui autorização para migrar o banco principal.

## Próximas etapas

Antes de qualquer implantação fora do laboratório:
- Definir uma janela de manutenção e um plano de rollback.
- Revisar as configurações do Spring Boot, Hibernate e Flyway.
- Testar a inicialização completa da aplicação com Flyway habilitado.
- Repetir a validação em uma cópia atualizada do banco de destino.
