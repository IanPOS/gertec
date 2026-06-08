# Changelog

Todas as mudancas notaveis neste projeto serao documentadas neste arquivo.

O formato segue [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/),
e este projeto adere ao [Versionamento Semantico](https://semver.org/lang/pt-BR/).

## [1.1.0] - 2026-06-08

### Adicionado

- **Pre-carga de produtos em massa**: `ProductPreloader` carrega todos os codigos de barras
  e precos do Sankhya na startup e periodicamente (a cada 2h por padrao), usando queries
  paginadas de 5000 registros por pagina. Dados ficam em mapa imutavel na memoria,
  substituido atomicamente a cada ciclo — sem locks para leitura.

- **Cache 2-tier transparente**: `ProductCache` agora consulta Caffeine (TTL curto, consultas
  individuais) e depois o mapa pre-carregado (base completa). Nenhum adaptador precisou mudar.

### Alterado

- **TTL do cache aumentado**: produto 30min -> 240min, not-found 5min -> 30min
- **Novas propriedades** em `sankhya.cache`: `preload-enabled`, `preload-interval-minutes`,
  `preload-page-size`
- **Javadoc adicionado** em todas as classes de infraestrutura (lib JNA, auth, cache, config)

## [1.0.0] - 2026-06-08

### Alterado

- **Reorganizacao DDD (Hexagonal Architecture)**: toda a estrutura de pacotes foi
  migrada de organizacao tecnica (`config/`, `gertec/`, `sankhya/`, `product/`) para
  tres camadas DDD explicitas:
  - `domain/` — ports (interfaces) e eventos de dominio, sem dependencias externas
  - `application/` — casos de uso que orquestram as ports
  - `infrastructure/` — adaptadores concretos (GERTEC via JNA, Sankhya via WebClient, config Spring)

- **Linguagem ubiqua aplicada nas interfaces de dominio**:
  - `GertecService` -> `TerminalDisplay` (port de exibicao no terminal)
  - `SankhyaClient` -> `ProductRepository` (port de consulta de produto)
  - `ProductDto` -> `Product` (value object de dominio)

- **Implementacoes renomeadas para refletir a tecnologia**:
  - `GertecServiceImpl` -> `GertecTerminalDisplay`
  - `GertecServiceMock` -> `MockTerminalDisplay`
  - `SankhyaClientImpl` -> `SankhyaProductRepository`
  - `SankhyaClientStub` -> `StubProductRepository`

- **Pacote `sankhya/impl/` achatado**: interfaces e implementacoes agora
  coexistem em `infrastructure/sankhya/` (sem subpacote `impl/`)

- Documentacao atualizada: `CLAUDE.md`, `docs/STRUCTURE.md`, `README.md`

### Nao alterado

- Nenhuma mudanca de comportamento ou logica de negocio
- Profiles Spring (`dev`, `prod`, `sankhya`) continuam identicos
- Configuracoes (`application.yml`, `application-dev.yml`, `application-prod.yml`)
- Docker (`Dockerfile`, `docker-compose.yml`)
- Build (`pom.xml`)
- Lib nativa (`libs/libTCgertec_x64.so`)
- Todos os 7 testes continuam passando

## [0.0.1-SNAPSHOT] - pre-1.0.0

### Adicionado

- Integracao com terminais GERTEC (TC500/501/502/504/505) via libTCgertec_x64.so (JNA)
- Integracao com Sankhya OM via API REST (WebClient reativo)
- Autenticacao OAuth 2.0 (client_credentials) com cache de token
- Cache de produtos 3-tier (Caffeine): product, notFound, fallback
- Polling dual-protocol: 501 (nao-bloqueante) e 504 (bloqueante)
- Auto-configuracao de display time nos terminais
- Endpoint Actuator `/actuator/productcache`
- Validacao de credenciais na startup (profile sankhya)
- Docker multi-stage build com lib nativa
