# WiFiLens — Backlog de Execução

> ⚠️ **Documento espelhado.** A fonte da verdade é o Databook (Obsidian), vault `Databook`,
> pasta `Projetos/WiFiLens`. Este arquivo é gerado a partir de lá — edite a nota original,
> não este espelho. Última geração: **2026-12-09**, commit de referência `ae4b7d3`.

Backlog escrito **a partir do código existente**, não da intenção original. O requisito que
cada épico atende está em [SPECIFICATION.md](SPECIFICATION.md).


---

## 🧭 0. Por que existe um Backlog v2

O **Backlog v1** *(Databook)* foi escrito **antes de existir código**, para validar se a ideia do WiFiLens se sustentava. Ele cumpriu esse papel e **permanece intacto como registro da hipótese original** — não é para ser editado.

Este Backlog v2 é diferente em natureza: ele parte do **código que existe**, não da intenção. A diferença prática está em três pontos:

1. **Separa "implementado" de "validado".** Num app de QA de Wi-Fi isso não é formalidade: boa parte do código só pode ser provada com rádio real. Código que compila e nunca viu um AP de verdade não está pronto — está *aguardando prova*.
2. **Registra as dívidas técnicas** que nasceram durante a implementação (épico **E9**), em vez de deixá-las espalhadas em comentários.
3. **Trata validação em hardware como épico próprio** (**E10**), e não como um passo implícito ao fim de cada tarefa.

| | Backlog v1 | Backlog v2 (este) |
| :--- | :--- | :--- |
| Parte de | Intenção | Código existente |
| Pergunta | "A ideia se sustenta?" | "O que falta para ser confiável?" |
| Status das tarefas | Binário (feito / não feito) | Em dois eixos (código / prova) |
| Dívidas técnicas | Não previstas | Épico E9 |
| Validação | Implícita | Épico E10 |

---

## 📊 1. Estado real em 2026-12-09

Base: commit `ae4b7d3` — 9 módulos Gradle, 45 arquivos Kotlin, 3.447 linhas, 11 testes unitários, APK debug de 64 MB, validado em emulador `Medium_Phone_API_37.0`.

### Legenda de status (dois eixos)

| Símbolo | Significa |
| :---: | :--- |
| ✅ | Implementado **e** provado em execução real |
| ⚙️ | Implementado e compila, **sem prova de comportamento** (falta hardware/cenário) |
| ⚠️ | Parcial — funciona, mas não entrega o requisito inteiro |
| ❌ | Não iniciado |

### Panorama por épico

| Épico | Código | Prova | Observação |
| :--- | :---: | :---: | :--- |
| **E0** Fundação | ✅ | ✅ | 9 módulos, Hilt, Room, ForegroundService |
| **E1** Telemetria L2/L3, Wi-Fi 7, MLO | ✅ | ⚙️ | L2/L3 provados; MLO e IEs nunca exercitados |
| **E2** Dashboard, Timeline, Export | ⚠️ | ⚙️ | Gráfico em Canvas; perfilamento não feito |
| **E3** iPerf3 NDK e testes ativos | ❌ | ❌ | Só o esqueleto CMake/JNI |
| **E4** Roaming, CSA, DFS | ⚠️ | ❌ | Detector existe; métricas de handoff não |
| **E5** EAP e Passpoint | ❌ | ❌ | |
| **E6** TDLS, Aware, P2P, RTT | ❌ | ❌ | Módulo vazio |
| **E7** Modo Engenharia (Ponte ADB) | ⚙️ | ❌ | Costura pronta, implementação vazia |
| **E8** Wireshark e Nmap | ❌ | ❌ | |
| **E9** Dívidas técnicas *(novo)* | ❌ | — | Criado neste backlog |
| **E10** Validação em hardware *(novo)* | ❌ | — | Criado neste backlog |

---

## 🗺️ 2. Roadmap revisado

```mermaid
flowchart LR
    AGORA["📍 Hoje<br>E0 ✅ · E1 ⚙️ · E2 ⚠️"] --> S1["🔧 Sprint A<br>E9 Dívidas<br>(remote, release, persistência)"]
    S1 --> S2["📊 Sprint B<br>E2.2 Vico + E2.5 Perfil<br>Fecha a Fase 1"]
    S2 --> S3["🔬 Sprint C<br>E10 Validação em DUT real<br>Prova E1 e E4"]
    S3 --> F2["🚀 Fase 2<br>E3 iPerf3 NDK · E4 Roaming"]
    F2 --> F3["🧭 Fase 3<br>E5 EAP/Passpoint · E6 Proximidade"]
    F3 --> F4["🛠️ Fase 4<br>E7 Ponte ADB · E8 Wireshark/Nmap"]
```

**A mudança de ordem em relação ao v1:** o v1 ia direto da Fase 1 para o iPerf3. Aqui entram antes um sprint de dívidas (**E9**) e um de validação (**E10**). O motivo é simples — sem build assinado não há como levar o app para a bancada, e sem levar o app para a bancada o E1 continua sendo promessa.

---

## 📦 3. Backlog por épicos

### 🧱 Épico E0 — Fundação Arquitetural
> **Status: ✅ Fechado e provado.** `RNF-01`, `RNF-02`, `RNF-03`

- [x] **E0.1** Documentação no Databook e repositório Git inicializado
- [x] **E0.2** Scaffold Gradle multi-módulo (9 módulos + version catalog)
- [x] **E0.3** `DeviceCapabilities` centralizando guards de versão e hardware
- [x] **E0.4** Hilt com `@Binds` trocável para o Dual-Mode (`BridgeModule.kt`)
- [x] **E0.5** Entidades puras em `:core:model` (Kotlin JVM, sem Android)
- [x] **E0.6** Room com `BatchWriter` (200 itens ou 2 s)
- [x] **E0.7** `TelemetryForegroundService` com `merge()` e timestamps duplos (`D6`)
- [x] **E0.8** Permissões runtime gated por API level

> 💡 **Desvio de parâmetro a registrar:** a spec pedia `compileSdk 35/36` e `targetSdk 35`. O build real usa `compileSdk 37` e `targetSdk 36`, por ser a plataforma instalada. O `minSdk 30` foi mantido conforme `RNF-01`. ✅ **Especificação alinhada em 2026-12-09** (`E9.6`).

---

### 📡 Épico E1 — Telemetria L2/L3, Wi-Fi 7 e MLO
> **Status: ⚙️ Código completo, prova parcial.** `RF-01` a `RF-08`

- [x] **E1.1 (`RF-01`)** Coletor de link L2 — ✅ provado (SSID, BSSID, RSSI −50 dBm, canal 6, 20 MHz, supplicant `COMPLETED`)
- [x] **E1.2 (`RF-02`)** Scanner + parser de IEs — ⚙️ **o parser nunca viu um beacon real**; o AP do emulador é sintético e a coluna k/v/r saiu `—`
- [x] **E1.3 (`RF-03`)** Log de transições de estado — ✅ provado
- [x] **E1.4 (`RF-04`, `RF-05`)** Parser de `LinkProperties` — ✅ provado (Dual-Stack, `wlan0`, IPv4/IPv6/gateway/4 DNS)
- [x] **E1.5 (`RF-06`)** Ping paralelo v4 ‖ v6 e DNS A/AAAA — ✅ provado
- [x] **E1.6 (`RF-07`, `RF-08`)** Wi-Fi 7 e MLO — ⚙️ **compila e nunca executou**; o emulador reporta `AP MLO Affiliated links: <none>`

**Pendências de prova movidas para o E10:** E10.2 (IEs), E10.3 (MLO).

---

### 📊 Épico E2 — Dashboard, Timeline e Exportação
> **Status: ⚠️ Parcial.** `RF-29` a `RF-32`, `RNF-04`

- [x] **E2.1 (`RF-29`)** Barra de badges fixa — ✅ provado
- [ ] **E2.2 (`RF-30`)** ⚠️ **Em débito com a decisão `D3`.** Hoje o gráfico é um `Canvas` próprio. Faltam os **marcadores verticais de evento** (CSA, Roaming, SAR, queda L3) — que são justamente a razão de ter escolhido Vico.
  - [ ] **E2.2a** Substituir o Canvas por Vico 3.4.0 (já declarado no catalog)
  - [ ] **E2.2b** Implementar marcadores verticais coloridos por `TimelineEventType`
  - [ ] **E2.2c** Confirmar que o throttling de 250 ms continua respeitado
- [x] **E2.3 (`RF-31`)** Marcação manual — ⚠️ grava com timestamp, **mas não persiste sem sessão ativa** (ver `E9.3`)
- [x] **E2.4 (`RF-32`)** Export CSV/JSON em streaming + FileProvider — ✅ provado (47 linhas CSV, 61 snapshots JSON validados em parser)
- [ ] **E2.5 (`RNF-04`)** Perfilar 30 min contínuos no Android Studio Profiler e provar overhead < 5% de CPU

> ⚠️ **O `RNF-04` é o único requisito não funcional sem nenhuma medição.** Ele não é cosmético: se o app consumir CPU demais, ele distorce as próprias medições de throughput cKPI que deveria observar. Enquanto o E2.5 não rodar, todo número de KPI colhido pelo WiFiLens carrega uma ressalva.

---

### 🚀 Épico E3 — Motor iPerf3 Nativo (NDK) e Testes Ativos
> **Status: ❌ Esqueleto apenas.** `RF-26`, `RF-27`, `RF-28`

Escopo inalterado em relação ao v1. O módulo `:core:iperf-ndk` tem 11 linhas: `CMakeLists.txt` e a ponte JNI prontos, com `externalNativeBuild` **comentado**.

- [ ] **E3.0** *(novo)* Instalar NDK e CMake na máquina de build e vendorizar o `libiperf` (tarball de versão fixa, conforme mitigação de `R3`)
- [ ] **E3.1 (`RF-26`)** CMake compilando `libiperf.so` para `arm64-v8a` (validar esta ABI primeiro) e `armeabi-v7a`
- [ ] **E3.2 (`RF-26`)** Ponte JNI `iperf_jni.cpp` — TCP/UDP, UL/DL/Bidirecional, `-P`, Jitter, Packet Loss
- [ ] **E3.3 (`RF-26`)** Callbacks de intervalo (500 ms / 1 s) de C++ para Kotlin via `callbackFlow`
- [ ] **E3.4 (`RF-27`)** Modo COEX — throughput 2.4 GHz em paralelo a scan BLE contínuo
- [ ] **E3.5 (`RF-28`)** Loops de estresse configuráveis com placar de confiabilidade

---

### 🧭 Épico E4 — Roaming, Mobilidade e CSA / DFS
> **Status: ⚠️ Detecção existe, métricas não.** `RF-09`, `RF-10`, `RF-12`, `RF-13` + `RF-33`–`RF-35` *(propostos)*

O `TimelineEventDetector` já é uma **função pura** que compara dois snapshots e deduz roaming, CSA e DFS — coberta por testes unitários com fixtures. O que falta é tudo que exige medir o *impacto* do evento.

- [x] **E4.1 (`RF-09`)** Detector de troca de BSSID no mesmo SSID — ⚙️ provado só em teste unitário
- [ ] **E4.2 (`RF-10`)** Capturar RSSI no disparo, RSSI no novo AP e **gap L3 em ms** do handoff
- [x] **E4.3a (`RF-12`)** Detecção de mudança de canal sem desconexão — ⚙️ provado só em teste unitário
- [x] **E4.3b (`RF-13`)** Identificação de canal DFS (`WifiChannels.kt`) — ⚙️
- [ ] **E4.3c (`RF-13`)** Correlacionar perda de pacotes com a transição de canal

#### Identidade MAC durante a mobilidade *(propostas de 2026-12-09)*

O BSSID — o MAC do rádio do AP — **já é coletado** e é o que alimenta a detecção de roaming. As tarefas abaixo não pedem dado novo do framework: extraem mais leitura do dado que já existe.

- [ ] **E4.4 (`RF-33` proposto)** **Tabela de BSSIDs da sessão.** Acumular, por BSSID visitado: tempo de permanência, RSSI médio, RSSI no momento do handoff, nº de retornos e banda. Hoje o roaming só aparece como evento pontual na timeline; acumulado, ele vira um mapa de cobertura da caminhada
- [ ] **E4.5 (`RF-34` proposto)** **Distinguir *band steering* de roaming entre APs.** Comparar o BSSID antigo e o novo: um mesmo AP físico costuma expor BSSIDs que diferem apenas nos últimos bits do último octeto, enquanto outro AP muda os octetos centrais. Marcar o evento como *mesmo AP (provável)* ou *outro AP*
- [ ] **E4.6 (`RF-35` proposto)** **Identificar o fabricante pelo OUI.** Embarcar tabela OUI (3 primeiros octetos → fabricante), funcionando offline, e exibir o nome na timeline e na tabela do `E4.4`. Numa rede mista, ver `Cisco → Aruba` explica na hora um roaming lento
- [ ] **E4.7 (`RF-36` proposto)** 🔍 **Spike: MAC do gateway e troca de domínio L2.** Investigar se o MAC do gateway é obtível no Modo Padrão em API 30+ — `/proc/net/arp` foi restringido a partir do Android 10 e **a situação atual não foi confirmada**. Se for viável, detectar mudança do MAC do gateway após um roaming: ela indica troca de domínio L2, o roaming que derruba conexões mesmo parecendo bem-sucedido na camada Wi-Fi. **Fechar o spike antes de abrir a implementação**

> 💡 **Por que o MAC do próprio aparelho não aparece aqui.** A randomização do Android é **por SSID**, não por AP: o DUT mantém o mesmo endereço ao saltar entre APs da mesma rede — é justamente isso que permite ao 802.11r fazer *fast transition*. Como ele não muda durante o roaming, não é um dado de mobilidade. A leitura dele é outra necessidade, e está no `E7.7`.

---

### 🔐 Épico E5 — EAP (Enterprise) e Passpoint
> **Status: ❌ Não iniciado.** `RF-14`, `RF-15`, `RF-16` — escopo inalterado em relação ao v1.

- [ ] **E5.1 (`RF-14`)** `WifiNetworkSuggestion` + `WifiEnterpriseConfig` (EAP-TLS, PEAP, SIM, AKA, AKA')
- [ ] **E5.2 (`RF-15`)** Método EAP ativo, status do certificado e tempo de autenticação
- [ ] **E5.3 (`RF-16`)** Telemetria Passpoint: badge, FQDN, nome amigável, *Home* vs. *Roaming Partner*, ANQP

---

### 📶 Épico E6 — TDLS, Wi-Fi Aware (NAN), P2P e RTT
> **Status: ❌ Não iniciado.** `RF-19` a `RF-23` — escopo inalterado. `:feature:proximity` está vazio.

- [ ] **E6.1 (`RF-19`, `RF-20`)** Controle TDLS e comparativo de latência Via AP vs. Túnel Direto
- [ ] **E6.2 (`RF-21`)** Descoberta NAN (*Publish*/*Subscribe*) com tempo de descoberta
- [ ] **E6.3 (`RF-22`)** Data-Path NAN (NDP) com IPv6 link-local e payload de teste
- [ ] **E6.4 (`RF-23`)** Wi-Fi Direct (Group Owner) e Wi-Fi RTT com distância média e desvio padrão

> ⚠️ **E6.2 a E6.4 exigem dois aparelhos.** Isso não é detalhe de execução: é um pré-requisito de bancada que precisa estar reservado antes do épico começar.

---

### 🛠️ Épico E7 — Modo Engenharia (Ponte ADB)
> **Status: ⚙️ Costura pronta, conteúdo vazio.** `RF-11`, `RF-17`, `RF-18`, `RF-24`, `RF-25`, `RNF-02`

A interface `EngineeringBridge` existe com a implementação vazia `SdkOnlyEngineeringBridge` ligada por Hilt. **Quando o `bridge_agent.py` existir, troca-se o `@Binds` em `BridgeModule.kt` e nada mais no app precisa mudar** — nenhuma tela pergunta "estou em Modo Engenharia?". Essa é a decisão `D5` funcionando como projetada.

- [ ] **E7.1 (`RNF-02`)** `host-bridge/bridge_agent.py` com WebSocket em `ws://127.0.0.1:9090` e protocolo JSON versionado
- [ ] **E7.2 (`RNF-02`)** Cliente WebSocket resiliente com auto-reconexão em `:core:engineering-bridge`
- [ ] **E7.3 (`RF-11`, `RF-13`, `RF-15`)** Parsers sobre `adb logcat -v epoch`: classificação de roaming (802.11r / k/v / legado), frames CSA/DFS, etapas do handshake EAP
- [ ] **E7.4 (`RF-17`, `RF-18`)** MHS/SoftAP via `dumpsys wifi` / `ip neigh`, com badge STA+AP
- [ ] **E7.5 (`RF-24`, `RF-25`)** Monitor SAR via `SarManager`, correlação com sensor de proximidade e alerta de TX Power Backoff
- [ ] **E7.6** *(novo — mitigação de `R2`)* Montar um **corpus de fixtures de `dumpsys wifi`** de pelo menos 3 OEMs e 3 versões de Android **antes** de escrever os parsers do E7.3/E7.4
- [ ] **E7.7** *(novo)* **Expor o MAC real do DUT** via ponte (`ip link show wlan0` ou `dumpsys wifi`), junto do estado da randomização por SSID. No Modo Padrão `WifiInfo.getMacAddress()` devolve `02:00:00:00:00:00` e a leitura de `wlan0` por `NetworkInterface` é bloqueada — **este dado só existe no Modo Engenharia**

---

### 🌐 Épico E8 — Wireshark e Nmap
> **Status: ❌ Não iniciado.** Escopo inalterado em relação ao v1.

- [ ] **E8.1** Captura L3/L4 via `VpnService` exportando `.pcapng`
- [ ] **E8.2** Controle remoto de `tshark` (Modo Monitor OTA) / `tcpdump` pelo `bridge_agent.py`
- [ ] **E8.3** TCP Connect Scan (`-sT`) e descoberta de hosts via Coroutines
- [ ] **E8.4** Nmap completo no host (`-sS`, `-O`, `-sV`, NSE) com parsing de `-oX -`

---

### 🧹 Épico E9 — Dívidas Técnicas e Hardening *(novo)*
> **Objetivo:** pagar o que a implementação deixou pendente. Nada aqui é feature nova — é tornar confiável o que já existe.

- [ ] **E9.1** **Configurar `signingConfig` de release** com `keystore.properties` fora do versionamento. Hoje `assembleRelease` gera `app-release-unsigned.apk`, que o Android recusa instalar — **o debug é o único caminho**, e ele carrega `debuggable=true`
- [ ] **E9.2** **Publicar o repositório num remote Git.** Hoje ele existe só na máquina local
- [ ] **E9.3** **Corrigir a marcação manual sem sessão ativa.** O botão aceita o toque e o evento só vai para a tela — ou passa a persistir, ou a UI precisa desabilitar o botão
- [ ] **E9.4** **Migrar `getConnectionInfo()`**, deprecado desde o Android 12, para `NetworkCallback.onCapabilitiesChanged` + `WifiInfo` do `NetworkCapabilities`. Em cenários multi-network o método atual pode devolver dado de outra rede
- [ ] **E9.5** **Resolver a dependência ociosa do Vico** — usar (via `E2.2`) ou remover do catalog
- [x] **E9.6** ✅ *(2026-12-09)* **Especificação alinhada ao build real.** `RNF-01` reescrito com `compileSdk 37` / `targetSdk 36` e a distinção entre piso contratual e teto flexível; §5.3.1 (versões fixadas) e §5.3.2 (travas de Kotlin e Compose BOM) criadas; §7 passou a registrar o histórico de alinhamento e as divergências ainda abertas
- [ ] **E9.7** **Reavaliar o travamento de versões** (`D7`) assim que o Hilt passar a ler metadata do Kotlin 2.5
- [ ] **E9.8** *(novo)* **Formalizar `RF-33`–`RF-36` na Especificação.** As tarefas `E4.4`–`E4.7` e `E7.7` nasceram no backlog, não na spec. Enquanto não tiverem número de requisito registrado em [§3](SPECIFICATION.md), são propostas — e a divergência que o `E9.6` acabou de corrigir começa a se formar de novo. Decidir **antes de implementar**: entram como requisito ou ficam como melhoria sem RF?

---

### 🔬 Épico E10 — Validação em Hardware Real *(novo)*
> **Objetivo:** provar em rádio o que hoje só compila. **Este é o épico que separa o WiFiLens de um protótipo.**

Tudo que foi validado até agora saiu de um emulador com AP sintético. O app existe exatamente para enxergar fenômenos que o emulador **não produz** — o que significa que suas funções mais valiosas são justamente as menos provadas.

- [ ] **E10.1** **Preparar a bancada:** DUT real com Android 13+, Wi-Fi scan throttling desligado em *Opções do desenvolvedor* (`R1`), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` concedido (`R5`)
- [ ] **E10.2 (prova de `RF-02`)** Validar o **parser de Information Elements** contra um AP comercial que anuncie 802.11k/v/r — conferir contra `wpa_cli scan_results` ou captura OTA
- [ ] **E10.3 (prova de `RF-07`, `RF-08`)** Validar **Wi-Fi 7 e MLO** com DUT 802.11be associado a um AP 802.11be — `apMldMacAddress`, links afiliados, largura de 320 MHz
- [ ] **E10.4 (prova de `RF-09`, `RF-10`)** Validar **roaming real** com dois APs de mesmo SSID, medindo gap L3 em movimento
- [ ] **E10.5 (prova de `RF-12`, `RF-13`)** Validar **CSA e DFS** forçando troca de canal no AP
- [ ] **E10.6 (prova de `RNF-03`, `R5`)** Rodar sessão de 30 min com tela bloqueada em DUT de OEM com otimização agressiva de bateria
- [ ] **E10.7** **Cruzar um export CSV com um `adb logcat -v epoch`** da mesma janela e confirmar que os timestamps alinham. *Este é o teste que prova a decisão `D6` — e, com ela, a premissa central do produto*

---

## 🥇 4. Fila priorizada

| # | Item | Épico | Esforço | Por que agora |
| :---: | :--- | :---: | :---: | :--- |
| 1 | Publicar em remote Git | `E9.2` | Minutos | Hoje uma falha de disco apaga 4.615 linhas |
| 2 | `signingConfig` de release | `E9.1` | Baixo | Sem isso o app não sai da máquina de build |
| 3 | Preparar bancada e DUT | `E10.1` | Baixo | Destrava todo o E10 |
| 4 | Vico + marcadores de evento | `E2.2` | Médio | Fecha a `D3`; é o que torna a Timeline legível |
| 5 | Perfilamento de 30 min | `E2.5` | Médio | Único `RNF` sem medição; valida todo KPI futuro |
| 6 | Corrigir marcação sem sessão | `E9.3` | Baixo | Bug visível ao usuário de QA |
| 7 | Validar IEs e roaming em campo | `E10.2`, `E10.4` | Médio | Converte E1/E4 de ⚙️ para ✅ |
| 8 | Corpus de fixtures `dumpsys` | `E7.6` | Médio | Pré-requisito do E7; mitiga `R2` |

**Fases 1 a 3 fecham em `#7`.** Só depois disso vale abrir o E3 (NDK), que traz uma classe inteira de problemas novos de build.

---

## 🧭 5. Decisões Técnicas

### Decisões do v1 — reavaliadas

| ID | Decisão | Status agora |
| :---: | :--- | :--- |
| **D1** | Ponte ADB via `adb reverse tcp:9090` | ✅ Fechada — **não exercitada** (depende do E7) |
| **D2** | `iPerf3` como `.so` (JNI) via CMake | ✅ Fechada — **não exercitada** (depende do E3) |
| **D3** | Gráficos em Vico + throttling de 250 ms | ⚠️ **Em débito.** Throttling implementado; Vico substituído por `Canvas`. Ver `E2.2` |
| **D4** | Room em lotes + export streaming | ✅ Fechada e **provada** (`BatchWriter` 200/2 s; 61 snapshots exportados) |
| **D5** | Dual-Mode gerenciado via Hilt | ✅ Fechada e **provada** na estrutura (`@Binds` trocável, nenhuma tela consciente do modo) |
| **D6** | Timestamps duplos (`UTC ms` + `elapsedRealtimeNanos`) | ✅ Fechada e **provada** no export (`utc_ms` e `iso_utc` lado a lado). Prova final no `E10.7` |

### Decisões novas, nascidas da implementação

| ID | Decisão | Justificativa |
| :---: | :--- | :--- |
| **D7** | **Kotlin fixado em 2.4.21** (recuado de 2.5.0) | Hilt 2.61, a versão mais recente, ainda não lê metadata do Kotlin 2.5 (`maximum supported 2.4.0`). Vale checar isso antes de subir Kotlin em **qualquer** projeto com Hilt |
| **D8** | **`TelemetryEngine` mora no `:app`**, não num módulo core | Se estivesse no core, `:feature:dashboard` dependeria dele — e a feature passaria a depender do serviço. Mantendo a feature sem estado, ela fica previewável sem Wi-Fi nenhum |
| **D9** | **Largura de canal vem do `ScanCache`**, não do `WifiInfo` | O `WifiInfo` do link ativo simplesmente não expõe largura de canal; ela só existe no `ScanResult`. Efeito colateral aceito: a primeira linha do CSV sai com `channel_width_mhz` vazio |
| **D10** | **Ping real via `/system/bin/ping`** e `ping6`, não `InetAddress.isReachable()` | Sem root, `isReachable()` cai para handshake TCP na porta 7 — mede outra coisa e falha em redes que filtram a porta |
| **D11** | **CLAT detectado enumerando interfaces** (`v4-wlan0`) | `LinkProperties.getStackedLinks()` é `@SystemApi` e não está disponível para apps normais. A alternativa usa só API pública |
| **D12** | **Confirmar assinaturas de API com `javap`** antes de escrever código de versão nova | Verificar `android.net.wifi.MloLink` no `android.jar` da API 37 evitou ciclos de build de 3 minutos só para descobrir nome de método |
| **D13** | **Compose BOM recuado para 2026.09.00** | Compose 1.13.x exige `compileSdk ≥ 37.1`; a máquina de build tem 37.0 |

---

## ⚠️ 6. Matriz de Riscos reavaliada

| ID | Risco | Prob. | Impacto | Estado | Mitigação |
| :---: | :--- | :---: | :---: | :---: | :--- |
| **R1** | Throttling de `WifiManager.startScan()` (4 scans / 2 min) | Alta | Médio | 🔴 Aberto | Procedimento de bancada: desligar em *Opções do desenvolvedor* (`E10.1`); `NetworkCallback` passivo para o link ativo |
| **R2** | Variação de formato do `dumpsys wifi` / `SarManager` entre OEMs e versões | Alta | Alto | 🟡 Latente | Só se materializa no E7. Corpus de fixtures (`E7.6`) **antes** dos parsers |
| **R3** | Cross-compile do `libiperf` com OpenSSL/NDK | Média | Médio | 🟡 Latente | Versão fixa via tarball, features desnecessárias desligadas, `arm64-v8a` primeiro (`E3.0`) |
| **R4** | `VpnService` interferir em métricas de throughput | Média | Alto | 🟡 Latente | Captura VPN desligada por padrão em testes cKPI; priorizar `tshark` OTA |
| **R5** | `ForegroundService` morto por otimização de bateria OEM | Média | Médio | 🔴 Aberto | Validado só em emulador. `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` no onboarding + `E10.6` |
| **R6** | **Sem build de release assinado** *(novo)* | Alta | Alto | 🔴 Aberto | `E9.1`. Hoje só o debug instala, com `debuggable=true` |
| **R7** | **Repositório sem remote** *(novo)* | Média | Alto | 🔴 Aberto | `E9.2` |
| **R8** | **Validação concentrada em emulador** *(novo)* | Alta | Alto | 🔴 Aberto | Épico `E10`. O app foi feito para enxergar o que o emulador não produz |
| **R9** | **`getConnectionInfo()` deprecado** *(novo)* | Média | Médio | 🔴 Aberto | `E9.4` |
| **R10** | **Heurística de BSSID do `E4.5` é convenção de fabricante, não norma** *(novo)* | Média | Médio | 🟡 Latente | Rotular sempre como *provável*, nunca como fato; validar contra APs de pelo menos 2 fabricantes no `E10.4` antes de exibir sem ressalva |

---

## 🔗 7. Rastreabilidade RF → Estado

| RF | O que pede | Estado | Onde está / o que falta |
| :---: | :--- | :---: | :--- |
| `RF-01` | Link L2 completo | ✅ | `WifiTelemetryCollector` + `ScanCache` (`D9`) |
| `RF-02` | Scanner + IEs 802.11k/v/r | ⚙️ | `InformationElementParser`; prova no `E10.2` |
| `RF-03` | Log de estados L2 | ✅ | |
| `RF-04` | Detecção de pilha IP | ✅ | Detector disparou sozinho: `Sem IP → Dual-Stack` |
| `RF-05` | Detalhes de endereçamento | ✅ | Inclui CLAT via `D11` |
| `RF-06` | Ping e DNS paralelos v4/v6 | ✅ | `ParallelPingRunner` (`D10`) |
| `RF-07` | Identificação 802.11be | ⚙️ | Prova no `E10.3` |
| `RF-08` | Painel MLO | ⚙️ | Prova no `E10.3` |
| `RF-09` | Detecção de handoff | ⚙️ | `TimelineEventDetector`; prova no `E10.4` |
| `RF-10` | Métricas de roaming (gap L3) | ❌ | `E4.2` |
| `RF-11` | Classificação de roaming | ❌ | `E7.3` |
| `RF-12` | Monitoramento de canal | ⚙️ | Prova no `E10.5` |
| `RF-13` | Registro de CSA / DFS | ⚠️ | Detecta e marca DFS; falta correlação de perda (`E4.3c`) |
| `RF-14`–`RF-16` | EAP e Passpoint | ❌ | `E5` |
| `RF-17`–`RF-18` | MHS / SoftAP | ❌ | `E7.4` |
| `RF-19`–`RF-20` | TDLS | ❌ | `E6.1` |
| `RF-21`–`RF-23` | NAN, P2P, RTT | ❌ | `E6` |
| `RF-24`–`RF-25` | SAR | ❌ | `E7.5` |
| `RF-26`–`RF-28` | iPerf3, COEX, estresse | ❌ | `E3` |
| `RF-29` | Barra de badges fixa | ✅ | `StatusBadgeBar` |
| `RF-30` | Timeline unificada | ⚠️ | Canvas sem marcadores (`E2.2`) |
| `RF-31` | Marcação manual | ⚠️ | Não persiste sem sessão (`E9.3`) |
| `RF-32` | Export CSV / JSON | ✅ | Streaming paginado + FileProvider |

| RNF | Estado | Observação |
| :---: | :---: | :--- |
| `RNF-01` Compatibilidade de SDK | ✅ | `DeviceCapabilities` centraliza os guards |
| `RNF-02` Dual-Mode | ⚙️ | Costura pronta; prova depende do `E7` |
| `RNF-03` ForegroundService | ✅ | `isForeground=true types=dataSync`; prova OEM no `E10.6` |
| `RNF-04` Overhead < 5% CPU | ❌ | **Nenhuma medição** (`E2.5`) |

---

## ✅ 8. Definition of Done (revisada)

A mudança em relação ao v1 é a separação em dois níveis. Uma tarefa de telemetria **não fecha** no nível 2 sem rádio real.

**Nível 1 — Código pronto**
1. Compila para `arm64-v8a` com `minSdk 30`
2. Degrada graciosamente em Android 11–13 sem crash
3. Testes unitários cobrem os parsers com fixtures
4. Nenhuma API nova usada sem guard em `DeviceCapabilities`

**Nível 2 — Provado**
5. Exercitado em **DUT real**, não em emulador, no cenário que o requisito descreve
6. O dado exibido confere com uma fonte independente (`dumpsys`, `wpa_cli`, captura OTA ou `logcat`)
7. O evento aparece na Timeline **e** no export, com timestamps que cruzam com `adb logcat -v epoch`

**Nível 3 — Entregável**
8. Instalável a partir de um APK de **release assinado** (`E9.1`)
9. Modo Padrão funciona sem root e sem PC conectado
10. Modo Engenharia ativa e desativa sozinho ao conectar/desconectar o `bridge_agent.py`

---

## 📌 9. O que mudou em relação ao Backlog v1

| Mudança | Onde |
| :--- | :--- |
| E0 e E1 marcados como concluídos | §3 |
| Status passa a ter dois eixos (código / prova) | §1 |
| **E9 — Dívidas Técnicas** criado | §3 |
| **E10 — Validação em Hardware Real** criado | §3 |
| `D3` reclassificada como **em débito** | §5 |
| Decisões `D7`–`D13` adicionadas | §5 |
| Riscos `R6`–`R9` adicionados; `R1` e `R5` promovidos a abertos | §6 |
| Matriz de rastreabilidade RF → estado criada | §7 |
| DoD passa a ter 3 níveis | §8 |
| Ordem do roadmap: dívidas e validação **antes** do NDK | §2 |
| `E4.4`–`E4.7` (identidade MAC na mobilidade) e `E7.7` adicionados *(2026-12-09)* | §3 |
| `E9.8` criado para formalizar `RF-33`–`RF-36` | §3 |
| Risco `R10` adicionado | §6 |

> O **Backlog v1** *(Databook)* permanece como está — é o registro de que a ideia foi validada antes de virar código.
