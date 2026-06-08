# Estrutura do Projeto — Domain-Driven Design

## Arquitetura

O projeto segue **Hexagonal Architecture (Ports & Adapters)** com tres camadas DDD:

```
┌─────────────────────────────────────────────────┐
│                  Application                     │
│            (casos de uso / orquestracao)          │
│                                                   │
│  ProductQueryService                              │
│    BarcodeEvent -> ProductRepository -> Display   │
└──────────────┬──────────────┬────────────────────┘
               │              │
       ┌───────▼───┐   ┌─────▼──────┐
       │  Domain   │   │  Domain    │
       │  product/ │   │  terminal/ │
       │           │   │            │
       │ Product   │   │ Terminal   │
       │ Product   │   │  Display   │
       │ Repository│   │ Barcode    │
       │           │   │  Event     │
       └───────┬───┘   └─────┬──────┘
               │              │
┌──────────────▼──────────────▼────────────────────┐
│                Infrastructure                     │
│              (adaptadores concretos)              │
│                                                   │
│  sankhya/              gertec/                    │
│    SankhyaProduct        GertecTerminal           │
│      Repository            Display                │
│    SankhyaAuth           MockTerminal             │
│      ServiceImpl           Display                │
│    DbExplorerService     lib/ (JNA)               │
│    ProductCache                                   │
│    ProductPreloader                               │
│                                                   │
│  config/                                          │
│    GertecProperties, SankhyaProperties, etc.      │
└───────────────────────────────────────────────────┘
```

---

## Arvore de Pacotes

```
br.com.ianpos.gertec
├── Application.java                           # Ponto de entrada Spring Boot
│
├── domain/                                    # Camada de dominio (zero deps externas)
│   ├── product/
│   │   ├── Product.java                       # Value object: codigo, descricao, preco
│   │   └── ProductRepository.java             # Port de saida: busca produto por barcode
│   └── terminal/
│       ├── TerminalDisplay.java               # Port de saida: envia dados ao display
│       ├── BarcodeEvent.java                  # Evento: codigo de barras lido
│       └── CardEvent.java                     # Evento: cartao magnetico lido
│
├── application/                               # Camada de aplicacao (casos de uso)
│   └── ProductQueryService.java               # BarcodeEvent -> ProductRepository -> TerminalDisplay
│
└── infrastructure/                            # Camada de infraestrutura (adaptadores)
    ├── gertec/                                # Adaptador: terminais GERTEC
    │   ├── GertecTerminalDisplay.java         # @Profile("prod") — lib real via JNA
    │   ├── MockTerminalDisplay.java           # @Profile("dev")  — simula barcode a cada 15s
    │   └── lib/                               # Bindings JNA (nao usar fora deste pacote)
    │       ├── LibTCGertec.java               #   Interface JNA completa
    │       ├── NativeTypes.java               #   Structs nativas (TabConec, Config, etc.)
    │       ├── GertecCmd.java                 #   Constantes de comando (89=BARCODE, etc.)
    │       └── GertecColor.java               #   Constantes de cor (0=Branco, etc.)
    ├── sankhya/                               # Adaptador: ERP Sankhya OM
    │   ├── SankhyaProductRepository.java      # @Profile("sankhya") — consulta via DbExplorer
    │   ├── StubProductRepository.java         # @Profile("!sankhya") — mock para dev/teste
    │   ├── SankhyaAuthService.java            # Interface de autenticacao OAuth 2.0
    │   ├── SankhyaAuthServiceImpl.java        # client_credentials flow
    │   ├── DbExplorerService.java             # Interface para queries SQL
    │   ├── DbExplorerServiceImpl.java         # POST DbExplorerSP.executeQuery
    │   ├── DbExplorerServiceStub.java         # Stub com dados fixos
    │   ├── SqlValidator.java                  # Validacao de SQL read-only
    │   ├── ProductCache.java                  # Cache 2-tier: Caffeine + mapa pre-carregado
    │   ├── ProductPreloader.java              # @Profile("sankhya") — pre-carga paginada em massa
    │   ├── ProductCacheEndpoint.java          # Actuator: /actuator/productcache
    │   └── dto/                               # DTOs especificos do Sankhya
    │       ├── SankhyaServiceRequest.java
    │       ├── SankhyaServiceResponse.java
    │       ├── DbExplorerResult.java
    │       └── FieldMetadata.java
    └── config/                                # Configuracao Spring
        ├── GertecProperties.java              # gertec.*
        ├── SankhyaProperties.java             # sankhya.* (OAuth 2.0)
        ├── ProductCacheProperties.java        # sankhya.cache.*
        ├── SankhyaCredentialValidator.java    # Valida credenciais na startup
        └── WebClientConfig.java               # Bean WebClient
```

---

## Regras de Organizacao

### `domain/`
- **Zero dependencias** de framework, infraestrutura ou bibliotecas externas.
- Contem apenas interfaces (ports), value objects e eventos de dominio.
- Usa linguagem ubiqua: `Product`, `ProductRepository`, `TerminalDisplay` — sem mencionar tecnologias.

### `application/`
- Casos de uso que **orquestram** as portas de dominio.
- Depende apenas de `domain/` — nunca de `infrastructure/`.
- Nao conhece JNA, WebClient, Caffeine ou qualquer detalhe de implementacao.

### `infrastructure/`
- Implementacoes concretas das portas de dominio.
- Cada subpacote agrupa uma integracao: `gertec/` (terminais), `sankhya/` (ERP), `config/` (Spring).
- Nomes das implementacoes incluem a tecnologia: `GertecTerminalDisplay`, `SankhyaProductRepository`.
- `lib/` dentro de `gertec/` e `dto/` dentro de `sankhya/` sao detalhes internos do adaptador.

---

## Como adicionar uma nova integracao

1. Definir a **port** em `domain/` (interface com linguagem de negocio)
2. Criar o **adaptador** em `infrastructure/<nome>/` (implementacao concreta)
3. Se precisar de propriedades: adicionar record em `infrastructure/config/`
4. Se emitir eventos: adicionar record em `domain/` no contexto adequado
5. Nunca criar dependencia circular entre adaptadores

---

## Profiles

| Profile(s) | TerminalDisplay | ProductRepository | Uso |
|------------|-----------------|-------------------|-----|
| `dev` | `MockTerminalDisplay` | `StubProductRepository` | Dev local (Windows/Mac) |
| `prod` | `GertecTerminalDisplay` | `StubProductRepository` | Teste com terminal fisico |
| `prod,sankhya` | `GertecTerminalDisplay` | `SankhyaProductRepository` | Producao completa |
