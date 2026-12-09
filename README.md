# 🔍 WiFiLens

**Aplicativo Android para Engenharia e Garantia de Qualidade (QA) de conectividade Wi-Fi**, projetado para tornar visíveis em tempo real comportamentos de rede normalmente ocultos em logs de texto.

## Arquitetura Dual-Mode

- **Modo Padrão (SDK — sem Root):** opera em qualquer dispositivo Android comercial (API 30+), utilizando APIs oficiais (`WifiManager`, `ConnectivityManager`, `WifiAwareManager`, `WifiRttManager`, `VpnService`) e `libiperf` embarcado via NDK.
- **Modo Engenharia (Ponte ADB / Privilegiado):** ativado automaticamente via `adb reverse tcp:9090` (`ws://127.0.0.1:9090`) com o agente host Python (`bridge_agent.py`) ou em builds `userdebug`/System App, desbloqueando telemetria de baixo nível (SAR, handshake EAP, 802.11r/k/v, CSA/DFS, clientes MHS/SoftAP e captura OTA sincronizada com `tshark` e `nmap`).

## Estrutura Planejada do Repositório

```text
WiFiLens/
├── app/                          # Host Android, Hilt DI, Navigation e ForegroundService
├── core/
│   ├── model/                    # Data classes puras (WifiSnapshot, TimelineEvent, MloLink, SarState)
│   ├── data/                     # Room DB (buffer de sessão), Exportadores CSV/JSON
│   ├── network-sdk/              # Wrappers: WifiManager, ConnectivityManager, Aware, RTT, TDLS
│   ├── engineering-bridge/       # Cliente WebSocket para ponte ADB + Parsers de log
│   └── iperf-ndk/                # Código C/C++ (CMake), libiperf e ponte JNI para Kotlin
├── feature/
│   ├── dashboard/                # Barra de badges fixa + Gráfico da Timeline Unificada (Vico)
│   ├── active-tests/             # Runner iPerf3, Ping v4/v6 paralelo, COEX (BLE) e Stress Loops
│   └── proximity/                # Telas de controle para Wi-Fi Aware (NAN), P2P e RTT
├── host-bridge/                  # Agente Python (bridge_agent.py) para Modo Engenharia via ADB
├── tools/
│   └── gerar-espelhos.py         # Gera os espelhos de docs/ a partir do Databook (Obsidian)
└── docs/
    ├── SPECIFICATION.md          # Especificação Técnica e Arquitetura completa
    └── BACKLOG.md                # Backlog estruturado por épicos (E0–E10), decisões e riscos
```

## Stack Tecnológica

- **Android / UI:** Kotlin, Jetpack Compose, Material 3, **Vico** (gráficos em tempo real)
- **Concorrência & DI:** Kotlin Coroutines, `StateFlow` / `SharedFlow`, Hilt
- **Persistência & Export:** Room (batching) + `kotlinx.serialization` (streaming CSV/JSON)
- **Nativo (NDK):** CMake + `libiperf` (`.so` para `arm64-v8a` / `armeabi-v7a`) + JNI
- **Host Bridge:** Python + WebSocket (`adb reverse tcp:9090`) + `tshark` / `nmap`

## Documentação

- [Especificação Técnica e Arquitetura](docs/SPECIFICATION.md) — requisitos `RF-01`–`RF-32`, `RNF-01`–`RNF-04` e arquitetura Dual-Mode
- [Backlog de Execução](docs/BACKLOG.md) — épicos `E0`–`E10`, decisões `D1`–`D13` e riscos `R1`–`R10`

> ⚠️ Os dois arquivos em `docs/` são **espelhos gerados**. A fonte da verdade é o Databook
> (Obsidian), vault `Databook`, pasta `Projetos/WiFiLens` — edite a nota original, não o espelho.

### Regerar os espelhos

```bash
python3 tools/gerar-espelhos.py
```

O script lê as notas do vault e reescreve `docs/SPECIFICATION.md` e `docs/BACKLOG.md`
(remove o frontmatter, resolve os wikilinks e insere o cabeçalho de espelho). Ele não
assume que o vault existe: se não encontrar a pasta, para com mensagem em vez de gerar
arquivo vazio.

| Opção | Variável de ambiente | Padrão |
| :--- | :--- | :--- |
| `--vault` | `WIFILENS_VAULT` | `~/Databook/Projetos/WiFiLens` |
| `--out` | `WIFILENS_DOCS` | `docs/` deste repositório |
| `--ref-commit` | `WIFILENS_REF_COMMIT` | `ae4b7d3` |
| `--data` | — | hoje |

`--ref-commit` é o commit **de código** ao qual a documentação foi alinhada — não o `HEAD`,
já que o commit que publica o espelho vem depois dele.

## Como construir

### Pré-requisitos

| Item | Versão | Observação |
| :--- | :--- | :--- |
| Android Studio | atual | gera o Gradle wrapper no primeiro *sync* |
| JDK | 17+ (o JBR do Studio serve) | para build por linha de comando: `JAVA_HOME` apontando para ele |
| Android SDK Platform | API 37 (`compileSdk`) | instalado via SDK Manager |
| NDK + CMake | — | **só para o `:core:iperf-ndk` (E3)**; o módulo compila sem eles hoje |

### Primeiro build

1. Abra a pasta `WiFiLens/` no Android Studio (o wrapper ja esta versionado).
2. O Studio cria o `local.properties` com `sdk.dir` apontando para o seu SDK.
3. `./gradlew :app:assembleDebug`

### Versões

Todas as versões ficam centralizadas em [`gradle/libs.versions.toml`](gradle/libs.versions.toml) —
Gradle 9.9.3, AGP 9.5.3, Kotlin 2.4.21, KSP 2.3.15, Hilt 2.61, Room 2.8.5, Compose BOM 2026.09.00 e Vico 3.4.0.

Os níveis de SDK também vêm do catálogo: `compileSdk = 37` (plataforma já instalada na máquina),
`targetSdk = 36` e `minSdk = 30`, conforme `RNF-01`.
