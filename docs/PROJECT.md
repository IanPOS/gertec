# gertec — Documentação do Projeto

## Visão Geral

**gertec** é um servidor Spring Boot que faz a ponte entre os terminais de consulta de preços GERTEC e o ERP Sankhya OM.

```
┌─────────────────┐        TCP/IP        ┌──────────────────┐
│ Terminais GERTEC│ ◄──────────────────► │                  │
│ TC500/501/502/  │                      │   gertec    │
│ TC504/505       │                      │  (Spring Boot)   │
└─────────────────┘                      │                  │
                                         └────────┬─────────┘
                                                  │ HTTPS/REST
                                         ┌────────▼─────────┐
                                         │   Sankhya OM     │
                                         │   (ERP/API)      │
                                         └──────────────────┘
```

---

## Stack Tecnológica

| Tecnologia | Versão | Uso |
|-----------|--------|-----|
| Java | 17 | Linguagem principal |
| Spring Boot | 3.x | Framework |
| Spring WebFlux (WebClient) | 3.x | Cliente HTTP reativo para Sankhya |
| JNA (Java Native Access) | 5.14.0 | Integração com libTCgertec.so |
| Maven | 3.9+ | Build |
| Linux x64 | Ubuntu 20.04+ | Ambiente de produção obrigatório |

---

## Pré-requisitos

### Ambiente de Produção (Linux)

1. **Java 17+** instalado
2. **Biblioteca nativa** instalada:
   ```bash
   sudo cp libTCgertec_x64.so /usr/local/lib/libTCgertec.so
   echo "/usr/local/lib" | sudo tee -a /etc/ld.so.conf
   sudo ldconfig
   ```
3. **Variáveis de ambiente** configuradas (ver seção Configuração)

### Ambiente de Desenvolvimento (Windows/Mac/Linux)

1. **Java 17+** e **Maven 3.9+**
2. **IDE**: IntelliJ IDEA ou VS Code com extensão Java
3. Rodar com profile `dev` — a lib nativa é mockada automaticamente

---

## Estrutura do Projeto

```
gertec/
├── src/
│   ├── main/
│   │   ├── java/com/gertec/core/
│   │   │   ├── GertecCoreApplication.java
│   │   │   ├── config/
│   │   │   │   ├── AppConfig.java           # Beans gerais
│   │   │   │   └── WebClientConfig.java     # WebClient para Sankhya
│   │   │   ├── gertec/
│   │   │   │   ├── lib/
│   │   │   │   │   ├── LibTCGertec.java     # Interface JNA
│   │   │   │   │   └── NativeTypes.java     # Structs JNA (TabConec, Config, etc.)
│   │   │   │   ├── service/
│   │   │   │   │   ├── GertecService.java   # Interface
│   │   │   │   │   ├── GertecServiceImpl.java   # Implementação real (prod)
│   │   │   │   │   └── GertecServiceMock.java   # Mock (dev)
│   │   │   │   └── event/
│   │   │   │       ├── BarcodeEvent.java
│   │   │   │       └── CardEvent.java
│   │   │   ├── sankhya/
│   │   │   │   ├── client/
│   │   │   │   │   ├── SankhyaClient.java   # Interface
│   │   │   │   │   └── SankhyaClientImpl.java
│   │   │   │   └── dto/
│   │   │   │       ├── ProductResponse.java
│   │   │   │       └── SankhyaAuthRequest.java
│   │   │   ├── product/
│   │   │   │   └── ProductQueryService.java # Orquestra: barcode → Sankhya → terminal
│   │   │   └── api/
│   │   │       └── TerminalController.java  # REST admin (opcional)
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── application-dev.yml
│   │       └── application-prod.yml
│   └── test/
│       └── java/com/gertec/core/
│           ├── product/
│           │   └── ProductQueryServiceTest.java
│           └── sankhya/
│               └── SankhyaClientTest.java
├── docs/
│   └── PROJECT.md                           # Este arquivo
├── Manual libTCGertec.pdf
├── libTCgertec_x64.so
├── CLAUDE.md
└── pom.xml
```

---

## Configuração

### `application.yml` (base)

```yaml
spring:
  application:
    name: gertec

gertec:
  polling-interval-ms: 50   # intervalo do loop CheckCMD

sankhya:
  base-url: ${SANKHYA_BASE_URL}
  client-id: ${SANKHYA_CLIENT_ID}
  client-secret: ${SANKHYA_CLIENT_SECRET}
  token: ${SANKHYA_TOKEN}
  timeout-seconds: 5
```

### `application-dev.yml`

```yaml
spring:
  profiles:
    active: dev

sankhya:
  base-url: http://localhost:8099   # servidor Sankhya de homologação
  client-id: dev-client
  client-secret: dev-secret
  token: dev-token
```

### `application-prod.yml`

```yaml
logging:
  level:
    com.gertec: INFO
```

---

## Integração com libTCGertec

### Interface JNA

```java
// com/gertec/core/gertec/lib/LibTCGertec.java
public interface LibTCGertec extends Library {

    LibTCGertec INSTANCE = Native.load("TCgertec", LibTCGertec.class);

    // Inicialização — rodar em thread separada (bloqueante)
    int StartServer();

    // Polling de comandos — protocolo 501
    int CheckCMD(byte[] buffer);

    // Polling de comandos — protocolo 504 (TC504)
    int CheckCMD_504(IntByReference id, IntByReference cmd);

    // Receber dados TC504
    int ReceiveBAR(int id, byte[] buffer);
    int ReceiveMCR(int id, byte[] track1, byte[] track2);
    int ReceiveCHAR(int id, byte[] caractere);

    // Enviar ao display
    int SendProductPrice(int id, String name, String price);
    int SendProductNotFound(int id);
    int SendProductPriceColor(int id, int colorProd, String name, int colorPrice, String price);
    int SendText(int id, String line1, String line2, int time);
    int ClearDisp(int id, short color);

    // Tabela de terminais conectados
    void GetTabConec(NativeTypes.TabConec tabela);

    // Restart
    int SendRestart(int id);
    int Restart_504(int id);
}
```

### Comandos TC504 (cmd)

| Código | Constante | Significado |
|--------|-----------|-------------|
| 24 | `CONFIG_RECEIVED` | Configurações recebidas |
| 34 | `DISPLAY_CLEARED` | Display limpo |
| 36 | `TEXT_RECEIVED` | Texto recebido |
| 38 | `IMAGE_RECEIVED` | Imagem recebida |
| 53 | `CHAR` | Tecla pressionada |
| 69 | `MCR` | Trilhas do cartão magnético |
| 89 | `BARCODE` | Código de barras lido |
| 100 | `FILE_RECEIVED` | Arquivo recebido |
| 122 | `RESTARTED` | Terminal reiniciado |

### Service Real (prod)

```java
// com/gertec/core/gertec/service/GertecServiceImpl.java
@Service
@Profile("prod")
public class GertecServiceImpl implements GertecService {

    private final LibTCGertec lib = LibTCGertec.INSTANCE;
    private final ApplicationEventPublisher eventPublisher;

    @PostConstruct
    public void start() {
        Thread serverThread = new Thread(lib::StartServer, "gertec-server");
        serverThread.setDaemon(true);
        serverThread.start();

        Thread pollThread = new Thread(this::pollLoop, "gertec-poll");
        pollThread.setDaemon(true);
        pollThread.start();
    }

    private void pollLoop() {
        IntByReference id = new IntByReference();
        IntByReference cmd = new IntByReference();
        byte[] buffer = new byte[512];

        while (!Thread.currentThread().isInterrupted()) {
            // Protocolo 504
            if (lib.CheckCMD_504(id, cmd) == 1) {
                handle504(id.getValue(), cmd.getValue());
            }
            // Protocolo 501
            Arrays.fill(buffer, (byte) 0);
            int termId = lib.CheckCMD(buffer);
            if (termId >= 0) {
                handle501(termId, buffer);
            }
        }
    }

    private void handle504(int id, int cmd) {
        if (cmd == 89) { // BARCODE
            byte[] buf = new byte[256];
            lib.ReceiveBAR(id, buf);
            String barcode = new String(buf).trim().replace("\0", "");
            eventPublisher.publishEvent(new BarcodeEvent(id, barcode));
        }
    }

    private void handle501(int id, byte[] buffer) {
        String msg = new String(buffer).trim().replace("\0", "");
        if (msg.startsWith("+")) {
            String barcode = msg.substring(1);
            eventPublisher.publishEvent(new BarcodeEvent(id, barcode));
        }
    }

    @Override
    public void sendProductPrice(int terminalId, String name, String price) {
        lib.SendProductPrice(terminalId, name, price);
    }

    @Override
    public void sendProductNotFound(int terminalId) {
        lib.SendProductNotFound(terminalId);
    }
}
```

### Mock para Desenvolvimento

```java
// com/gertec/core/gertec/service/GertecServiceMock.java
@Service
@Profile("dev")
@Slf4j
public class GertecServiceMock implements GertecService {

    private final ApplicationEventPublisher eventPublisher;

    // Simula um barcode a cada 10s para facilitar testes
    @Scheduled(fixedDelay = 10_000)
    public void simulateBarcode() {
        log.info("[MOCK] Simulando leitura de barcode");
        eventPublisher.publishEvent(new BarcodeEvent(1, "7891234560001"));
    }

    @Override
    public void sendProductPrice(int terminalId, String name, String price) {
        log.info("[MOCK] Terminal {} → {} - {}", terminalId, name, price);
    }

    @Override
    public void sendProductNotFound(int terminalId) {
        log.info("[MOCK] Terminal {} → Produto não encontrado", terminalId);
    }
}
```

---

## Integração com Sankhya OM

### Autenticação

A API Sankhya OM usa autenticação via token JWT. O fluxo é:

1. `POST /mge/service.sbr?serviceName=MobileLoginSP.login` com AppKey, usuário e senha
2. Receber `bearerToken` na resposta
3. Usar o token em todas as chamadas subsequentes no header `Authorization: Bearer <token>`

O token tem validade de sessão — implementar renovação automática em caso de 401.

### Consulta de Produto por Código de Barras

```
POST /mge/service.sbr?serviceName=DbExplorerSP.loadRecords
```

Body (JSON Sankhya):
```json
{
  "serviceName": "DbExplorerSP.loadRecords",
  "requestBody": {
    "dataSet": {
      "rootEntity": "Produto",
      "includePresentationFields": "N",
      "offsetPage": "0",
      "criteria": {
        "expression": {
          "$": "this.CODVOL = '${barcode}'"
        }
      },
      "entity": {
        "fieldset": {
          "list": "DESCRPROD,VLRVENDA,CODPROD"
        }
      }
    }
  }
}
```

### SankhyaClient

```java
// com/gertec/core/sankhya/client/SankhyaClientImpl.java
@Component
public class SankhyaClientImpl implements SankhyaClient {

    private final WebClient webClient;
    private final SankhyaProperties props;
    private String bearerToken;

    @Override
    public Mono<ProductResponse> findProductByBarcode(String barcode) {
        return webClient.post()
            .uri("/mge/service.sbr?serviceName=DbExplorerSP.loadRecords")
            .header("Authorization", "Bearer " + bearerToken)
            .bodyValue(buildProductQuery(barcode))
            .retrieve()
            .onStatus(HttpStatus.UNAUTHORIZED::equals, r -> renewTokenAndRetry())
            .bodyToMono(SankhyaResponse.class)
            .map(this::mapToProduct);
    }
}
```

### DTO de Produto

```java
public record ProductResponse(
    String code,
    String description,
    BigDecimal price
) {}
```

---

## Fluxo Principal de Consulta

```
Terminal lê barcode
        │
        ▼
BarcodeEvent publicado
        │
        ▼
ProductQueryService.onBarcodeEvent(event)
        │
        ├──► SankhyaClient.findProductByBarcode(barcode)
        │           │
        │    ┌──────┴──────┐
        │    │ encontrado  │ não encontrado
        │    ▼             ▼
        │  sendProductPrice  sendProductNotFound
        │  (terminalId,      (terminalId)
        │   nome, preco)
        │
        ▼
Terminal exibe na tela
```

### ProductQueryService

```java
@Service
@Slf4j
public class ProductQueryService {

    private final GertecService gertecService;
    private final SankhyaClient sankhyaClient;

    @EventListener
    public void onBarcodeEvent(BarcodeEvent event) {
        sankhyaClient.findProductByBarcode(event.barcode())
            .subscribe(
                product -> gertecService.sendProductPrice(
                    event.terminalId(),
                    product.description(),
                    formatPrice(product.price())
                ),
                error -> {
                    log.error("Erro ao consultar Sankhya: {}", error.getMessage());
                    gertecService.sendProductNotFound(event.terminalId());
                },
                () -> gertecService.sendProductNotFound(event.terminalId())
            );
    }

    private String formatPrice(BigDecimal price) {
        return "R$ " + price.setScale(2, RoundingMode.HALF_UP).toString().replace(".", ",");
    }
}
```

---

## pom.xml (dependências principais)

```xml
<dependencies>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-webflux</artifactId>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-web</artifactId>
    </dependency>
    <dependency>
        <groupId>net.java.dev.jna</groupId>
        <artifactId>jna</artifactId>
        <version>5.14.0</version>
    </dependency>
    <dependency>
        <groupId>org.springframework.boot</groupId>
        <artifactId>spring-boot-starter-test</artifactId>
        <scope>test</scope>
    </dependency>
</dependencies>
```

---

## Deploy em Produção (Linux)

```bash
# 1. Instalar a lib nativa
sudo cp libTCgertec_x64.so /usr/local/lib/libTCgertec.so
sudo ldconfig

# 2. Configurar variáveis de ambiente
export SANKHYA_BASE_URL=https://api.sankhya.com.br/gateway/v1
export SANKHYA_CLIENT_ID=seu_client_id
export SANKHYA_CLIENT_SECRET=seu_client_secret
export SANKHYA_TOKEN=seu_token_gateway

# 3. Build e execução
mvn clean package -DskipTests
java -jar -Dspring.profiles.active=prod target/gertec-1.0.0.jar
```

### Recomendação: rodar como serviço systemd

```ini
# /etc/systemd/system/gertec.service
[Unit]
Description=gertec
After=network.target

[Service]
User=gertec
EnvironmentFile=/etc/gertec/env
ExecStart=/usr/bin/java -jar /opt/gertec/gertec.jar --spring.profiles.active=prod
Restart=always
RestartSec=10

[Install]
WantedBy=multi-user.target
```

---

## Checklist para Iniciar o Desenvolvimento

- [ ] Java 17 instalado (`java -version`)
- [ ] Maven 3.9+ instalado (`mvn -version`)
- [ ] Criar o projeto Spring Boot (`spring init` ou via IDE)
- [ ] Adicionar dependências JNA e WebFlux no `pom.xml`
- [ ] Criar estrutura de pacotes conforme definido
- [ ] Implementar `LibTCGertec` (interface JNA)
- [ ] Implementar `GertecServiceMock` (para dev no Windows)
- [ ] Implementar `SankhyaClient` com autenticação
- [ ] Implementar `ProductQueryService` (orquestrador)
- [ ] Testar fluxo completo com mock + Sankhya de homologação
- [ ] Testar em Linux com a lib real (`libTCgertec_x64.so`)
- [ ] Configurar serviço systemd em produção
