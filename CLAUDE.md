# CLAUDE.md

Briefing operacional do WiFiLens. Lido automaticamente no início de cada sessão.

**O que é:** app Android de engenharia/QA de Wi-Fi que torna visível em tempo real o que
normalmente só aparece em `adb logcat` e PCAP. Arquitetura Dual-Mode: Modo Padrão (SDK, sem
root) e Modo Engenharia (ponte ADB, ainda não implementado).

**Antes de planejar qualquer feature, leia:**
- [`docs/SPECIFICATION.md`](docs/SPECIFICATION.md) — requisitos `RF-01..RF-32` e `RNF-01..RNF-04`
- [`docs/BACKLOG.md`](docs/BACKLOG.md) — épicos `E0–E10`, decisões `D1–D13`, riscos `R1–R10`

Referencie sempre o identificador (`RF-09`, `E4.2`, `D4`) ao descrever trabalho.

**Os dois arquivos em `docs/` são espelhos gerados** do Databook (Obsidian), vault
`Databook`, pasta `Projetos/WiFiLens`. Não edite o espelho: altere a nota original e rode
`python3 tools/gerar-espelhos.py`. Marcar uma tarefa do backlog como feita é edição da
nota, não do arquivo versionado.

---

## Comandos

`JAVA_HOME` **não** está no ambiente. Todo comando Gradle precisa dele:

```powershell
$env:JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"; .\gradlew.bat :app:assembleDebug
```

| Tarefa | Comando (após setar `JAVA_HOME`) |
| :--- | :--- |
| Build debug | `.\gradlew.bat :app:assembleDebug` |
| Testes unitários | `.\gradlew.bat :core:model:test` |
| Instalar nos conectados | `.\gradlew.bat installDebug` |

`adb` também não está no PATH: `$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe`

Não existe build de release instalável — o bloco `release` não tem `signingConfig`.

---

## ⚠️ Versões travadas — não suba sem ler

Estas três travas foram descobertas quebrando o build. Subir qualquer uma reintroduz a falha:

| Dependência | Versão | Por que está travada |
| :--- | :--- | :--- |
| **Kotlin** | `2.4.21` | Hilt 2.61 (o mais recente) só lê metadata até 2.4. Com Kotlin 2.5 o KSP falha com `[Hilt] Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0`. |
| **Compose BOM** | `2026.09.00` | Compose 1.13.x exige `compileSdk >= 37.1`. A plataforma instalada é `android-37.0`. Subir a BOM quebra o `checkDebugAarMetadata`. |
| **AGP** | `9.5.3` | AGP 9 traz Kotlin embutido e **rejeita** o plugin `org.jetbrains.kotlin.android`. Não readicione esse plugin em módulo Android. |

Todas as versões vivem em [`gradle/libs.versions.toml`](gradle/libs.versions.toml), incluindo
`compileSdk = 37`, `targetSdk = 36`, `minSdk = 30`. Nunca escreva versão literal num
`build.gradle.kts`.

---

## Módulos e regras de dependência

```
:app                      host: Hilt, MainActivity, ForegroundService, TelemetryEngine
:feature:dashboard        UI sem estado (recebe TelemetryState, devolve callbacks)
:feature:active-tests     vazio — E3
:feature:proximity        vazio — E6
:core:network-sdk         ÚNICO módulo que importa android.net.wifi
:core:data                Room, batching, exportadores
:core:engineering-bridge  interface EngineeringBridge + impl vazia (E7)
:core:iperf-ndk           esqueleto CMake/JNI, externalNativeBuild comentado (E3)
:core:model               Kotlin JVM puro — SEM dependência do Android
```

Regras que mantêm isso de pé:

- **`:core:model` não pode importar nada do Android.** É módulo JVM; é por isso que os testes
  rodam em milissegundos. Lógica derivável (classificação de evento, cálculo de canal,
  acumulação de estatística) vai aqui para ser testável sem emulador.
- **Só `:core:network-sdk` toca o framework Wi-Fi.** Qualquer wrapper novo de `WifiManager`,
  `ConnectivityManager`, Aware ou RTT entra lá.
- **Features não têm estado próprio.** `DashboardScreen` recebe `TelemetryState` e callbacks.
  O ViewModel fica no `:app` — isso evita a feature depender do serviço.
- **Guards de versão só em `DeviceCapabilities`.** Não espalhe `Build.VERSION.SDK_INT` pelo
  código; adicione uma flag lá e consulte.
- Código-fonte em `src/main/kotlin/`, não `src/main/java/`.

---

## Armadilhas de API já mapeadas

Não refaça estas descobertas:

- **Largura de canal não existe no `WifiInfo`.** Só no `ScanResult`. O `ScanCache` indexa o
  último scan por BSSID e o coletor de link consulta de lá.
- **802.11k/v/r só sai dos Information Elements** do beacon: ID 54 (Mobility Domain → 11r),
  ID 70 (RM Enabled Capabilities → 11k), ID 127 bit 19 (BSS Transition → 11v).
- **`LinkProperties.getStackedLinks()` é `@SystemApi`.** O CLAT é detectado enumerando
  interfaces à procura de `v4-<iface>`.
- **`InetAddress.isReachable()` não mede ICMP** sem root — cai para TCP na porta 7. O ping usa
  `/system/bin/ping` e `/system/bin/ping6` via `ProcessBuilder`.
- **`WifiManager.startScan()` é limitado a 4 chamadas / 2 min** (risco `R1`). O coletor respeita
  35 s e também escuta scans disparados por outros apps.
- **Confirme assinatura de API antes de escrever**, em vez de descobrir em ciclo de build:
  `javap -classpath "$env:LOCALAPPDATA\Android\Sdk\platforms\android-37.0\android.jar" android.net.wifi.MloLink`

---

## Convenções

- **Comentários e KDoc em português sem acentuação** (ASCII), explicando **por quê**, não o quê.
- **Strings de UI com acentuação normal**, em `strings.xml`.
- **Mensagens de commit em inglês**, conventional commits (`feat:`, `fix:`, `chore:`),
  corpo explicando motivo e citando os identificadores do backlog.
- Timestamps: **sempre** o par `EventClock(utcMs, elapsedNanos)` da decisão `D6`. UTC cruza com
  logcat e Wireshark; o monotônico é o único válido para medir gaps.
- Escrita no Room **só em lote**, via `BatchWriter` (decisão `D4`).

---

## Estado atual

Fechados: `E0.2`–`E0.8`, `E1.1`–`E1.6`, `E2.1`, `E2.3`, `E2.4`.

**Parcial / pendente:**
- `E2.2` — o gráfico é Canvas (`TimelineChart.kt`), não Vico. Faltam os marcadores verticais de
  evento. A dependência do Vico está declarada e **não usada**.
- `E2.5` — nenhum perfilamento de CPU feito.
- `E3`–`E8` — não iniciados. NDK e CMake não estão instalados nesta máquina.
- `E9` (dívidas técnicas) e `E10` (validação em hardware real) — abertos; só `E9.6`
  (alinhamento da especificação ao build real) está fechado.

**Validado só em emulador** (API 37): link L2, pilha IP, ping v4/v6, scan, timeline, export
CSV/JSON, ciclo do ForegroundService.

**Nunca exercitado com hardware real:**
- MLO e Wi-Fi 7 — o emulador reporta `AP MLO Affiliated links: <none>`
- Parsing de IEs — o AP do emulador é sintético e não anuncia IEs de mobilidade
- Roaming e CSA — `TimelineEventDetector` **não tem teste unitário** e nunca viu um handoff

Não afirme que essas partes funcionam. Elas compilam.

**Bug conhecido:** marcação manual sem sessão ativa aparece na tela mas não persiste
(`recorder` é nulo).

---

## Ao implementar roaming (`E4`)

O campo `janela de deteccao` do evento de roaming é o intervalo entre dois polls (~1000 ms),
**não** o gap de tráfego. O `RF-10` pede o gap L3 real, que exige correlacionar o ping com a
janela do handoff — e ping a 1 Hz não resolve um *fast transition* 802.11r, que dura menos de
50 ms. Subir a cadência do ping é pré-requisito do `E4.2`.
