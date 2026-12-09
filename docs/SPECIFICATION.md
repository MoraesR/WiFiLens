# WiFiLens — Especificação Técnica e Arquitetura (Dual-Mode)

> ⚠️ **Documento espelhado.** A fonte da verdade é o Databook (Obsidian), vault `Databook`,
> pasta `Projetos/WiFiLens`. Este arquivo é gerado a partir de lá — edite a nota original,
> não este espelho. Última geração: **2026-12-09**, commit de referência `ae4b7d3`.

Aplicativo Android para Engenharia e QA de conectividade Wi-Fi. Descreve o **alvo** do
projeto: requisitos `RF-01`–`RF-32`, `RNF-01`–`RNF-04`, arquitetura Dual-Mode, integração
NDK e Ponte ADB. O estado de execução fica em [BACKLOG.md](BACKLOG.md).


> 🔄 **Alinhada ao build real em 2026-12-09** (commit `ae4b7d3`, tarefa `E9.6`). Ver §7.

---

## 1. Visão Geral

Aplicativo Android voltado para Engenharia e Garantia de Qualidade (QA) de conectividade Wi-Fi, projetado para tornar visíveis em tempo real comportamentos de rede normalmente ocultos em logs de texto.

O aplicativo opera em **Arquitetura Dual-Mode**:
* **Modo Padrão (SDK):** Funciona em qualquer dispositivo Android comercial (sem Root), utilizando APIs oficiais (`WifiManager`, `ConnectivityManager`, `WifiAwareManager`, `WifiRttManager`) e bibliotecas nativas (NDK).
* **Modo Engenharia (Ponte ADB / Privilegiado):** Habilitado automaticamente quando conectado a um agente auxiliar via ADB (`adb reverse`) ou em dispositivos `userdebug`/System App, desbloqueando telemetria de baixo nível (SAR, handshake EAP, 802.11r/k/v, CSA, clientes MHS e captura OTA sincronizada).

---

## 2. Mapeamento Visual por Feature

| Feature | Visualização na Interface (UI) | Origem dos Dados |
| :--- | :--- | :--- |
| **IPv4 / IPv6** | Badges de pilha (**Dual-Stack**, **IPv4-only**, **IPv6-only/NAT64**), IPs (Global/Link-Local), DNS, Gateway, CLAT e ping paralelo v4 vs. v6. | SDK padrão (`LinkProperties`) |
| **Wi-Fi 7 (802.11be)** | Badge **Wi-Fi 7**, largura de canal (até 320 MHz), MAC MLD do AP e painel **MLO** com RSSI e Link Speed por link (ex.: 5 GHz + 6 GHz). | SDK padrão (Android 14/15+ `getAffiliatedMloLinks`) |
| **Roaming** | Log de transições (**BSSID A → BSSID B**), RSSI no disparo, padrão (802.11r/k/v ou legado) e gap de ping L3 (ms). | SDK (`NetworkCallback`) + ADB/Logcat |
| **CSA / DFS** | Alerta instantâneo **Canal Antigo → Canal Novo**, frequência, indicação de canal DFS e medição de perda de pacotes na troca. | SDK (`WifiInfo.frequency`) + ADB/Logcat |
| **EAP (Enterprise)** | Método ativo (TLS, PEAP, SIM, AKA, AKA'), status do certificado, tempo total e linha do tempo do handshake (*Identity → Challenge → Success/Fail*). | SDK (`WifiEnterpriseConfig`) + ADB/Logcat (`wpa_supplicant`) |
| **Passpoint (HS2.0)** | Badge **Passpoint**, FQDN do provedor, nome amigável, status (*Home* vs. *Roaming Partner*) e descoberta ANQP. | SDK padrão (`WifiInfo`) |
| **MHS (SoftAP)** | Estado do Hotspot, banda/canal (2.4/5/6 GHz), largura de canal, clientes conectados (IP/MAC) e indicador **STA+AP**. | Privilegiado (`SoftApCallback`) ou ADB (`dumpsys wifi` / `ip neigh`) |
| **TDLS** | Indicador de rota (**Via AP** vs. **Túnel Direto TDLS**), MAC do par, suporte de hardware e comparativo de latência. | SDK (`isTdlsSupported` / `setTdlsEnabled`) + ADB (`dumpsys wifi`) |
| **Wi-Fi Aware (NAN)** | Status do cluster NAN, painel *Publish/Subscribe*, pares descobertos, estado do *Data-Path (NDP)* e IPv6 link-local. | SDK padrão (`WifiAwareManager`) |
| **SAR** | Cenário ativo (*Normal, Head, Body, Voice Call, SoftAP*), estado do sensor de proximidade e alerta de *TX Power Backoff*. | ADB / System (`dumpsys wifi` → `SarManager`) |

---

## 3. Requisitos Funcionais (RF)

### 3.1. Telemetria Base e Camada Física (L2)
* **RF-01 (Monitoramento de Link):** Exibir em tempo real SSID, BSSID, RSSI (dBm), frequência (MHz), número do canal, largura de canal (20/40/80/160/320 MHz), padrão Wi-Fi (802.11n/ac/ax/be) e Link Speed (Tx/Rx Mbps).
* **RF-02 (Scanner de Espectro):** Listar redes vizinhas com indicação de canal, sobreposição de espectro, segurança (WPA2, WPA3-SAE, OWE, Enterprise) e suporte anunciado a 802.11k/v/r.
* **RF-03 (Log de Estados L2):** Registrar com timestamp (ms) todas as transições de estado da interface Wi-Fi (associando, autenticado, conectado, desconectado).

### 3.2. IPv4 / IPv6 (Camada de Rede / L3)
* **RF-04 (Detecção de Pilha IP):** Identificar e exibir via badges o modo de operação: **Dual-Stack**, **IPv4-only** ou **IPv6-only (com/sem NAT64/CLAT)**.
* **RF-05 (Detalhes de Endereçamento):** Listar IPs atribuídos (IPv4, IPv6 Global, IPv6 Link-Local), Gateway, DNS e interface ativa (`wlan0`, `v4-wlan0`).
* **RF-06 (Validação Paralela v4 vs. v6):** Disparar pings e resoluções DNS simultâneos para endpoints IPv4 e IPv6, exibindo latência e perda de pacotes separadamente.

### 3.3. Wi-Fi 7 (802.11be) e MLO
* **RF-07 (Identificação 802.11be):** Destacar visualmente conexões em Wi-Fi 7 e exibir a largura de canal ativa (incluindo 320 MHz).
* **RF-08 (Painel MLO):** Em Android 14/15+, exibir o endereço MAC MLD do AP e listar todos os links afiliados ativos no *Multi-Link Operation*, com RSSI, canal e Link Speed individuais.

### 3.4. Roaming e Mobilidade
* **RF-09 (Detecção de Handoff):** Detectar automaticamente trocas de BSSID no mesmo SSID e registrar na timeline (**BSSID Antigo → BSSID Novo**).
* **RF-10 (Métricas de Roaming):** Capturar RSSI no disparo, RSSI no novo AP e tempo de interrupção de tráfego L3 (gap de ping em ms).
* **RF-11 (Classificação de Roaming — Modo Engenharia):** Classificar via logcat/`wpa_supplicant` se o handoff foi **802.11r (FT)**, assistido por **802.11k/v** ou **Legado**.

### 3.5. CSA (Channel Switch Announcement) e DFS
* **RF-12 (Monitoramento de Canal):** Monitorar continuamente a frequência/canal da conexão ativa e disparar alerta visual imediato caso o canal mude sem desconexão de SSID.
* **RF-13 (Registro de Evento CSA):** Registrar **Canal Antigo → Canal Novo**, indicar se envolveu canal DFS (5 GHz) e medir eventual perda de pacotes na transição.

### 3.6. EAP (Enterprise) e Passpoint (Hotspot 2.0)
* **RF-14 (Perfis Enterprise):** Permitir configurar e testar sugestões de rede (`WifiNetworkSuggestion`) com suporte a EAP-TLS, PEAP, EAP-SIM, EAP-AKA e EAP-AKA'.
* **RF-15 (Status de Autenticação EAP):** Exibir método EAP ativo, status do certificado, tempo total de autenticação e (em Modo Engenharia) as etapas do handshake.
* **RF-16 (Identificação Passpoint):** Exibir badge **Passpoint (HS2.0)**, FQDN do provedor, nome amigável e status (*Home* vs. *Roaming Partner*).

### 3.7. MHS (Mobile Hotspot / SoftAP) e Concorrência
* **RF-17 (Telemetria do SoftAP):** Exibir estado do Hotspot, banda (2.4/5/6 GHz), canal e largura de canal.
* **RF-18 (Clientes e Concorrência):** Listar clientes conectados (IP/MAC) e exibir indicador **STA+AP** quando Wi-Fi e Hotspot operarem simultaneamente.

### 3.8. TDLS (Tunneled Direct Link Setup)
* **RF-19 (Controle TDLS):** Verificar suporte de hardware (`isTdlsSupported`) e solicitar ativação/desativação do túnel direto para um IP/MAC de destino.
* **RF-20 (Validação de Rota TDLS):** Exibir status da rota (**Via AP** vs. **Túnel Direto TDLS**) e permitir teste de latência comparativo antes/depois.

### 3.9. Wi-Fi Aware (NAN) e Proximidade
* **RF-21 (Descoberta NAN):** Iniciar sessões *Publish* e *Subscribe* via `WifiAwareManager`, listando pares descobertos e tempo de descoberta.
* **RF-22 (Data-Path NAN):** Estabelecer *Network Data-Path (NDP)* entre dispositivos Aware, exibindo o IPv6 link-local gerado e enviando payload de teste.
* **RF-23 (Wi-Fi Direct e RTT):** Suportar criação de Group Owner (P2P) e medição de distância via Wi-Fi RTT (802.11mc/az) com distância média e desvio padrão.

### 3.10. SAR (Specific Absorption Rate)
* **RF-24 (Monitor de Cenário SAR — Modo Engenharia):** Ler o estado do `SarManager` (`dumpsys wifi`/ADB) e exibir o perfil ativo (*Normal, Head, Body, Voice Call, SoftAP*).
* **RF-25 (Correlação de Sensores e Backoff):** Exibir estado do sensor de proximidade e sinalizar visualmente reduções de potência (*TX Power Backoff*) correlacionadas a quedas de throughput.

### 3.11. Desempenho (KPI), Coexistência e Estresse
* **RF-26 (Cliente iPerf3 Integrado):** Embutir `libiperf` via NDK para testes configuráveis de Throughput TCP/UDP (UL, DL, Bidirecional), múltiplos streams, Jitter e Packet Loss.
* **RF-27 (Coexistência COEX):** Executar throughput Wi-Fi em 2.4 GHz simultaneamente a um scan BLE contínuo, registrando a variação de vazão.
* **RF-28 (Loops de Estresse):** Configurar ciclos automatizados de reconexão/ping (*N* iterações) com contagem de sucesso, falha e taxa de confiabilidade.

### 3.12. Visualização, Timeline e Exportação
* **RF-29 (Barra de Status Fixa):** Manter no topo badges dinâmicos da conexão atual (ex.: `[Wi-Fi 7] [MLO] [Dual-Stack] [Passpoint] [SAR: ON]`).
* **RF-30 (Timeline Unificada):** Plotar gráfico em tempo real de **RSSI + Latência/Throughput** com marcadores verticais coloridos para eventos críticos (**CSA**, **Roaming**, **SAR**, **Queda L3**).
* **RF-31 (Marcação Manual):** Oferecer botões rápidos para inserir tags com timestamp durante o teste (ex.: *"Entrou na caixa RF"*, *"Interferência ligada"*).
* **RF-32 (Exportação de Sessão):** Exportar dados e eventos em **CSV** e **JSON** com timestamps sincronizados em milissegundos para cruzamento com `adb logcat` e Wireshark.

---

## 4. Requisitos Não Funcionais (RNF)

* **RNF-01 (Compatibilidade de SDK):** `compileSdk 37` e `targetSdk 36`, com retrocompatibilidade mínima até **Android 11 (API 30)**, degradando graciosamente features de versões mais novas.
  * **Piso (`minSdk 30`) é contratual** — não sobe sem revisão desta especificação.
  * **Teto (`compileSdk` / `targetSdk`) acompanha a plataforma instalada** na máquina de build, desde que todo uso de API nova continue protegido por guard em `DeviceCapabilities`.
* **RNF-02 (Arquitetura Dual-Mode):** Operar em Modo Padrão (SDK) em qualquer aparelho e habilitar o Modo Engenharia automaticamente ao detectar ponte ADB ou permissões privilegiadas.
* **RNF-03 (Execução em Background):** Coleta de telemetria e testes longos devem rodar em `ForegroundService` para evitar suspensão com a tela bloqueada.
* **RNF-04 (Baixo Overhead):** Polling de telemetria e renderização de gráficos não devem exceder 5% de CPU nem impactar medições de throughput cKPI.

---

## 5. Arquitetura Técnica

### 5.1. Diagrama de Fluxo Dual-Mode

```mermaid
flowchart LR
    subgraph Android["📱 Dispositivo Android (WiFiLens)"]
        SDK[":core:network-sdk<br>WifiManager / ConnectivityManager<br>Aware / RTT / TDLS"]
        NDK[":core:iperf-ndk<br>libiperf.so + JNI callbackFlow"]
        BR[":core:engineering-bridge<br>WebSocket Client ws://127.0.0.1:9090"]
        SVC["ForegroundService<br>Motor da Timeline (merge + UTC ms)"]
        DB[":core:data<br>Room DB + Export CSV/JSON"]
        UI[":feature:dashboard / active-tests / proximity<br>Jetpack Compose + Vico (throttle 250ms)"]

        SDK --> SVC
        NDK --> SVC
        BR --> SVC
        SVC --> DB
        SVC --> UI
    end

    subgraph Host["💻 Host PC (Modo Engenharia)"]
        PY["bridge_agent.py<br>adb logcat / dumpsys wifi / ip neigh"]
        EXT["tshark (OTA) + Nmap (-oX)"]
        PY <--> EXT
    end

    PY <-->|"adb reverse tcp:9090"| BR
```

### 5.2. Estrutura de Módulos (Gradle / Clean Architecture)

```text
WiFiLens/
├── app/                          # Host, Hilt DI, Navigation e ForegroundService
├── core/
│   ├── model/                    # Data classes puras (WifiSnapshot, TimelineEvent, MloLink, SarState)
│   ├── data/                     # Room DB (buffer de sessão), Exportadores CSV/JSON
│   ├── network-sdk/              # Wrappers: WifiManager, ConnectivityManager, Aware, RTT, TDLS
│   ├── engineering-bridge/       # Cliente WebSocket/LocalSocket para ponte ADB + Parsers de log
│   └── iperf-ndk/                # Código C/C++ (CMake), libiperf e ponte JNI para Kotlin
├── feature/
│   ├── dashboard/                # Barra de badges fixa + Gráfico da Timeline Unificada
│   ├── active-tests/             # Runner iPerf3, Ping v4/v6 paralelo, COEX (BLE) e Stress Loops
│   └── proximity/                # Telas de controle para Wi-Fi Aware (NAN), P2P e RTT
└── host-bridge/                  # Agente Python (bridge_agent.py) para Modo Engenharia via ADB
```

> 📌 **Estado real:** os 9 módulos Gradle existem e compilam. `:core:iperf-ndk` tem apenas o esqueleto (`CMakeLists.txt` e JNI, com `externalNativeBuild` comentado), `:feature:active-tests` e `:feature:proximity` estão vazios, e `host-bridge/` ainda não foi criado. O status por módulo é mantido no [Backlog v2](BACKLOG.md), não aqui.
>
> Uma diferença em relação ao desenho original: o **`TelemetryEngine` vive em `:app`**, e não num módulo `core`. Se estivesse no core, `:feature:dashboard` passaria a depender dele — e a feature dependeria do serviço. Mantendo a feature sem estado, ela permanece previewável sem Wi-Fi.

### 5.3. Stack Tecnológica
* **UI:** Jetpack Compose + Material 3.
* **Gráficos:** **Vico** (nativa para Compose, baixo consumo de CPU e suporte a marcadores verticais).
* **Concorrência:** Kotlin Coroutines + `StateFlow` / `SharedFlow`.
* **DI:** Hilt (alternância limpa entre *Modo Padrão* e *Modo Engenharia*).
* **Persistência e Export:** Room (gravação em lotes para evitar OOM) + `kotlinx.serialization` (streaming CSV/JSON).

#### 5.3.1. Versões fixadas

Centralizadas em `gradle/libs.versions.toml`.

| Componente | Versão | Nota |
| :--- | :--- | :--- |
| Gradle | 9.9.3 | wrapper versionado no repositório |
| AGP | 9.5.3 | **traz suporte a Kotlin embutido** — o plugin `kotlin-android` não é aplicado |
| Kotlin | **2.4.21** | 🔒 travado — ver abaixo |
| KSP | 2.3.15 | versionamento independente do Kotlin |
| Hilt | 2.61 | |
| Room | 2.8.5 | |
| Compose BOM | **2026.09.00** | 🔒 travado — ver abaixo |
| Vico | 3.4.0 | declarado; adoção pendente (`E2.2`) |
| OkHttp | 5.5.1 | reservado para a Ponte ADB (`E7`) |
| `compileSdk` | 37 | |
| `targetSdk` | 36 | |
| `minSdk` | 30 | Android 11, conforme `RNF-01` |

#### 5.3.2. Travas de versão ativas

Duas versões estão **deliberadamente abaixo da mais recente**. Subir qualquer uma sem resolver a causa quebra o build.

| Trava | Causa | Condição para destravar |
| :--- | :--- | :--- |
| **Kotlin em 2.4.21** (não 2.5.0) | Hilt 2.61 não lê metadata do Kotlin 2.5: `[Hilt] Metadata version 2.5.0, maximum supported 2.4.0` | Versão do Hilt que aceite metadata 2.5 |
| **Compose BOM em 2026.09.00** (não 2026.12) | Compose 1.13.x exige `compileSdk ≥ 37.1`; a máquina de build tem 37.0 | `compileSdk` 37.1 ou superior instalado |

> 💡 **Vale como regra geral, fora deste projeto:** o Hilt costuma ficar uma geração atrás do Kotlin. Checar a compatibilidade **antes** de subir a versão do Kotlin em qualquer projeto que use Hilt.

### 5.4. Integração NDK do iPerf3 (`:core:iperf-ndk`)
* Compilação do `libiperf` via CMake como biblioteca compartilhada (`.so`) para `arm64-v8a` e `armeabi-v7a` (contornando a restrição W^X / SELinux do Android 10+).
* Ponte JNI (`iperf_jni.cpp`) invocando diretamente a API C (`iperf_new_test()`, `iperf_run_client()`).
* Callback de intervalo (500 ms / 1 s) enviado via JNI para um `callbackFlow` em Kotlin, alimentando o gráfico sem bloquear a *Main Thread*.

### 5.5. Ponte ADB (`:core:engineering-bridge`)
* **Transporte:** `adb reverse tcp:9090 tcp:9090` → App conecta em `ws://127.0.0.1:9090` (funciona mesmo quando o Wi-Fi do celular é desconectado durante o teste).
* **Agente Python no Host (`bridge_agent.py`):**
  * Lê `adb logcat -v epoch` filtrado (`wpa_supplicant`, `WifiService`, `WifiSarManager`, `SoftApManager`).
  * Executa polling leve de `adb shell dumpsys wifi` (SAR/TDLS/MHS) e `adb shell ip neigh`.
  * Envia eventos estruturados em JSON via WebSocket para o app.
* **Motor da Timeline:** Todos os coletores carimbam eventos com `System.currentTimeMillis()` (UTC ms) + `SystemClock.elapsedRealtimeNanos()`, fundidos via `merge()` no `ForegroundService` e entregues à UI com throttling de 250 ms. A fonte única dos carimbos é `Clocks.kt` em `:core:network-sdk`, que lê os dois relógios quase no mesmo instante; o par é modelado como `EventClock(utcMs, elapsedNanos)` em `:core:model`.

---

## 6. Integração com Ferramentas Externas (Wireshark e Nmap)

| Ferramenta | Modo Padrão (Celular sem Root) | Modo Engenharia (App + Ponte ADB/PC) |
| :--- | :--- | :--- |
| **Wireshark** | Captura L3/L4 via `VpnService` (estilo PCAPdroid) → exporta `.pcapng` local (útil para IPv4/v6 e DNS). | App atua como controle remoto: ao iniciar a sessão, o agente Python dispara `tshark` em placa Wi-Fi em **Modo Monitor (OTA)** ou `tcpdump`, gerando `.pcapng` sincronizado com a Timeline. |
| **Nmap** | TCP Connect Scan (`-sT`) e descoberta básica via Kotlin Coroutines ou binário empacotado em `jniLibs`. | Agente Python executa Nmap completo no host (`-sS`, `-O`, `-sV`, NSE) com saída XML (`-oX -`) convertida em JSON para exibição de topologia e portas no app. |

---

## 7. Histórico de Alinhamento

Esta especificação descreve o **alvo**. Quando o código diverge dela, uma de duas coisas acontece: a especificação é corrigida (se a realidade estiver certa) ou abre-se uma tarefa de dívida técnica (se o código estiver errado). O registro fica aqui.

| Data | Commit | O que mudou | Origem |
| :--- | :--- | :--- | :--- |
| 2026-12-09 | `ae4b7d3` | `RNF-01` passou de `compileSdk 35/36` / `targetSdk 35` para **`compileSdk 37` / `targetSdk 36`**, com a distinção explícita entre piso contratual (`minSdk 30`) e teto flexível | Tarefa `E9.6` |
| 2026-12-09 | `ae4b7d3` | Criadas as §5.3.1 (versões fixadas) e §5.3.2 (travas de Kotlin e Compose BOM) | Tarefa `E9.6` |
| 2026-12-09 | `ae4b7d3` | §5.2 ganhou nota de estado real dos módulos e o registro do `TelemetryEngine` em `:app` | Tarefa `E9.6` |
| 2026-12-09 | `ae4b7d3` | §5.5 passou a nomear `Clocks.kt` e `EventClock` como a implementação da decisão `D6` | Tarefa `E9.6` |

### Divergências conhecidas e **não** resolvidas aqui

Estas permanecem como dívida no [Backlog v2](BACKLOG.md) — a especificação continua certa e o código é que precisa alcançá-la:

| Item | Especificação | Código hoje | Tarefa |
| :--- | :--- | :--- | :---: |
| Gráfico da Timeline (`RF-30`, decisão `D3`) | Vico com marcadores verticais de evento | `Canvas` próprio, sem marcadores | `E2.2` |
| Leitura do link ativo | — | `getConnectionInfo()`, deprecado desde o Android 12 | `E9.4` |
| Marcação manual (`RF-31`) | Grava timestamp na timeline | Não persiste sem sessão ativa | `E9.3` |
