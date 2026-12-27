# Alinhamento de Contrato — Back-end ↔ Bot do Telegram (REST + gRPC Espelhados)

**Data:** 2026-12-27  
**Escopo:** Mudanças de regras de negócio, breaking changes e novos recursos aplicados com **100% de paridade entre HTTP REST (`:8080`) e gRPC/Protobuf (`:9090`)** após a auditoria multi-agente.

> **Importante para `Pennyworth_Bot` (gRPC):** atualize a cópia local de `assistente_financeiro.proto` a partir de `Assistente-Financeiro/back-end/src/main/proto/assistente_financeiro.proto` e rode o build Maven para regenerar os stubs Protobuf/gRPC.

---

## 1. Breaking Changes (Atenção no Bot!)

### 1.1 `RegistrarUsuario` (`POST /api/v1/usuarios/registro`) agora é exclusivo para Onboarding
- **Antes:** Reenviar cadastro para um usuário existente sobrescrevia nome e `saldoTotal` silenciosamente.
- **Agora:** Se o `idTelegram` já existir:
  - **gRPC:** retorna `Status.ALREADY_EXISTS`
  - **REST:** retorna **`409 Conflict`** com `code: "USUARIO_JA_CADASTRADO"`
- **Como o Bot deve agir:**
  - Fluxo `/start` (novo usuário): `RegistrarUsuario` (`POST /api/v1/usuarios/registro`)
  - Alterar nome/perfil: **`AtualizarPerfil`** (`PATCH /api/v1/usuarios/me` com `{"nome": "..."}`)
  - Corrigir saldo da conta: **`AjustarSaldo`** (`POST /api/v1/usuarios/me/ajuste-saldo` com `{"novoSaldoTotal": 5000.00, "motivo": "Conciliação bancária"}`) — gera automaticamente um lançamento `MENSAL` na categoria `"Ajuste de Saldo"` pela diferença.

### 1.2 Compromisso `INDEFINIDO` rejeita `parcelas_totais` / `parcelas_restantes`
- Informar parcelas quando `tipoRecorrencia = INDEFINIDO` agora retorna **`INVALID_ARGUMENT`** (gRPC) / **`400 Bad Request`** (`code: "REGRA_DE_NEGOCIO"` no REST):
  > `"Compromisso com recorrência INDEFINIDO não deve informar parcelas. Para compras parceladas, utilize tipoRecorrencia = PARCELADO."`
- **Ação no Bot:** Omitir (`null` / não setar no proto) `parcelas_totais` e `parcelas_restantes` ao criar ou editar compromissos `INDEFINIDO`.

### 1.3 `data_lancamento` agora inclui offset `-03:00` (REST e gRPC)
- **Antes:** `"2026-12-27T16:58:05"` (sem timezone).
- **Agora:** `"2026-12-27T16:58:05-03:00"` (RFC 3339 completo em `America/Sao_Paulo`, tanto no REST quanto no gRPC).
- **Ação no Bot:** Use `OffsetDateTime.parse(...)` (em Java) ou parser ISO-8601 com offset para exibir sempre o horário exato de Brasília.

### 1.4 Princípio da Prudência no `saldo_livre`
- Compromissos futuros de `ENTRADA` (ex.: salário previsto para o dia 29) **não somam mais** no `saldo_livre` nem na `cota_diaria_base`.
- Tanto `ResumoDiarioResponse` (gRPC) quanto `ResumoDiarioResponseDto` (REST) agora expõem separadamente:
  - `total_provisionado_saidas_centavos` / `totalProvisionadoSaidas`
  - `receitas_previstas_mes_centavos` / `receitasPrevistasMes`
  - `saldo_projetado_fim_mes_centavos` / `saldoProjetadoFimMes`
  - `deficit_mensal_centavos` / `deficitMensal`
  - `moeda` (`"BRL"`) e `fuso_horario` (`"America/Sao_Paulo"`)

---

## 2. Novos Recursos Recomendados para o Bot (REST + gRPC)

### 2.1 Idempotência em Retries (`x-idempotency-key` / `Idempotency-Key`)
- Disponível em **`CriarLancamento`** e **`CriarCompromisso`** (tanto via metadata gRPC `x-idempotency-key` quanto via header HTTP `Idempotency-Key`, máx. 128 chars, TTL 24h no Redis).
- **Recomendação para o Bot:**
  - Mensagens de texto: `tg-update-<update_id>`
  - Cliques em botões inline: `tg-cb-<callback_query_id>`
- **Comportamento:**
  - Retry com mesma chave + mesmo payload → devolve exatamente a mesma resposta original sem duplicar no banco (no REST inclui header `Idempotency-Replayed: true`).
  - Mesma chave + payload diferente → `ALREADY_EXISTS` (gRPC) / `409 Conflict` (REST).
  - Chamada concorrente ainda em andamento → `ABORTED` (gRPC) / `409 Conflict` (REST).

### 2.2 Erros Padronizados
- **REST (`4xx`):** todas as respostas seguem `{"code": "...", "erro": "...", "fieldErrors": [{"campo": "...", "mensagem": "..."}]}`.
- **gRPC:** mapeamento consistente:

| gRPC `Status` | REST `code` (HTTP) | Ação sugerida no Bot |
| :--- | :--- | :--- |
| `NOT_FOUND` | `USUARIO_NAO_ENCONTRADO` (`404`) | Iniciar onboarding (`/start`) |
| `ALREADY_EXISTS` | `USUARIO_JA_CADASTRADO` (`409`) | Avisar que já possui cadastro e oferecer `/perfil` ou `/ajustar_saldo` |
| `NOT_FOUND` | `RECURSO_NAO_ENCONTRADO` (`404`) | Avisar que o lançamento/compromisso não existe ou já foi excluído |
| `INVALID_ARGUMENT` | `VALIDACAO_INVALIDA` / `PARAMETRO_INVALIDO` / `REGRA_DE_NEGOCIO` (`400`) | Exibir a mensagem limpa em PT-BR diretamente ao usuário |
| `ABORTED` | `409 Conflict` | Retry concorrente em processamento — aguardar e tentar novamente |

### 2.3 Paginação, Busca, Consultas Unitárias e Visão de Dívida (18 RPCs / REST Espelhados)
- **Extrato paginado e pesquisável (`ListarLancamentosPorPeriodo` / `GET /api/v1/lancamentos`):**
  - Novos filtros: `busca` (insensível a acentos/maiúsculas na descrição), `sem_categoria=true`, `page` e `size` (1..100).
  - Metadados de paginação: no gRPC vêm no `ListarLancamentosResponse` (`total_count`, `page`, `size`, `total_pages`); no REST vêm nos headers `X-Total-Count`, `X-Page`, `X-Size`, `X-Total-Pages`.
  - Filtro `categoria` agora é **insensível a acentos e maiúsculas** (`"alimentacao"` encontra `"Alimentação"`).
- **Consultas unitárias (botões inline de edição por ID):**
  - `ObterUsuario` / `GET /api/v1/usuarios/me`
  - `BuscarLancamentoPorId` / `GET /api/v1/lancamentos/{id}`
  - `BuscarCompromissoPorId` / `GET /api/v1/compromissos-recorrentes/{id}`
- **Compromissos com filtro de inativos, ordenação e visão de dívida:**
  - Novo RPC `ListarCompromissos` (`ativo?`, `incluir_inativos`) espelhando `GET /api/v1/compromissos-recorrentes?ativo=&incluirInativos=` (mantendo `ListarCompromissosAtivos` por retrocompatibilidade), sempre ordenado por `dia_vencimento ASC`.
  - Novos campos em `CompromissoResponse`: `valor_total_restante_centavos`, `parcela_atual`, `data_termino_prevista`, `liquidado_no_mes_atual`.
  - Em `AtualizarCompromisso` (`PUT /api/v1/compromissos-recorrentes/{id}`): alterar `parcelas_totais` ajusta `parcelas_restantes` pelo mesmo delta automaticamente, ou aceita `parcelas_restantes` opcional na mesma chamada.
- **Relatório analítico enriquecido (`ObterAnalisePeriodo` / `GET /api/v1/relatorios/analise`):**
  - Novos campos: `entradas_mensais_centavos`, `entradas_diarias_centavos`, `saidas_mensais_centavos`, `saidas_diarias_centavos` e `resumo_mensal[]` (`mes`, `entradas_centavos`, `saidas_centavos`, `fluxo_liquido_centavos`).
- **Healthcheck:** `GET /actuator/health` (REST) e `grpc.health.v1.Health` (gRPC).

---

## 3. Correção Matemática Transparente (Sem Ação Necessária no Bot)
- Corrigida a dupla contagem de lançamentos `DIARIO` em `ObterResumoDiario` (REST e gRPC). Agora `cota_diaria_base` e `saldo_diario_restante_hoje` batem **100% centavo por centavo** com `ObterAnalisePeriodo` e com o fechamento diário do `Lazy Rollover`.
