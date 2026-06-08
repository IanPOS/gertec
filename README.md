# gertec

Middleware Spring Boot (Java 21) que conecta terminais de consulta de preco **GERTEC** (TC500/501/502/504/505) ao ERP **Sankhya OM**.

## Arquitetura

O projeto segue **Domain-Driven Design** com Hexagonal Architecture (Ports & Adapters):

```
                    ┌──────────────────────┐
                    │     Application      │
                    │  ProductQueryService  │
                    └────┬────────────┬────┘
                         │            │
                  ┌──────▼──┐  ┌──────▼──────┐
                  │ Domain  │  │   Domain    │
                  │ product │  │  terminal   │
                  │         │  │             │
                  │ Product │  │ Terminal    │
                  │ Product │  │  Display    │
                  │ Repo.   │  │ BarcodeEvent│
                  └────┬────┘  └──────┬──────┘
                       │              │
            ┌──────────▼──────────────▼──────────┐
            │          Infrastructure             │
            │                                     │
            │  sankhya/          gertec/           │
            │  (Sankhya OM)      (libTCgertec)    │
            │                                     │
            │  config/                            │
            │  (Spring beans)                     │
            └─────────────────────────────────────┘
```

### Camadas

| Camada | Pacote | Responsabilidade |
|--------|--------|------------------|
| **Domain** | `domain.product`, `domain.terminal` | Ports (interfaces), value objects e eventos de dominio. Zero dependencias externas. |
| **Application** | `application` | Casos de uso que orquestram as ports de dominio. |
| **Infrastructure** | `infrastructure.gertec`, `infrastructure.sankhya`, `infrastructure.config` | Adaptadores concretos: JNA, WebClient, Caffeine, Spring Config. |

### Fluxo principal

```
Terminal le barcode
  -> BarcodeEvent (domain)
  -> ProductQueryService (application)
  -> ProductRepository.findProductByBarcode() (domain port)
  -> SankhyaProductRepository (infrastructure - Sankhya OM)
  -> TerminalDisplay.sendProductPrice() (domain port)
  -> GertecTerminalDisplay (infrastructure - libTCgertec)
```

## Profiles

| Profile(s) | TerminalDisplay | ProductRepository | Quando usar |
|------------|-----------------|-------------------|-------------|
| `dev` | `MockTerminalDisplay` | `StubProductRepository` | Dev local (Windows/Mac) |
| `prod` | `GertecTerminalDisplay` | `StubProductRepository` | Teste com terminal fisico (Docker) |
| `prod,sankhya` | `GertecTerminalDisplay` | `SankhyaProductRepository` | Producao completa |

## Quick start

### Desenvolvimento local

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

### Docker (terminal fisico + Sankhya)

```bash
# Configurar credenciais OAuth 2.0 no .env (ver .env.example)
docker compose up --build
```

### Testes

```bash
mvn test
```

## Variaveis de ambiente (producao)

```
SANKHYA_BASE_URL=https://api.sankhya.com.br/gateway/v1
SANKHYA_CLIENT_ID=<client_id>
SANKHYA_CLIENT_SECRET=<client_secret>
SANKHYA_TOKEN=<token>
```

## Documentacao

- [Estrutura DDD detalhada](docs/STRUCTURE.md)
- [Arquitetura e deploy](docs/PROJECT.md)
- [API da lib nativa](docs/API_REFERENCE.md)
- [Changelog](CHANGELOG.md)
