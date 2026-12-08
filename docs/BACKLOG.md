# 📋 Backlog e Roadmap: WiFiLens

## 1. Roadmap por Fases (Visão Macro)

```mermaid
flowchart LR
    F0["Fase 0 (E0)<br>Fundação Gradle, DI,<br>Room & ForegroundService"] --> F1["Fase 1 (E1–E2)<br>MVP Modo Padrão<br>L2/L3, Wi-Fi 7/MLO & Timeline"]
    F1 --> F2["Fase 2 (E3–E4)<br>iPerf3 NDK, COEX,<br>Stress & Export CSV/JSON"]
    F2 --> F3["Fase 3 (E5–E6)<br>Roaming/CSA, EAP/Passpoint,<br>TDLS, Aware (NAN), P2P & RTT"]
    F3 --> F4["Fase 4 (E7–E8)<br>Modo Engenharia (Ponte ADB),<br>SAR/MHS + Wireshark & Nmap"]
```

---

## 2. Backlog Estruturado por Épicos

### Épico E0 — Fundação Arquitetural, Scaffold e Infraestrutura Base
> **Requisitos:** `RNF-01`, `RNF-02`, `RNF-03`, `RNF-04`

- [x] **E0.1** Criar documentação técnica no Databook e inicializar repositório Git em `WiFiLens`.
- [x] **E0.2** Configurar projeto Android multi-módulo Gradle (Kotlin DSL + Version Catalog `libs.versions.toml`): `:app`, `:core:model`, `:core:data`, `:core:network-sdk`, `:core:engineering-bridge`, `:core:iperf-ndk`, `:feature:dashboard`, `:feature:active-tests`, `:feature:proximity`.
- [x] **E0.3** Configurar `compileSdk = 35/36`, `targetSdk = 35`, `minSdk = 30` (Android 11) com guards de versão (`Build.VERSION.SDK_INT`) para degradação graciosa (`RNF-01`).
- [x] **E0.4** Configurar **Hilt** com módulos preparados para alternância limpa entre *Modo Padrão* e *Modo Engenharia* (`RNF-02`).
- [x] **E0.5** Modelar entidades puras em `:core:model` (`WifiSnapshot`, `LinkL3State`, `MloLink`, `TimelineEvent`, `SarState`, `SessionMetadata`, `ManualTag`).
- [x] **E0.6** Implementar `:core:data` com **Room** (gravação em lotes/batching para evitar OOM em sessões longas) e contratos de repositório.
- [x] **E0.7** Implementar `TelemetryForegroundService` (`RNF-03`) com notificação persistente, controle de ciclo de vida de sessão e motor de fusão via `merge()` carimbando `System.currentTimeMillis()` (UTC ms) + `SystemClock.elapsedRealtimeNanos()`.
- [x] **E0.8** Implementar fluxo de permissões runtime (Android 11–16): `ACCESS_FINE_LOCATION`, `NEARBY_WIFI_DEVICES`, `BLUETOOTH_SCAN`, `POST_NOTIFICATIONS` e `FOREGROUND_SERVICE_DATA_SYNC`.

### Épico E1 — Telemetria L2/L3, Wi-Fi 7 (802.11be) e MLO (Modo Padrão)
> **Requisitos:** `RF-01`, `RF-02`, `RF-03`, `RF-04`, `RF-05`, `RF-06`, `RF-07`, `RF-08`

- [x] **E1.1 (`RF-01`)** Coletor de link L2 em `:core:network-sdk` via `WifiManager` + `ConnectivityManager.NetworkCallback`: SSID, BSSID, RSSI (dBm), frequência (MHz), canal, largura de canal (20/40/80/160/320 MHz), padrão Wi-Fi (802.11n/ac/ax/be) e Tx/Rx Link Speed (Mbps).
- [x] **E1.2 (`RF-02`)** Scanner de Espectro (`ScanResult`) com indicação de canal, sobreposição espectral, segurança (WPA2, WPA3-SAE, OWE, Enterprise) e parsing de Information Elements (IEs) para 802.11k/v/r.
- [x] **E1.3 (`RF-03`)** Log cronológico (timestamp ms) de transições de estado da interface Wi-Fi (`SupplicantState` / `NetworkCallback`).
- [x] **E1.4 (`RF-04`, `RF-05`)** Parser de `LinkProperties` detectando pilha ativa (**Dual-Stack**, **IPv4-only**, **IPv6-only**, **NAT64/CLAT**), listando IPv4, IPv6 Global, IPv6 Link-Local, Gateway, DNS e interfaces (`wlan0`, `v4-wlan0`).
- [x] **E1.5 (`RF-06`)** Runner de validação paralela **IPv4 vs. IPv6** (pings simultâneos e resolução DNS A/AAAA), exibindo latência e perda de pacotes separadamente.
- [x] **E1.6 (`RF-07`, `RF-08`)** Suporte **Wi-Fi 7 (802.11be) & MLO** (Android 14/15+): badge Wi-Fi 7, largura até 320 MHz, `apMldMacAddress` e lista de links afiliados (`getAffiliatedMloLinks`) com RSSI, canal e Link Speed individuais.

### Épico E2 — Dashboard, Barra de Status Fixa, Timeline Unificada e Exportação
> **Requisitos:** `RF-29`, `RF-30`, `RF-31`, `RF-32`, `RNF-04`

- [x] **E2.1 (`RF-29`)** Barra de Status Fixa no topo com badges dinâmicos reativos: `[Wi-Fi 7]`, `[MLO]`, `[Dual-Stack / v4 / v6]`, `[Passpoint]`, `[SAR: ON/OFF]`, `[ADB Bridge]`.
- [~] **E2.2 (`RF-30`)** *(parcial: gráfico RSSI+latência em Canvas entregue; falta a troca por Vico e os marcadores verticais de evento)* Gráfico em tempo real com **Vico** plotando **RSSI + Latência/Throughput** com throttling de 250 ms (`RNF-04`) e marcadores verticais coloridos para eventos críticos (**CSA**, **Roaming**, **SAR**, **Queda L3**).
- [x] **E2.3 (`RF-31`)** Botões de **Marcação Manual Rápida** (*"Entrou na caixa RF"*, *"Interferência ligada"*, tag customizada) gravando timestamp sincronizado na timeline.
- [x] **E2.4 (`RF-32`)** Exportadores streaming em **CSV** e **JSON** (`kotlinx.serialization`) com timestamps UTC em ms para cruzamento com `adb logcat` e Wireshark, com compartilhamento via `FileProvider`.
- [ ] **E2.5 (`RNF-04`)** Perfilamento de CPU/memória (30 min contínuos) garantindo overhead < 5% de CPU e zero impacto em medições cKPI.

### Épico E3 — Motor iPerf3 Nativo (NDK) e Testes Ativos (KPI, COEX, Estresse)
> **Requisitos:** `RF-26`, `RF-27`, `RF-28`

- [ ] **E3.1 (`RF-26`)** Configurar CMake em `:core:iperf-ndk` para compilar `libiperf` como `.so` para `arm64-v8a` e `armeabi-v7a` (compatível com W^X / SELinux do Android 10+).
- [ ] **E3.2 (`RF-26`)** Implementar ponte JNI (`iperf_jni.cpp`) chamando `iperf_new_test()` / `iperf_run_client()` (TCP/UDP, UL/DL/Bidirecional, múltiplos streams, Jitter, Packet Loss).
- [ ] **E3.3 (`RF-26`)** Expor callbacks de intervalo (500 ms / 1 s) via `callbackFlow` em Kotlin sem bloquear a *Main Thread*.
- [ ] **E3.4 (`RF-27`)** Modo **Coexistência (COEX)**: throughput Wi-Fi em 2.4 GHz em paralelo com scan BLE contínuo, registrando delta de vazão.
- [ ] **E3.5 (`RF-28`)** **Loops de Estresse** configuráveis (*N* iterações de reconexão/ping) com contagem de sucesso, falha e taxa de confiabilidade.

### Épico E4 — Roaming, Mobilidade e Detecção CSA / DFS
> **Requisitos:** `RF-09`, `RF-10`, `RF-12`, `RF-13`

- [ ] **E4.1 (`RF-09`)** Detector de troca de BSSID no mesmo SSID via `NetworkCallback` / `WifiInfo`, emitindo `RoamingEvent` (`BSSID Antigo → BSSID Novo`).
- [ ] **E4.2 (`RF-10`)** Probe de ping contínuo para capturar RSSI no disparo, RSSI no novo AP e **gap L3 (ms)** do handoff.
- [ ] **E4.3 (`RF-12`, `RF-13`)** Monitor contínuo de `WifiInfo.frequency`: detectar mudança de canal sem desconexão de SSID, disparar alerta **Canal Antigo → Canal Novo**, identificar canal **DFS (5 GHz)** e medir perda de pacotes.

### Épico E5 — EAP (Enterprise) e Passpoint (Hotspot 2.0)
> **Requisitos:** `RF-14`, `RF-15`, `RF-16`

- [ ] **E5.1 (`RF-14`)** Configuração e teste de `WifiNetworkSuggestion` com `WifiEnterpriseConfig` (**EAP-TLS, PEAP, EAP-SIM, EAP-AKA, EAP-AKA'**).
- [ ] **E5.2 (`RF-15`)** Exibição de método EAP ativo, status do certificado, tempo total de autenticação e linha do tempo do handshake (Modo Engenharia).
- [ ] **E5.3 (`RF-16`)** Telemetria **Passpoint (HS2.0)** via `WifiInfo`: badge Passpoint, FQDN, nome amigável, status (*Home* vs. *Roaming Partner*) e descoberta ANQP.

### Épico E6 — TDLS, Wi-Fi Aware (NAN), Wi-Fi Direct (P2P) e RTT
> **Requisitos:** `RF-19`, `RF-20`, `RF-21`, `RF-22`, `RF-23`

- [ ] **E6.1 (`RF-19`, `RF-20`)** Controle **TDLS**: `isTdlsSupported`, `setTdlsEnabled(ip/mac)`, status da rota (**Via AP** vs. **Túnel Direto TDLS**) e comparativo de latência.
- [ ] **E6.2 (`RF-21`)** Descoberta **Wi-Fi Aware (NAN)** via `WifiAwareManager` (*Publish/Subscribe*, lista de pares e tempo de descoberta).
- [ ] **E6.3 (`RF-22`)** **Data-Path NAN (NDP)** entre dispositivos Aware, exibindo IPv6 link-local gerado e enviando payload de teste.
- [ ] **E6.4 (`RF-23`)** **Wi-Fi Direct (P2P)** (Group Owner) e **Wi-Fi RTT (802.11mc/az)** com distância média e desvio padrão.

### Épico E7 — Modo Engenharia: Ponte ADB (`bridge_agent.py`), SAR, MHS e Parsers Low-Level
> **Requisitos:** `RF-11`, `RF-15 (handshake)`, `RF-17`, `RF-18`, `RF-24`, `RF-25`, `RNF-02`

- [ ] **E7.1 (`RNF-02`)** Projeto Python `host-bridge/` (`bridge_agent.py`) com servidor WebSocket (`ws://127.0.0.1:9090`), helper `adb reverse tcp:9090 tcp:9090` e protocolo JSON versionado.
- [ ] **E7.2 (`RNF-02`)** Cliente WebSocket resiliente em `:core:engineering-bridge` com auto-reconexão e ativação automática do Modo Engenharia.
- [ ] **E7.3 (`RF-11`, `RF-13`, `RF-15`)** Parsers de `adb logcat -v epoch` (`wpa_supplicant`, `WifiService`): classificação de Roaming (**802.11r FT / 802.11k/v / Legado**), eventos **CSA/DFS** e etapas do handshake **EAP**.
- [ ] **E7.4 (`RF-17`, `RF-18`)** Coleta de **MHS (SoftAP)** via `dumpsys wifi` / `ip neigh` (e `SoftApCallback` privilegiado): banda/canal, largura, clientes (IP/MAC) e badge **STA+AP**.
- [ ] **E7.5 (`RF-24`, `RF-25`)** Monitor **SAR** via `dumpsys wifi` (`SarManager`): cenário ativo, correlação com sensor de proximidade e alerta de **TX Power Backoff**.

### Épico E8 — Integração com Ferramentas Externas (Wireshark e Nmap)
> **Requisitos:** Seção 6 da Especificação

- [ ] **E8.1 (Wireshark — Modo Padrão)** Captura L3/L4 via `VpnService` local exportando `.pcapng` sincronizado.
- [ ] **E8.2 (Wireshark — Modo Engenharia)** Controle remoto no `bridge_agent.py` para disparar `tshark` (Modo Monitor OTA) / `tcpdump` gerando `.pcapng` sincronizado.
- [ ] **E8.3 (Nmap — Modo Padrão)** TCP Connect Scan (`-sT`) e descoberta básica via Kotlin Coroutines.
- [ ] **E8.4 (Nmap — Modo Engenharia)** Execução Nmap no host (`-sS`, `-O`, `-sV`, NSE) com conversão XML (`-oX -`) → JSON para exibição no app.

---

## 3. Decisões Técnicas (`D1–D6`)

| ID | Decisão | Justificativa | Status |
| :---: | :--- | :--- | :---: |
| **D1** | **Transporte da Ponte ADB via `adb reverse tcp:9090`** | Mantém telemetria ativa via USB mesmo com Wi-Fi desconectado/alternando durante testes. | Fechada |
| **D2** | **Compilação do `iPerf3` como `.so` (JNI) via CMake** | Contorna W^X / SELinux do Android 10+ e permite streaming em tempo real via `callbackFlow`. | Fechada |
| **D3** | **Gráficos em Vico + Throttling de 250 ms** | Baixo consumo de CPU em Compose, cumprindo `RNF-04` (< 5% CPU). | Fechada |
| **D4** | **Persistência Room em lotes + Export streaming** | Evita OOM em sessões longas e garante exportação CSV/JSON consistente. | Fechada |
| **D5** | **Dual-Mode gerenciado via Hilt** | Alternância limpa entre coletores SDK e coletores ADB/privilegiados no mesmo APK. | Fechada |
| **D6** | **Timestamps duplos (`UTC ms` + `elapsedRealtimeNanos`)** | `UTC ms` sincroniza com Wireshark/logcat; `elapsedRealtimeNanos` mede gaps monotônicos precisos. | Fechada |

---

## 4. Matriz de Riscos (`R1–R5`)

| ID | Risco | Prob. | Impacto | Mitigação |
| :---: | :--- | :---: | :---: | :--- |
| **R1** | Throttling de `WifiManager.startScan()` (4 scans / 2 min) | Alta | Médio | Orientar uso de *Developer Options → Wi-Fi scan throttling* e usar `NetworkCallback` passivo. |
| **R2** | Variação de formato de `dumpsys wifi` / `SarManager` entre OEMs | Alta | Alto | Parsers resilientes com regex versionado + testes unitários com fixtures reais (Android 11–16). |
| **R3** | Complexidade de cross-compile do `libiperf` com NDK | Média | Médio | Fixar versão estável via CMake e validar ABI `arm64-v8a` primeiro. |
| **R4** | `VpnService` impactar medições de throughput KPI | Média | Alto | Desabilitar captura VPN durante cKPI por padrão; priorizar `tshark` OTA no Modo Engenharia. |
| **R5** | Otimização agressiva de bateria encerrando `ForegroundService` | Média | Médio | Solicitar `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` e monitorar estado do serviço na UI. |
