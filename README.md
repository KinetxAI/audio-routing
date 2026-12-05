# Audio Routing

An open-source Windows 10 & Windows 11 desktop application for routing whole system audio simultaneously to multiple user-selected output devices with imperceptible delay, tight inter-device synchronization, and accurate actor lip-sync.

> **Implementation Progress**: Track all upcoming and completed tickets in [BLUEPRINT.md](BLUEPRINT.md).

---

## 1. Project Objective

By default, Windows 10 and Windows 11 play system audio through only **one output device at a time**. **Audio Routing** solves this so multi-device listening feels completely seamless—just like using a single native audio device (for example, two people watching a movie on one laptop using two Bluetooth headsets).

### Core Goals
- **Target Platform**: Windows 10 and Windows 11 (x64).
- **Audio Source**: Whole Windows system audio (YouTube, movies, music, games, system sounds).
- **Any Multi-Device Combination**:
  - Multiple devices of the **same type** (e.g., 2+ Bluetooth headsets/speakers, 2+ AUX outputs, 2+ USB audio devices).
  - Multiple devices of **different types** simultaneously (e.g., Bluetooth + Wired AUX + USB in any combination).
  - Independent on-the-fly selection of any number of output devices.
- **Strict Output Isolation**: Audio plays **strictly and only** on the devices selected by the user; unselected devices (such as Laptop Speakers) remain completely silent without manually changing Windows sound settings.
- **Auto-Accurate Out of the Box**: Everyday users should never need to understand milliseconds or audio engineering—actor lip-sync and inter-device sync work automatically by default, with manual calibration neatly tucked away under **Advanced / Expert Settings**.
- **100% Open Source & Zero Cost**: Built exclusively with open-source tooling and native Windows APIs—no closed-source drivers, no paid certificates, and no third-party virtual cable installs required.

---

## 2. Setup & Installation

> *Note: This section documents only what is currently set up and working in the repository. Additional setup steps will be added incrementally as corresponding tickets in [BLUEPRINT.md](BLUEPRINT.md) are completed.*

### Current Prerequisites
- **OS**: Windows 10 or Windows 11 (x64)
- **JDK**: **Java 25 (JDK 25 LTS)**
- **Build Tool**: **sbt** (`2.1.1`, as defined in `project/build.properties`) or **IntelliJ IDEA** with the Scala plugin

### Current Stack (`AR-001` – `AR-003`)
- **Language**: Scala `3.10.1` (compiled with `-no-indent`)
- **Effect Runtime**: Cats Effect `3.7.1`
- **Logging**: `log4cats-slf4j` `2.8.0` + `logback-classic` `1.5.38` (`logback.xml` color-coded console for dev; `logback-prod.xml` async rolling file via `LOG_DIR` / `LOG_LEVEL` for prod)
- **Configuration**: Typesafe Config (`src/main/resources/application.conf` loaded via `app.AppConfig`, with `storage.data-dir = ".temp"` git-ignored for local development)
- **UI**: Direct JavaFX `25` (`win` classifier) + AtlantaFX `2.1.0` + Ikonli Fluent UI `12.4.0`

### Clone & Run (Current Base Application)
```powershell
git clone <repository-url>
cd audio-routing
sbt compile
sbt run
```

This currently builds and launches the base JavaFX 25 desktop window configured from `application.conf` and managed by Cats Effect `Resource` + `Dispatcher[IO]`.

---

## 3. Architecture, Methods, Algorithms & Calculations

### 3.1 Core Audio Routing Approach — Zero-Driver Pure WASAPI ("Highest-Latency Primary + Mirror")

To stay 100% open source and avoid Windows kernel driver signing restrictions while maintaining strict output isolation and tight lip-sync, the application uses a **Highest-Latency Primary + Mirror** architecture (while preserving a pluggable `AudioCaptureSource` seam for future extensibility):

```text
Windows Apps (YouTube, Netflix, VLC, Games, System Sounds)
                         │
                         ▼  (Windows Audio Engine)
 ┌───────────────────────────────────────────────────────────────┐
 │  Primary Selected Device (Highest Latency, L_max)             │ ◄── Auto-set as Windows Default
 │  • Plays directly from Windows (unselected Speakers = SILENT) │     (Restored on stop / exit / crash)
 └──────────┬───────────────────────────────────┬────────────────┘
            │ Hardware / Wireless Output        │ WASAPI Loopback (~5–10 ms, digital pre-radio)
            ▼                                   ▼
      Ears (Primary)        ┌────────────────────────────────────────────────┐
                            │  Native Audio Engine (Off-Heap / Zero-GC)      │
                            │  • Lock-Free SPSC Ring Buffers + Delay Line    │
                            │  • Per-Device ASRC + PI Clock-Drift Control    │
                            │  • Master × Per-Device Smooth Gain Ramping     │
                            └───────────┬────────────────────────┬───────────┘
                                        ▼                        ▼
                               Secondary Device 1       Secondary Device 2 ... N
                               (IAudioClient3 Render)   (IAudioClient3 Render)
```

### 3.2 System Layer Split (Control Plane vs. Real-Time Data Plane)
- **JVM Control Plane & UI (JDK 25 + Scala 3 + Cats Effect + JavaFX 25)**:
  - Owns application lifecycle (`Resource`), device discovery state, Primary election, background live telemetry & latency learning fibers, crash-safe Windows default-device restoration, runtime settings persistence, async logging, and the modern Windows 11 UI.
- **Native Real-Time Data Plane (Tiny Rust DLL using Microsoft's `windows` crate)**:
  - Runs dedicated native OS threads (`MMCSS "Pro Audio"`) for WASAPI Loopback capture, off-heap lock-free ring buffers, ASRC resampling, and event-driven rendering—completely immune to JVM GC or safepoint pauses.
- **Native Interop**: **Java 25 Foreign Function & Memory API (`java.lang.foreign`)** calling a minimal flat C-ABI surface (~10 functions).

---

### 3.3 Primary Election & Delay Alignment Algorithm

Given $N$ user-selected output devices $D_1, D_2, \dots, D_N$ with estimated or calibrated total latencies $L(D_i)$:

1. **1-Device Fast Path**: If $N = 1$, set $D_1$ as Windows Default Output and bypass loopback entirely (**0 ms** added delay, **0%** audio engine overhead).
2. **Primary Election**: For $N \ge 2$, elect the **highest-latency** device as **Primary**:
   $$D_{\text{primary}} = \arg\max_i L(D_i), \qquad L_{\max} = L(D_{\text{primary}})$$
3. **Default Output Switch (Isolation + Native Lip-Sync)**:
   - Programmatically set $D_{\text{primary}}$ as the Windows Default Playback Device via `IPolicyConfig` (persisting the original default device first so it is always restored on stop, exit, or post-crash recovery).
   - Because $D_{\text{primary}}$ is the Windows Default Output, video players (YouTube, Netflix, VLC) query Windows `IAudioClock` and **natively delay video frames to match $L_{\max}$**, keeping actor lips synced automatically.
4. **Secondary Alignment Delay Calculation**:
   - Let $L_{\text{pipe}}$ be the measured software loopback-to-render pipeline latency (tracked in microseconds via `QueryPerformanceCounter`, target **~5–10 ms**).
   - For every Secondary device $D_i \neq D_{\text{primary}}$, compute its exact alignment buffer delay $\Delta_i$:
     $$\Delta_i = \max\Big(0,\; L_{\max} - \big(L(D_i) + L_{\text{pipe}}\big)\Big)$$

#### Worked Example
Suppose the user selects **Bluetooth A** ($180\text{ ms}$), **Bluetooth B** ($130\text{ ms}$), and **Wired AUX** ($10\text{ ms}$), with software pipeline $L_{\text{pipe}} = 8\text{ ms}$:
- **Primary**: `Bluetooth A` ($L_{\max} = 180\text{ ms}$) plays directly from Windows → hits ears at **$180\text{ ms}$**.
- **Secondary 1 (`Bluetooth B`)**: $\Delta_B = 180 - (130 + 8) = 42\text{ ms}$ → $8 + 42 + 130 =$ **$180\text{ ms}$**.
- **Secondary 2 (`Wired AUX`)**: $\Delta_{\text{AUX}} = 180 - (10 + 8) = 162\text{ ms}$ → $8 + 162 + 10 =$ **$180\text{ ms}$**.
- All three devices hit the listeners' ears at the **exact same millisecond**, aligned with video lip-sync, while unselected Laptop Speakers stay completely silent.

---

### 3.4 Four-Layer Latency Estimation & Calibration

Because Windows drivers vary in how accurately they report wireless delay (especially Bluetooth A2DP headsets with missing or stub AVDTP delay reporting), $L(D_i)$ is determined via four layers:

1. **WASAPI Live Measurement**: Query `IAudioClient::GetStreamLatency()`, shared-mode engine period, and `IAudioClock::GetPosition()` QPC presentation timestamps.
2. **Transport-Aware Guardrail**: Inspect Windows device properties to classify `Bluetooth`, `USB`, `AUX`, `HDMI`, and `Built-in` endpoints; apply a Bluetooth A2DP baseline fallback when a Bluetooth driver reports an unrealistically low stub delay so wireless devices always rank above wired outputs.
3. **Continuous Live Background Learning (EMA)**: Refine each device's steady-state latency over time during live playback via an Exponential Moving Average persisted by persistent Windows Device ID.
4. **Optional Manual Expert Calibration**: Tucked-away UI calibration (pair click-sync, visual-flash sync, and live ms fine-tuning) saved per Device ID; explicit manual calibrations override automatic estimates until reset.

---

### 3.5 Low-Latency Pipeline & Clock-Drift Compensation (ASRC)

To crush $L_{\text{pipe}}$ down to **~5–10 ms** (far below the ~40–45 ms ITU-R BT.1359 human lip-sync detection threshold) and prevent independent hardware clocks from drifting apart during long sessions:

- **Low-Latency Shared Mode (`IAudioClient3`)**: Requests each device's minimum hardware engine period (down to 2–5 ms on wired outputs), gracefully falling back to standard `IAudioClient` if unsupported.
- **Event-Driven WASAPI (`AUDCLNT_STREAMFLAGS_EVENTCALLBACK`)**: Native OS event wakeups instead of polling timers.
- **MMCSS `"Pro Audio"` Priority (`AvSetMmThreadCharacteristicsW`)**: Protects capture and render threads from CPU contention during video playback or heavy UI activity.
- **Silent Loopback Keep-Alive**: A lightweight `0.0f` silent render stream on Primary prevents the WASAPI Loopback clock from stalling during silence or video pauses.
- **Adaptive Sample Rate Conversion (ASRC) & PI Control Loop**:
  Each Secondary stream runs high-fidelity 32-bit float interpolation handling both nominal sample-rate mismatches (`44.1 kHz` ↔ `48 kHz`) and continuous micro-drift/latency correction:
  $$\text{ratio}(t) = \frac{f_{\text{capture}}}{f_{\text{render}}} \times \big(1 + u_{\text{PI}}(t)\big)$$
  where the PI control signal $u_{\text{PI}}(t)$ is strictly clamped to pitch-inaudible bounds ($\pm 0.05\%$–$0.1\%$) so devices smoothly glide back to 0 ms sync error with zero clicks or pops.
- **Hysteresis-Guarded Primary Re-Election**: Mid-stream Primary switching only triggers when a Secondary device's sustained latency exceeds Primary by a clear margin over a stable window, preventing rapid flapping.

---

### 3.6 Volume Control Model

- **Windows System Volume / Media Keys = Global Master Volume & Mute**: Monitored in real time via `IAudioEndpointVolumeCallback` on the Primary device (tagged with a dedicated `EventContext` GUID to prevent feedback loops).
- **In-App Per-Device Volume & Mute**: Each output device has an independent relative balance (`0–100%`) and mute toggle combined smoothly via gain ramping (preventing zipper noise):
  $$V_{\text{effective}}(D_i) = \begin{cases} 0 & \text{if } \text{masterMuted} \lor \text{deviceMuted}_i \\ V_{\text{master}} \times V_{\text{device}, i} & \text{otherwise} \end{cases}$$

---

### 3.7 Configuration, Thread-Safe Runtime DB & Async Logging

- **Static Build-Time Configuration (`src/main/resources/application.conf`)**: Single HOCON file holding all build-time / ship-time defaults (UI constants, audio/sync tuning thresholds, and a single `storage.data-dir` path—`.temp` in development, switched to the user AppData path when shipping).
- **Thread-Safe Runtime JSON DB (`<data-dir>/settings.json`)**:
  - Represented by a single immutable Scala 3 root `case class` (`RuntimeSettings`, updated purely via `.copy(...)`, encoded/decoded with **Circe**).
  - Held in memory via Cats Effect `Ref[IO, RuntimeSettings]` with a single serialized writer fiber (`Mutex`).
  - Persisted via all-or-nothing atomic commits (`<file>.tmp` → `FileChannel.force(true)` `fsync` → `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)`), ensuring any crash always falls back cleanly to the last committed snapshot; missing or deleted file cleanly initializes as a first-time start.
- **Environment-Driven Logging (Dev Console / Prod Async Rolling Files)**: Non-blocking `log4cats-slf4j` (Cats Effect `IO`) and SLF4J (JavaFX UI) backed by standalone Logback XML configs controlled via `LOG_DIR` and `LOG_LEVEL` — `logback.xml` (color-coded Console in development) and `logback-prod.xml` (`AsyncAppender` wrapping a size- and retention-capped `RollingFileAppender`, flushed cleanly on JVM exit via Logback's `DefaultShutdownHook`).
