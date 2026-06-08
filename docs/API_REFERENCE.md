# libTCGertec — Referência Completa da API

Fonte: Manual libTCGertec.pdf (REV. 05)
Biblioteca: `libTCgertec_x64.so` (Linux x64)
Header: `libTCgertec.h`

---

## Índice

1. [Inicialização](#1-inicialização)
2. [Recebendo Comandos dos Terminais](#2-recebendo-comandos-dos-terminais)
3. [Recebendo Dados (TC504)](#3-recebendo-dados-tc504)
4. [Funções Diversas](#4-funções-diversas)
5. [Pedindo / Recebendo Configurações](#5-pedindo--recebendo-configurações)
6. [Enviando Configurações para os Terminais](#6-enviando-configurações-para-os-terminais)
7. [Comandos para o Display](#7-comandos-para-o-display)
8. [Reiniciando os Terminais](#8-reiniciando-os-terminais)
9. [Funções Extras para o TC504](#9-funções-extras-para-o-tc504)
10. [Estruturas de Dados](#10-estruturas-de-dados)
11. [Tabela de Comandos TC504](#11-tabela-de-comandos-tc504)
12. [Tabela de Cores](#12-tabela-de-cores)
13. [Compatibilidade por Modelo](#13-compatibilidade-por-modelo)
14. [Interface JNA Completa (Java)](#14-interface-jna-completa-java)

---

## 1. Inicialização

### `StartServer`

```c
int StartServer()
```

**Função:** Inicia todo o controle de conexão dos terminais. Deve ser a **primeira função chamada**. Gerencia automaticamente as conexões sem intervenção do servidor.

**Retorno:** _(sem retorno significativo)_

> **OBRIGATÓRIO:** Executar em processo/thread paralela — esta função é bloqueante.

```java
// Java — rodar em thread dedicada
Thread t = new Thread(lib::StartServer, "gertec-server");
t.setDaemon(true);
t.start();
```

**Compatibilidade:** Todos os modelos (TC500, TC501, TC502, TC504, TC505, Busca Preço)

---

## 2. Recebendo Comandos dos Terminais

### `CheckCMD` — Protocolo GERTEC 501

```c
int CheckCMD(char *buffer)
```

**Função:** Verifica se algum terminal enviou algum comando (código de barras, imagem, etc.).

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `buffer` | `char*` | String que receberá a informação enviada pelo terminal |

**Valores possíveis em `buffer`:**

| Valor | Significado |
|-------|-------------|
| `#img_ok` | Terminal recebeu a imagem com sucesso |
| `#img_error` | Erro ao enviar alguma imagem |
| `#restartsoft_ok` | Terminal foi reiniciado |
| `+<dados>` | Dados do código de barras lido (ex: `+7891234560001`) |
| `<tipo_terminal>` | Tipo do terminal que acabou de se conectar (apenas terminais com suporte a imagem) |

**Retorno:**

| Valor | Significado |
|-------|-------------|
| `>= 0` | ID do terminal que enviou o comando |
| `-1` | Nenhum comando enviado por nenhum terminal |

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

### `CheckCMD_504` — Protocolo GERTEC 504

```c
int CheckCMD_504(int *ID, int *cmd)
```

**Função:** Verifica se algum terminal TC504 enviou algum comando.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int*` | Recebe o ID do terminal que enviou a mensagem |
| `cmd` | `int*` | Recebe o código do comando enviado (ver tabela de comandos) |

**Retorno:**

| Valor | Significado |
|-------|-------------|
| `1` | Algum terminal enviou um comando |
| `0` | Nenhum terminal tem comandos a enviar |

**Compatibilidade:** TC504 exclusivamente

> **IMPORTANTE:** Colocar dentro de processo paralelo ou Timer — nunca na thread principal.

```java
// Java
IntByReference id = new IntByReference();
IntByReference cmd = new IntByReference();
if (lib.CheckCMD_504(id, cmd) == 1) {
    // tratar id.getValue() e cmd.getValue()
}
```

---

## 3. Recebendo Dados (TC504)

### `ReceiveBAR`

```c
int ReceiveBAR(int ID, char *Buffer)
```

**Função:** Recebe o código de barras lido pelo terminal. Chamar após receber o comando `89` (BARCODE) via `CheckCMD_504`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `Buffer` | `char*` | String que receberá o código de barras |

**Retorno:**

| Valor | Significado |
|-------|-------------|
| `0` | OK |
| `1` | Terminal não existe |

**Compatibilidade:** TC504

---

### `ReceiveMCR`

```c
int ReceiveMCR(int ID, char *Track1, char *Track2)
```

**Função:** Recebe as trilhas do cartão magnético lido pelo terminal. Chamar após receber o comando `69` (MCR) via `CheckCMD_504`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `Track1` | `char*` | String que receberá os dados da trilha 1 |
| `Track2` | `char*` | String que receberá os dados da trilha 2 |

**Retorno:**

| Valor | Significado |
|-------|-------------|
| `0` | OK |
| `1` | Terminal não existe |

**Compatibilidade:** TC504

---

### `ReceiveCHAR`

```c
int ReceiveCHAR(int ID, char *caractere)
```

**Função:** Recebe a tecla pressionada no terminal. Chamar após receber o comando `53` (CHAR) via `CheckCMD_504`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `caractere` | `char*` | Ponteiro para um caractere — receberá `a`, `b`, `c` ou `d` |

**Retorno:**

| Valor | Significado |
|-------|-------------|
| `0` | OK |
| `1` | Terminal não existe |

**Compatibilidade:** TC504

---

## 4. Funções Diversas

### `Inet_addr`

```c
unsigned long Inet_addr(char *ip)
```

**Função:** Converte uma string com número IP (formato `"192.168.1.100"`) para um inteiro `unsigned long`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ip` | `char*` | String com o número IP no formato ponto-decimal |

**Retorno:** Número IP no formato inteiro (`unsigned long`)

---

### `Inet_ntoa`

```c
char *Inet_ntoa(unsigned long ip)
```

**Função:** Converte um número IP no formato inteiro para string ponto-decimal. Inverso de `Inet_addr`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ip` | `unsigned long` | Número IP em formato inteiro |

**Retorno:** String contendo o número IP (ex: `"192.168.1.100"`)

---

### `GetTabConec`

```c
void GetTabConec(TabConec *tabela)
```

**Função:** Preenche a estrutura `TabConec` com informações de todos os terminais conectados no momento.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `tabela` | `TabConec*` | Ponteiro para estrutura que receberá as informações |

> **ATENÇÃO:** Não altere o tamanho nem a quantidade de campos da estrutura `TabConec`.

**Compatibilidade:** Todos os modelos

---

## 5. Pedindo / Recebendo Configurações

> **FLUXO PADRÃO:** Sempre chamar primeiro a função `SendGet*` (que solicita ao terminal) e depois a função `Get*` (que lê o valor armazenado na lib).

### Protocolo GERTEC 501 — TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendGetConfig`

```c
int SendGetConfig(int ID)
```

**Função:** Pede para o terminal enviar suas configurações gerais. A informação fica armazenada na lib até ser lida com `GetConfig`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetConfig`

```c
int GetConfig(int ID, Config *conf)
```

**Função:** Após `SendGetConfig`, lê as configurações recebidas do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `conf` | `Config*` | Ponteiro para estrutura que receberá as configurações |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendGetParamConfig`

```c
int SendGetParamConfig(int ID)
```

**Função:** Pede para o terminal enviar os parâmetros de rede. A informação fica armazenada na lib até ser lida com `GetParamConfig`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetParamConfig`

```c
int GetParamConfig(int ID, PARAMConfig *param)
```

**Função:** Após `SendGetParamConfig`, lê os parâmetros de rede do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `param` | `PARAMConfig*` | Ponteiro para estrutura que receberá os parâmetros |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendGetUpdConfig`

```c
int SendGetUpdConfig(int ID)
```

**Função:** Pede para o terminal enviar informações de configuração de atualização. A informação fica armazenada na lib até ser lida com `GetUpdConfig`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetUpdConfig`

```c
int GetUpdConfig(int ID, UPDConfig *upd)
```

**Função:** Após `SendGetUpdConfig`, lê as configurações de atualização do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `upd` | `UPDConfig*` | Ponteiro para estrutura que receberá as configurações |

**Retorno:** `0` = OK / `1` = terminal não existe

---

### Protocolo GERTEC 504 — TC504

---

#### `SendGetSetup_504`

```c
int SendGetSetup_504(int ID)
```

**Função:** Pede para o terminal TC504 enviar suas configurações. A informação fica armazenada na lib até ser lida com `GetSetup_504`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetSetup_504`

```c
int GetSetup_504(int ID, ARG_SETUP_TCP *setup)
```

**Função:** Após `SendGetSetup_504`, lê as configurações do terminal TC504.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `setup` | `ARG_SETUP_TCP*` | Ponteiro para estrutura que receberá as configurações |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendGetListMedias`

```c
int SendGetListMedias(int ID)
```

**Função:** Pede para o terminal TC504 enviar a lista de mídias da memória interna. A informação fica armazenada na lib até ser lida com `GetListMedias`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetListMedias`

```c
int GetListMedias(int ID, char *bufferMedias)
```

**Função:** Após `SendGetListMedias`, lê a lista de mídias da memória interna do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `bufferMedias` | `char*` | String que receberá a lista de mídias |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendGetMediasConf`

```c
int SendGetMediasConf(int ID)
```

**Função:** Pede para o terminal enviar a lista de configuração de propagandas de mídias. A informação fica armazenada na lib até ser lida com `GetMediasConf`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetMediasConf`

```c
int GetMediasConf(int ID, char *bufferMediasConf)
```

**Função:** Após `SendGetMediasConf`, lê a lista de configuração de propagandas do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `bufferMediasConf` | `char*` | String que receberá a lista de configuração de propagandas |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendGetStatusAudio`

```c
int SendGetStatusAudio(int ID)
```

**Função:** Pede para o terminal o status do áudio. A informação fica armazenada na lib até ser lida com `GetStatusAudio`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetStatusAudio`

```c
int GetStatusAudio(int ID, int *statusAudio)
```

**Função:** Após `SendGetStatusAudio`, lê o status do áudio do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `statusAudio` | `int*` | Ponteiro que receberá o status do áudio |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendGetHttpConf`

```c
int SendGetHttpConf(int ID)
```

**Função:** Pede para o terminal enviar as configurações HTTP. A informação fica armazenada na lib até ser lida com `GetHttpConf`.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `GetHttpConf`

```c
int GetHttpConf(int ID, HttpConfig *httpConf)
```

**Função:** Após `SendGetHttpConf`, lê as configurações HTTP do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `httpConf` | `HttpConfig*` | Ponteiro para estrutura que receberá as configurações HTTP |

**Retorno:** `0` = OK / `1` = terminal não existe

---

## 6. Enviando Configurações para os Terminais

> **REGRA DE OURO:** Sempre leia as configurações atuais antes de enviar novas. Nunca envie campos em branco — o terminal sobrescreverá com vazio e perderá as configurações anteriores.

> Após enviar configurações, sempre reinicie o terminal para as alterações serem aplicadas.

### Protocolo GERTEC 501 — TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendConfig`

```c
int SendConfig(int ID, Config conf)
```

**Função:** Envia para o terminal as novas configurações gerais.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `conf` | `Config` | Estrutura com as novas configurações (ver estrutura `Config`) |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendParamConfig`

```c
int SendParamConfig(int ID, PARAMConfig param)
```

**Função:** Envia para o terminal os novos parâmetros de rede.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `param` | `PARAMConfig` | Estrutura com os novos parâmetros (ver estrutura `PARAMConfig`) |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendUpdConfig`

```c
int SendUpdConfig(int ID, UPDConfig upd)
```

**Função:** Envia para o terminal as novas configurações de atualização.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `upd` | `UPDConfig` | Estrutura com as novas configurações de atualização (ver estrutura `UPDConfig`) |

**Retorno:** `0` = OK / `1` = terminal não existe

---

### Protocolo GERTEC 504 — TC504

---

#### `SendSetup_504`

```c
int SendSetup_504(int ID, ARG_SETUP_TCP setup)
```

**Função:** Envia para o terminal TC504 as novas configurações.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `setup` | `ARG_SETUP_TCP` | Estrutura com as novas configurações (ver estrutura `ARG_SETUP_TCP`) |

**Retorno:** `0` = OK / `1` = terminal não existe

---

#### `SendMedias`

```c
int SendMedias(int ID, char *fileName, char *bufferFile, int size)
```

**Função:** Envia uma mídia para a memória interna do terminal TC504.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `fileName` | `char*` | Nome e extensão da mídia (`.bmp` ou `.jpeg`) |
| `bufferFile` | `char*` | Buffer com o conteúdo da mídia |
| `size` | `int` | Tamanho da mídia em bytes |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `RemoveMedias`

```c
int RemoveMedias(int ID, char *medias)
```

**Função:** Remove uma mídia específica da memória interna do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `medias` | `char*` | Nome e extensão da mídia a remover (`.bmp` ou `.jpeg`) |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `RemoveAllMedias`

```c
int RemoveAllMedias(int ID)
```

**Função:** Remove todas as mídias da memória interna do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `SendMediasConf`

```c
int SendMediasConf(int ID, char *mediasConf)
```

**Função:** Envia para o terminal a lista de configuração de propagandas de mídias.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `mediasConf` | `char*` | String com a lista de propagandas |

**Formato da string `mediasConf`:**
```
\nmedia_0=test1.jpg|1|1|\n
```
Padrão: `\nmedia_<indice>=<nome_midia>|<tempo_exibicao>|<loop>|\n`

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

## 7. Comandos para o Display

### Protocolo GERTEC 501 — TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendText`

```c
int SendText(int ID, char *line1, char *line2, int time)
```

**Função:** Envia um texto para ser exibido no display do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `line1` | `char*` | Texto da linha 1 do display |
| `line2` | `char*` | Texto da linha 2 do display |
| `time` | `int` | Tempo em segundos que a mensagem ficará na tela |

**Retorno:** `0` = OK / `1` = terminal não existe

> Se `line1` e `line2` forem vazios (`""`), o terminal limpa o display e o buffer interno — útil para evitar resíduos do texto anterior.

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendProductPrice`

```c
int SendProductPrice(int ID, char *name, char *price)
```

**Função:** Envia nome e preço do produto para exibição no terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `name` | `char*` | Primeira linha — normalmente a descrição do produto |
| `price` | `char*` | Segunda linha — normalmente o preço |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendProductPriceColor`

```c
int SendProductPriceColor(int ID, int colorProd, char *name, int colorPrice, char *price)
```

**Função:** Envia nome e preço do produto com controle de cor de cada campo.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `colorProd` | `int` | Cor do texto do nome do produto (ver tabela de cores) |
| `name` | `char*` | Descrição do produto |
| `colorPrice` | `int` | Cor do texto do preço (ver tabela de cores) |
| `price` | `char*` | Preço do produto |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendProductNotFound`

```c
int SendProductNotFound(int ID)
```

**Função:** Envia a mensagem padrão de "produto não encontrado" para o terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendProductNotFoundColor`

```c
int SendProductNotFoundColor(int ID, int color)
```

**Função:** Envia a mensagem de "produto não encontrado" com cor de texto selecionável.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `color` | `int` | Cor do texto (ver tabela de cores) |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendImageFromFile`

```c
int SendImageFromFile(int ID, char *filename, int width, int height, int div, int index, int loop, int pause)
```

**Função:** Envia uma imagem (GIF animado ou BMP) para o terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `filename` | `char*` | Nome do arquivo de imagem |
| `width` | `int` | Largura do display — usar `128` |
| `height` | `int` | Altura do display — usar `64` |
| `div` | `int` | Sempre usar `8` |
| `index` | `int` | Número da imagem (qualquer valor > 0 se ficará em loop) |
| `loop` | `int` | `> 0` = entra no loop de propagandas / `0` = não entra |
| `pause` | `int` | Tempo em que a imagem ficará exposta na tela |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendImageGifFromFile`

```c
int SendImageGifFromFile(int ID, char *filename, int mode, int loop, int pause)
```

**Função:** Envia uma imagem GIF animado para o terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `filename` | `char*` | Nome do arquivo GIF |
| `mode` | `int` | Modo da imagem (ver tabela abaixo) |
| `loop` | `int` | `> 0` = entra no loop de propagandas / `0` = não entra |
| `pause` | `int` | Tempo de exibição na tela |

**Valores do parâmetro `mode`:**

| Valor | Significado |
|-------|-------------|
| `0` | Imagem instantânea |
| `1` | Loop de imagens |
| `254` | Imagem de consulta de preço (só funciona após receber evento de código de barras) |
| `255` | Limpar loop de imagens |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendImageBmpJpgPrice`

```c
int SendImageBmpJpgPrice(int ID, char *filename, int loop, int pause)
```

**Função:** Envia uma imagem `.jpeg` ou `.bmp` como resposta à leitura de código de barras.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `filename` | `char*` | Nome do arquivo (`.jpeg` ou `.bmp`) |
| `loop` | `int` | `> 0` = entra no loop de propagandas / `0` = não entra |
| `pause` | `int` | Tempo de exibição na tela |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendImageBmpJpgFromFile`

```c
int SendImageBmpJpgFromFile(int ID, char *filename, int mode, int loop, int pause)
```

**Função:** Envia uma imagem `.jpeg` ou `.bmp` para o terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `filename` | `char*` | Nome do arquivo (`.jpeg` ou `.bmp`) |
| `mode` | `int` | Modo da imagem — mesmos valores de `SendImageGifFromFile` |
| `loop` | `int` | `> 0` = entra no loop de propagandas / `0` = não entra |
| `pause` | `int` | Tempo de exibição na tela |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendAudioPrice`

```c
int SendAudioPrice(int ID, char *filename, char *prodName, char *prodPrice, int duration, int volume)
```

**Função:** Envia áudio com a consulta do produto (descrição e preço) para o terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `filename` | `char*` | Caminho do arquivo de áudio |
| `prodName` | `char*` | Primeira linha — descrição do produto |
| `prodPrice` | `char*` | Segunda linha — preço do produto |
| `duration` | `int` | Duração do áudio em segundos (entre 2 e 7) |
| `volume` | `int` | Volume (ver tabela de volume) |

**Tabela de volume:**

| Valor | Nível |
|-------|-------|
| `0` | Baixo |
| `1` | Médio |
| `2` | Alto |
| `3` | Muito Alto |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

#### `SendAudioPriceColor`

```c
int SendAudioPriceColor(int ID, char *filename, int colorProd, char *prodName, int colorPrice, char *prodPrice, int duration, int volume)
```

**Função:** Envia áudio com a consulta do produto com controle de cor de cada campo.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `filename` | `char*` | Caminho do arquivo de áudio |
| `colorProd` | `int` | Cor do nome do produto (ver tabela de cores) |
| `prodName` | `char*` | Descrição do produto |
| `colorPrice` | `int` | Cor do preço do produto (ver tabela de cores) |
| `prodPrice` | `char*` | Preço do produto |
| `duration` | `int` | Duração do áudio em segundos (entre 2 e 7) |
| `volume` | `int` | Volume: 0=Baixo, 1=Médio, 2=Alto, 3=Muito Alto |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

### Protocolo GERTEC 504 — TC504

---

#### `ClearDisp`

```c
int ClearDisp(int ID, unsigned short color)
```

**Função:** Preenche a tela do terminal com uma cor selecionada.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `color` | `unsigned short` | Cor em Hexadecimal para preencher o display |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `SendText_504`

```c
int SendText_504(int ID, ARG_DISPLAY_TEXT text)
```

**Função:** Envia um texto para ser exibido no terminal TC504 com controle de posição, fonte, tamanho e cor.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `text` | `ARG_DISPLAY_TEXT` | Estrutura com todas as informações de exibição (ver estrutura `ARG_DISPLAY_TEXT`) |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `SendImage_504`

```c
int SendImage_504(int ID, char *Paleta, char *Imagem)
```

**Função:** Envia uma imagem para ser mostrada na tela do terminal TC504.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `Paleta` | `char*` | String de **786 bytes** contendo a paleta de cores usada para montar a imagem |
| `Imagem` | `char*` | String de **768.000 bytes** contendo as informações de cada pixel da imagem |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `LoadImage`

```c
int LoadImage(int ID, int Frame)
```

**Função:** Mostra na tela uma das "pré-images" armazenadas na memória interna do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `Frame` | `int` | Número da imagem pré-carregada a ser exibida |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `SetTime`

```c
int SetTime(int ID, unsigned short time)
```

**Função:** Configura o tempo que textos e imagens ficarão na tela.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `time` | `unsigned short` | Tempo em segundos que as informações ficarão na tela |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `StartLoop`

```c
int StartLoop(int ID)
```

**Função:** Inicia o loop de propagandas no terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

#### `StopLoop`

```c
int StopLoop(int ID)
```

**Função:** Para o loop de propagandas no terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

## 8. Reiniciando os Terminais

### `SendRestart` — Protocolo 501

```c
int SendRestart(int ID)
```

**Função:** Reinicia o terminal de consulta.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC500, TC501, TC502, TC505, Busca Preço

---

### `Restart_504` — Protocolo 504

```c
int Restart_504(int ID)
```

**Função:** Reinicia o terminal TC504.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

## 9. Funções Extras para o TC504

### `SendFile`

```c
int SendFile(int ID, char *origem, char *dest)
```

**Função:** Envia um arquivo (ex: `images.cfg`) para o TC504.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `origem` | `char*` | Nome do arquivo de origem |
| `dest` | `char*` | Caminho de destino no terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

> **ATENÇÃO:** Enviar para a pasta correta — enviar para pasta errada pode causar problemas no programa interno do terminal.
> O nome do arquivo deve ter no máximo **8 caracteres**.

**Compatibilidade:** TC504

---

### `ReloadADV`

```c
int ReloadADV(int ID)
```

**Função:** Recarrega na memória do terminal as imagens de propagandas. Usar após trocar os arquivos de propagandas.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

### `DeleteADV`

```c
int DeleteADV(int ID)
```

**Função:** Apaga todas as imagens de propagandas na pasta `c:\images` do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

> Antes de enviar novas propagandas, sempre apague as anteriores para evitar problemas de armazenamento.

**Compatibilidade:** TC504

---

### `ReloadPreImage`

```c
int ReloadPreImage(int ID)
```

**Função:** Recarrega na memória do terminal as imagens pré-selecionadas.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

### `DeletePreImage`

```c
int DeletePreImage(int ID)
```

**Função:** Apaga as imagens pré-selecionadas na pasta `c:\preimages` do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

### `SendSetLec`

```c
int SendSetLec(int ID, int arg)
```

**Função:** Habilita ou desabilita o leitor do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `arg` | `int` | `1` = habilita / `0` = desabilita |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

### `SetEnableKey`

```c
int SetEnableKey(int ID, int arg)
```

**Função:** Habilita ou desabilita o teclado do terminal.

**Parâmetros:**

| Parâmetro | Tipo | Descrição |
|-----------|------|-----------|
| `ID` | `int` | ID do terminal |
| `arg` | `int` | `1` = habilita / `0` = desabilita |

**Retorno:** `0` = OK / `1` = terminal não existe

**Compatibilidade:** TC504

---

## 10. Estruturas de Dados

> **REGRA:** Nunca altere os campos nem o tamanho das estruturas definidas em `libTCgertec.h`. Isso pode causar sérios problemas na biblioteca.

---

### `HttpConfig`

```c
typedef struct {
    unsigned char identification;  // 0 = Busca Preço, 1 = Busca Preço G2 / TC506S, 2 = HTTP
    char httpData[110];            // URL do servidor HTTP
} HttpConfig;
```

---

### `TabConec`

```c
typedef struct {
    int           ID[MAX_TC];        // ID de cada terminal conectado
    unsigned long IP[MAX_TC];        // IP de cada terminal conectado
    int           type[MAX_TC];      // Tipo: 1 = TC504, 0 = demais modelos
    char          name[MAX_TC][20];  // String de identificação do terminal
    int           NumTerm;           // Quantidade de terminais conectados
} TabConec;
```

---

### `Config`

```c
typedef struct {
    char host[21];     // IP do servidor
    char address[21];  // IP do terminal
    char netMask[21];  // Máscara de rede
    char line1[21];    // Linha 1 de dados
    char line2[21];    // Linha 2 de dados
    char line3[21];    // Linha 3 de dados
    char line4[21];    // Linha 4 de dados
    int  time;         // Tempo de exibição de imagens/textos
} Config;
```

---

### `PARAMConfig`

```c
typedef struct {
    char Ipdinamico;    // 0 = IP fixo, 1 = DHCP
    char BuscaServer;   // 0 = desabilitado, 1 = habilitado
} PARAMConfig;
```

---

### `UPDConfig`

```c
typedef struct {
    char gateway[21];   // IP do gateway do terminal
    char nameserv[21];  // IP do servidor de nomes (DNS)
    char TCname[21];    // Nome do terminal
    char UpdServ[99];   // Endereço do servidor de atualizações
    char Updser[21];    // Usuário FTP
    char UpdPass[21];   // Senha FTP
} UPDConfig;
```

---

### `ARG_SETUP_TCP`

```c
typedef struct {
    unsigned long dwMY_IP_ADD;     // IP do terminal
    unsigned long dwServer_IP;     // IP do servidor
    unsigned long dwNetMask;       // Máscara de rede
    unsigned long dwGateway;       // Gateway
    unsigned long dwNameServer;    // Servidor de nomes (DNS)
    char          TCName[32];      // Nome do terminal
    unsigned short wPortsv;        // Porta de comunicação
    char          FTPs[100];       // Servidor FTP
    char          FTPu[30];        // Usuário FTP
    char          FTPp[30];        // Senha FTP
    unsigned long dwDHCP;          // 0 = IP fixo, 1 = DHCP
    unsigned long dwSearchServer;  // 0 = desabilitado, 1 = habilitado
} ARG_SETUP_TCP;
```

---

### `ARG_DISPLAY_TEXT`

```c
typedef struct {
    unsigned short wPosX;     // Posição horizontal para o início do texto
    unsigned short wPosY;     // Posição vertical para o início do texto
    char           sText[128]; // Texto para exibição no display
    char           sFont[32];  // Fonte (consultar manual do TC504) ex: "c:\\fonts\\LUCIDA12.BMP"
    unsigned short wSize;      // Tamanho do texto
    unsigned short wColor;     // Cor da fonte (valor em Hexadecimal)
    unsigned short wBGColor;   // Cor de fundo (valor em Hexadecimal)
} ARG_DISPLAY_TEXT;
```

---

## 11. Tabela de Comandos TC504

Usados com `CheckCMD_504` — valores do parâmetro `cmd`:

| Código | Constante sugerida | Significado |
|--------|-------------------|-------------|
| `24` | `CONFIG_RECEIVED` | Configurações do terminal foram recebidas |
| `34` | `DISPLAY_CLEARED` | Display foi limpo |
| `36` | `TEXT_RECEIVED` | Texto foi recebido pelo terminal |
| `38` | `IMAGE_RECEIVED` | Imagem foi recebida pelo terminal |
| `40` | `TIME_UPDATED` | Novo tempo de exibição de imagem/texto foi recebido |
| `44` | `LOOP_STARTED` | Loop de propagandas foi iniciado |
| `46` | `LOOP_STOPPED` | Loop de propagandas foi cancelado |
| `50` | `KEYBOARD_CONFIG_RECEIVED` | Configuração do teclado foi recebida |
| `53` | `CHAR` | Código da tecla pressionada |
| `66` | `READER_CONFIG_RECEIVED` | Configuração do leitor foi recebida |
| `69` | `MCR` | Trilhas da leitura do cartão magnético |
| `89` | `BARCODE` | Código de barras lido |
| `100` | `FILE_RECEIVED` | Arquivo foi recebido pelo terminal |
| `102` | `ADV_DELETED` | Propagandas deletadas com sucesso |
| `118` | `ADV_RELOADED` | Propagandas carregadas na memória |
| `120` | `PRE_IMAGE_RELOADED` | "PRE-IMAGES" carregadas na memória |
| `122` | `RESTARTED` | Terminal foi reiniciado |

---

## 12. Tabela de Cores

Usada em funções `*Color` (ex: `SendProductPriceColor`, `SendProductNotFoundColor`, `SendAudioPriceColor`):

| Código | Cor |
|--------|-----|
| `0` | Branco |
| `1` | Preto |
| `2` | Vermelho |
| `3` | Amarelo |
| `4` | Azul |
| `5` | Verde |
| `6` | Marrom |
| `7` | Oliva |
| `8` | Marinha |
| `9` | Roxo |
| `10` | Metálico |
| `11` | Cinza |
| `12` | Prata |
| `13` | Lima |
| `14` | Rosa Púrpura |
| `15` | Água |
| `16` | Azul Gertec |
| `17` | Amarelo Gertec |

---

## 13. Compatibilidade por Modelo

| Função | TC500 | TC501 | TC502 | TC504 | TC505 | Busca Preço |
|--------|:-----:|:-----:|:-----:|:-----:|:-----:|:-----------:|
| `StartServer` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `CheckCMD` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `CheckCMD_504` | — | — | — | ✓ | — | — |
| `ReceiveBAR` | — | — | — | ✓ | — | — |
| `ReceiveMCR` | — | — | — | ✓ | — | — |
| `ReceiveCHAR` | — | — | — | ✓ | — | — |
| `GetTabConec` | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| `SendGetConfig` / `GetConfig` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendGetParamConfig` / `GetParamConfig` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendGetUpdConfig` / `GetUpdConfig` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendGetSetup_504` / `GetSetup_504` | — | — | — | ✓ | — | — |
| `SendGetListMedias` / `GetListMedias` | — | — | — | ✓ | — | — |
| `SendGetMediasConf` / `GetMediasConf` | — | — | — | ✓ | — | — |
| `SendGetStatusAudio` / `GetStatusAudio` | — | — | — | ✓ | — | — |
| `SendGetHttpConf` / `GetHttpConf` | — | — | — | ✓ | — | — |
| `SendConfig` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendParamConfig` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendUpdConfig` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendSetup_504` | — | — | — | ✓ | — | — |
| `SendMedias` / `RemoveMedias` / `RemoveAllMedias` | — | — | — | ✓ | — | — |
| `SendMediasConf` | — | — | — | ✓ | — | — |
| `SendText` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendProductPrice` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendProductPriceColor` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendProductNotFound` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendProductNotFoundColor` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendImageFromFile` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendImageGifFromFile` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendImageBmpJpgPrice` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendImageBmpJpgFromFile` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendAudioPrice` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `SendAudioPriceColor` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `ClearDisp` | — | — | — | ✓ | — | — |
| `SendText_504` | — | — | — | ✓ | — | — |
| `SendImage_504` | — | — | — | ✓ | — | — |
| `LoadImage` | — | — | — | ✓ | — | — |
| `SetTime` | — | — | — | ✓ | — | — |
| `StartLoop` / `StopLoop` | — | — | — | ✓ | — | — |
| `SendRestart` | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| `Restart_504` | — | — | — | ✓ | — | — |
| `SendFile` | — | — | — | ✓ | — | — |
| `ReloadADV` / `DeleteADV` | — | — | — | ✓ | — | — |
| `ReloadPreImage` / `DeletePreImage` | — | — | — | ✓ | — | — |
| `SendSetLec` | — | — | — | ✓ | — | — |
| `SetEnableKey` | — | — | — | ✓ | — | — |

---

## 14. Interface JNA Completa (Java)

Mapeamento completo de todas as funções para uso com JNA no Spring Boot:

```java
package br.com.ianpos.gertec.gertec.lib;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.ptr.IntByReference;

public interface LibTCGertec extends Library {

    LibTCGertec INSTANCE = Native.load("TCgertec", LibTCGertec.class);

    // ─── Inicialização ────────────────────────────────────────────────────────
    int StartServer();

    // ─── Recebendo Comandos ───────────────────────────────────────────────────
    int CheckCMD(byte[] buffer);                              // protocolo 501
    int CheckCMD_504(IntByReference id, IntByReference cmd);  // protocolo 504

    // ─── Recebendo Dados (TC504) ──────────────────────────────────────────────
    int ReceiveBAR(int id, byte[] buffer);
    int ReceiveMCR(int id, byte[] track1, byte[] track2);
    int ReceiveCHAR(int id, byte[] caractere);

    // ─── Funções Diversas ─────────────────────────────────────────────────────
    long   Inet_addr(String ip);
    String Inet_ntoa(long ip);
    void   GetTabConec(NativeTypes.TabConec tabela);

    // ─── Pedindo Configurações ────────────────────────────────────────────────
    int SendGetConfig(int id);
    int GetConfig(int id, NativeTypes.Config conf);

    int SendGetParamConfig(int id);
    int GetParamConfig(int id, NativeTypes.PARAMConfig param);

    int SendGetUpdConfig(int id);
    int GetUpdConfig(int id, NativeTypes.UPDConfig upd);

    int SendGetSetup_504(int id);
    int GetSetup_504(int id, NativeTypes.ArgSetupTcp setup);

    int SendGetListMedias(int id);
    int GetListMedias(int id, byte[] bufferMedias);

    int SendGetMediasConf(int id);
    int GetMediasConf(int id, byte[] bufferMediasConf);

    int SendGetStatusAudio(int id);
    int GetStatusAudio(int id, IntByReference statusAudio);

    int SendGetHttpConf(int id);
    int GetHttpConf(int id, NativeTypes.HttpConfig httpConf);

    // ─── Enviando Configurações ───────────────────────────────────────────────
    int SendConfig(int id, NativeTypes.Config conf);
    int SendParamConfig(int id, NativeTypes.PARAMConfig param);
    int SendUpdConfig(int id, NativeTypes.UPDConfig upd);
    int SendSetup_504(int id, NativeTypes.ArgSetupTcp setup);

    int SendMedias(int id, String fileName, byte[] bufferFile, int size);
    int RemoveMedias(int id, String medias);
    int RemoveAllMedias(int id);
    int SendMediasConf(int id, String mediasConf);

    // ─── Display — Protocolo 501 ──────────────────────────────────────────────
    int SendText(int id, String line1, String line2, int time);
    int SendProductPrice(int id, String name, String price);
    int SendProductPriceColor(int id, int colorProd, String name, int colorPrice, String price);
    int SendProductNotFound(int id);
    int SendProductNotFoundColor(int id, int color);
    int SendImageFromFile(int id, String filename, int width, int height, int div, int index, int loop, int pause);
    int SendImageGifFromFile(int id, String filename, int mode, int loop, int pause);
    int SendImageBmpJpgPrice(int id, String filename, int loop, int pause);
    int SendImageBmpJpgFromFile(int id, String filename, int mode, int loop, int pause);
    int SendAudioPrice(int id, String filename, String prodName, String prodPrice, int duration, int volume);
    int SendAudioPriceColor(int id, String filename, int colorProd, String prodName, int colorPrice, String prodPrice, int duration, int volume);

    // ─── Display — Protocolo 504 ──────────────────────────────────────────────
    int ClearDisp(int id, short color);
    int SendText_504(int id, NativeTypes.ArgDisplayText text);
    int SendImage_504(int id, byte[] paleta, byte[] imagem);
    int LoadImage(int id, int frame);
    int SetTime(int id, short time);
    int StartLoop(int id);
    int StopLoop(int id);

    // ─── Reiniciar ────────────────────────────────────────────────────────────
    int SendRestart(int id);   // protocolo 501
    int Restart_504(int id);   // protocolo 504

    // ─── Extras TC504 ─────────────────────────────────────────────────────────
    int SendFile(int id, String origem, String dest);
    int ReloadADV(int id);
    int DeleteADV(int id);
    int ReloadPreImage(int id);
    int DeletePreImage(int id);
    int SendSetLec(int id, int arg);
    int SetEnableKey(int id, int arg);
}
```

### Constantes para CheckCMD_504

```java
package br.com.ianpos.gertec.gertec.lib;

public final class GertecCmd {
    private GertecCmd() {}

    public static final int CONFIG_RECEIVED         = 24;
    public static final int DISPLAY_CLEARED         = 34;
    public static final int TEXT_RECEIVED           = 36;
    public static final int IMAGE_RECEIVED          = 38;
    public static final int TIME_UPDATED            = 40;
    public static final int LOOP_STARTED            = 44;
    public static final int LOOP_STOPPED            = 46;
    public static final int KEYBOARD_CONFIG_RECEIVED = 50;
    public static final int CHAR                    = 53;
    public static final int READER_CONFIG_RECEIVED  = 66;
    public static final int MCR                     = 69;
    public static final int BARCODE                 = 89;
    public static final int FILE_RECEIVED           = 100;
    public static final int ADV_DELETED             = 102;
    public static final int ADV_RELOADED            = 118;
    public static final int PRE_IMAGE_RELOADED      = 120;
    public static final int RESTARTED               = 122;
}
```

### Constantes de Cor

```java
public final class GertecColor {
    private GertecColor() {}

    public static final int BRANCO         = 0;
    public static final int PRETO          = 1;
    public static final int VERMELHO       = 2;
    public static final int AMARELO        = 3;
    public static final int AZUL           = 4;
    public static final int VERDE          = 5;
    public static final int MARROM         = 6;
    public static final int OLIVA          = 7;
    public static final int MARINHA        = 8;
    public static final int ROXO           = 9;
    public static final int METALICO       = 10;
    public static final int CINZA          = 11;
    public static final int PRATA          = 12;
    public static final int LIMA           = 13;
    public static final int ROSA_PURPURA   = 14;
    public static final int AGUA           = 15;
    public static final int AZUL_GERTEC    = 16;
    public static final int AMARELO_GERTEC = 17;
}
```
