# Audio Routing — Implementation Progress Blueprint

> **Purpose**: Single source of truth tracking every implementation ticket from setup through real-device testing and shipping.
> **Workflow Rule**: Each ticket represents **1 small, self-contained Pull Request (PR)**. Update the status tick marks in the summary table and ticket checklists as each PR is completed.
>
> **Status Legend**: `✅ Done` · `🔄 In Progress` · `⬜ Remaining`
> **Priority Legend**: `P0 - Critical` (Foundation / Blocker) · `P1 - High` (Core Feature) · `P2 - Medium` (Polish & UX)

---

## 1. Ticket Summary Table

| Done | Ticket | Title | Area | Priority | PR Scope |
| :---: | :--- | :--- | :--- | :---: | :--- |
| ✅ | [AR-001](#ar-001-base-project-scaffold) | Base Project Scaffold | Setup / JVM | `P0 - Critical` | Initial `build.sbt`, `Main`, `AppConfig`, `MainWindow` |
| ✅ | [AR-002](#ar-002-static-app-config-and-dev-temp-directory) | Static App Config & `.temp` Dev Directory | Config / Setup | `P0 - Critical` | `application.conf`, `AppConfig`, `Dimension`, `.gitignore` |
| ✅ | [AR-003](#ar-003-async-dual-logging-console-and-rolling-files) | Logging Setup (Dev Console & Prod Async Rolling Files) | Logging / JVM | `P0 - Critical` | `log4cats-slf4j`, `logback-classic`, `logback.xml`, `logback-prod.xml` |
| ⬜ | [AR-004](#ar-004-thread-safe-runtime-json-db-with-circe) | Thread-Safe Runtime JSON DB with Circe | Settings / JVM | `P0 - Critical` | Immutable `RuntimeSettings`, `Ref`, atomic commit `.tmp` → `fsync` → move |
| ⬜ | [AR-005](#ar-005-dev-environment-setup-rust-and-windows-linker) | Dev Environment Setup (Rust & Windows Linker) | Setup / Tooling | `P0 - Critical` | Install `rustup`/`cargo` & MSVC/GNU linker, verify native build |
| ⬜ | [AR-006](#ar-006-native-rust-crate-and-java-25-ffm-bridge) | Native Rust Crate & Java 25 FFM Bridge | Native / FFM | `P0 - Critical` | `native/` DLL scaffold, C-ABI hello-world, `bridge/` `Resource` |
| ⬜ | [AR-007](#ar-007-single-instance-application-guard) | Single-Instance Application Guard | Native / OS | `P1 - High` | Windows Named Mutex + bring-existing-window-to-front signal |
| ⬜ | [AR-008](#ar-008-wasapi-device-enumeration-and-transport-detection) | WASAPI Device Enumeration & Transport Detection | Native / Devices | `P0 - Critical` | `IMMDeviceEnumerator`, Bluetooth/USB/AUX/HDMI detection, latency query |
| ⬜ | [AR-009](#ar-009-windows-default-output-switch-and-crash-safe-restore) | Windows Default Output Switch & Crash-Safe Restore | Native / Routing | `P0 - Critical` | `IPolicyConfig`, persist original default, shutdown & crash restore |
| ⬜ | [AR-010](#ar-010-real-time-device-hot-plug-notifications) | Real-Time Device Hot-Plug Notifications | Native / Devices | `P1 - High` | `IMMNotificationClient` connect/disconnect callbacks into Cats Effect |
| ⬜ | [AR-011](#ar-011-pluggable-capture-source-and-wasapi-loopback) | Pluggable Capture Source & WASAPI Loopback | Native / Audio | `P0 - Critical` | `AudioCaptureSource` trait, Loopback + MMCSS + silent keep-alive |
| ⬜ | [AR-012](#ar-012-lock-free-off-heap-ring-buffer-and-delay-line) | Lock-Free Off-Heap Ring Buffer & Delay Line | Native / Audio | `P0 - Critical` | Zero-allocation SPSC float ring buffer with dynamic alignment delay $\Delta_i$ |
| ⬜ | [AR-013](#ar-013-low-latency-wasapi-multi-device-render) | Low-Latency WASAPI Multi-Device Render | Native / Audio | `P0 - Critical` | `IAudioClient3` min-period event-driven render threads + MMCSS |
| ⬜ | [AR-014](#ar-014-adaptive-sample-rate-converter-and-drift-controller) | Adaptive Sample Rate Converter & Drift Controller | Native / DSP | `P0 - Critical` | Per-device 32-bit float ASRC (`44.1↔48 kHz`) + PI clock-drift loop |
| ⬜ | [AR-015](#ar-015-live-audio-telemetry-snapshot-api) | Live Audio Telemetry Snapshot API | Native / FFM | `P1 - High` | Non-blocking `poll_telemetry()` (QPC latency, drift ppm, buffer health) |
| ⬜ | [AR-016](#ar-016-latency-estimator-and-highest-latency-primary-election) | Latency Estimator & Highest-Latency Primary Election | JVM / Routing | `P0 - Critical` | 4-layer latency estimator, $L_{\max}$ election, $\Delta_i$ math, 1-device fast path |
| ⬜ | [AR-017](#ar-017-continuous-background-live-adaptation-and-learning) | Continuous Background Live Adaptation & Learning | JVM / Routing | `P1 - High` | Telemetry fiber, smooth ASRC nudging, hysteresis re-election, EMA learning |
| ⬜ | [AR-018](#ar-018-windows-master-volume-sync-and-per-device-gain) | Windows Master Volume Sync & Per-Device Gain | Native + JVM | `P1 - High` | `IAudioEndpointVolumeCallback` master volume × smooth per-device gain/mute |
| ⬜ | [AR-019](#ar-019-hot-plug-failover-auto-reconnect-and-sleep-recovery) | Hot-Plug Failover, Auto-Reconnect & Sleep Recovery | JVM / Routing | `P1 - High` | Mid-stream disconnect failover, session auto-rejoin, Sleep/Wake recovery |
| ⬜ | [AR-020](#ar-020-modern-windows-11-main-ui-and-dwm-styling) | Modern Windows 11 Main UI & DWM Styling | UI / JavaFX | `P1 - High` | AtlantaFX card UI, Fluent UI icons, DWM dark/light titlebar, device controls |
| ⬜ | [AR-021](#ar-021-settings-overlay-general-preferences-and-themes) | Settings Overlay (General Preferences & Themes) | UI / JavaFX | `P2 - Medium` | `⚙ Settings` General view: theme, accent color, tray & startup options |
| ⬜ | [AR-022](#ar-022-windows-system-tray-and-window-close-lifecycle) | Windows System Tray & Window Close Lifecycle | UI / OS | `P1 - High` | Minimize to tray on `X` while routing, tray menu (Open/Pause/Quit), clean exit |
| ⬜ | [AR-023](#ar-023-expert-sync-panel-and-manual-device-calibration-ui) | Expert Sync Panel & Manual Device Calibration UI | UI / Calibration | `P2 - Medium` | Tucked-away Expert tab: diagnostics, live ms fine-tune, click/flash calibrator |
| ⬜ | [AR-024](#ar-024-windows-packaging-and-production-ship-config) | Windows Packaging & Production Ship Config | Release / Setup | `P2 - Medium` | `jpackage` installer bundling DLL + JVM, switch `data-dir` to ship path |
| ⬜ | [AR-025](#ar-025-test-card-same-type-multi-device-sync-and-isolation) | Test Card: Same-Type Multi-Device Sync & Isolation | Testing / QA | `P0 - Critical` | Real-device test: 2+ Bluetooth & 2+ Wired, strict isolation, zero glitches |
| ⬜ | [AR-026](#ar-026-test-card-mixed-type-sync-lip-sync-and-long-drift) | Test Card: Mixed-Type Sync, Lip-Sync & Long Drift | Testing / QA | `P0 - Critical` | Real-device test: BT + AUX + USB, YouTube/VLC lip-sync, 60+ min drift |
| ⬜ | [AR-027](#ar-027-test-card-edge-cases-recovery-and-persistence) | Test Card: Edge Cases, Recovery & Persistence | Testing / QA | `P1 - High` | Volume keys, BT reconnect, Sleep/Wake, single-instance, crash & JSON recovery |

---

## 2. Ticket Descriptions

### AR-001: Base Project Scaffold
- **Status**: `✅ Done` · **Priority**: `P0 - Critical` · **Area**: Setup / JVM · **Dependencies**: None
- **Summary**: Establish the base JDK 25 + Scala 3.10.1 + Cats Effect 3.7.1 + Direct JavaFX 25 (AtlantaFX + Ikonli Fluent UI) project structure with a clean Cats Effect `Resource` + `Dispatcher[IO]` window lifecycle.
- **PR Scope**: `build.sbt`, `src/main/scala/app/Main.scala`, `src/main/scala/app/AppConfig.scala`, `src/main/scala/app/ui/MainWindow.scala`, `src/main/resources/application.conf`.
- **Acceptance Criteria**:
  - [x] `sbt compile` succeeds on JDK 25 with Scala 3.10.1 (`-no-indent`).
  - [x] Application launches a JavaFX 25 window styled with AtlantaFX and shuts down cleanly via Cats Effect `Resource`.

---

### AR-002: Static App Config and Dev Temp Directory
- **Status**: `✅ Done` · **Priority**: `P0 - Critical` · **Area**: Config / Setup · **Dependencies**: `AR-001`
- **Summary**: Establish feature-scoped static build-time / ship-time configuration in `src/main/resources/application.conf` (UI dimensions and a single configurable `storage.data-dir` path pointing to `.temp` during development; future feature sections are added incrementally in their respective tickets).
- **PR Scope**: `src/main/resources/application.conf`, `src/main/scala/app/AppConfig.scala`, `src/main/scala/app/model/Dimension.scala`, `src/main/scala/app/Main.scala`, `src/main/scala/app/ui/MainWindow.scala`, `.gitignore`.
- **Acceptance Criteria**:
  - [x] `application.conf` defines `storage.data-dir = ".temp"` and UI stage/scene dimension defaults.
  - [x] `AppConfig.load` parses `ui` (`UIConfig`) and `storage` (`StorageConfig`) concurrently via `parMapN` and passes scoped config slices (`config.uiConfig`).
  - [x] `.temp` is added to `.gitignore` so dev runtime files never pollute git status.

---

### AR-003: Async Dual Logging Console and Rolling Files
- **Status**: `✅ Done` · **Priority**: `P0 - Critical` · **Area**: Logging / JVM · **Dependencies**: `AR-002`
- **Summary**: Set up standalone, environment-driven logging using `log4cats-slf4j` (Cats Effect `IO`) and SLF4J (JavaFX UI) backed by Logback: color-coded Console output for development (`logback.xml`) and non-blocking `AsyncAppender` size/time-capped rolling file output for production (`logback-prod.xml`).
- **PR Scope**: `build.sbt` (`log4cats-slf4j`, `logback-classic`, `run / fork := true`), `src/main/resources/logback.xml`, `src/main/resources/logback-prod.xml`, `src/main/scala/app/Main.scala`, `src/main/scala/app/ui/MainWindow.scala`.
- **Acceptance Criteria**:
  - [x] Standalone `logback.xml` (dev Console) and `logback-prod.xml` (prod `ASYNC_FILE`) are decoupled from `AppConfig` and configured via `LOG_DIR` (default `.temp/logs`) and `LOG_LEVEL` (default `INFO`).
  - [x] Production file logging uses Logback `AsyncAppender` (`neverBlock=true`, `discardingThreshold=0`) wrapping a `RollingFileAppender` (`SizeAndTimeBasedRollingPolicy`: `5MB` max file size, `7` days history, `50MB` total cap).
  - [x] Built-in `<shutdownHook class="ch.qos.logback.core.hook.DefaultShutdownHook"/>` with `run / fork := true` flushes async appenders cleanly on JVM exit; symmetric loggers wired in `Main` (`Slf4jLogger.getLogger[IO]`) and `MainWindow` (`LoggerFactory.getLogger(getClass)`).

---

### AR-004: Thread-Safe Runtime JSON DB with Circe
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Settings / JVM · **Dependencies**: `AR-002`, `AR-003`
- **Summary**: Build the lightweight runtime JSON database (`<data-dir>/settings.json`) modeled as a single immutable Scala 3 root `case class` updated strictly via `.copy(...)`, encoded/decoded with Circe, held in memory via Cats Effect `Ref`, and persisted atomically.
- **PR Scope**: `build.sbt` (`circe-core`, `circe-parser`, `circe-generic`), `src/main/scala/settings/RuntimeSettings.scala`, `src/main/scala/settings/SettingsStore.scala`.
- **Acceptance Criteria**:
  - [ ] Single immutable root `case class RuntimeSettings` with `schemaVersion` and nested immutable case classes (zero `var`s).
  - [ ] Missing or deleted `settings.json` initializes clean first-time defaults from `AppConfig` and creates the file.
  - [ ] Corrupted/invalid JSON is backed up as `.bak` and falls back cleanly to first-time defaults.
  - [ ] In-memory `Ref[IO, RuntimeSettings]` serves all reads/writes; a single serialized writer fiber (`Mutex`) commits atomically via `<file>.tmp` → `FileChannel.force(true)` (`fsync`) → `Files.move(..., ATOMIC_MOVE, REPLACE_EXISTING)`.
  - [ ] Supports coalesced background writes (slider drags) + immediate flush (critical transitions & shutdown finalizer).

---

### AR-005: Dev Environment Setup Rust and Windows Linker
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Setup / Tooling · **Dependencies**: None
- **Summary**: Install and verify the open-source Rust toolchain (`rustup`, `cargo`, `rustc`) and Windows C/C++ linker (Visual Studio C++ Build Tools MSVC or GNU/MinGW) on the development machine so `native/` compiles cleanly into a Windows x64 `.dll`.
- **PR Scope**: Machine tooling setup + brief developer setup section in `README.md` (or build docs).
- **Acceptance Criteria**:
  - [ ] `rustc --version` and `cargo --version` work from Windows PowerShell.
  - [ ] Windows linker is installed and verified by compiling a minimal `cdylib` target without linker errors.
  - [ ] Exact reproducible setup steps are documented for any contributor cloning the repo.

---

### AR-006: Native Rust Crate and Java 25 FFM Bridge
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / FFM · **Dependencies**: `AR-003`, `AR-005`
- **Summary**: Create the `native/` Rust `cdylib` crate using Microsoft's official open-source `windows` crate and wire up the Java 25 Foreign Function & Memory (`java.lang.foreign`) bridge in Scala managed safely by Cats Effect `Resource`.
- **PR Scope**: `native/Cargo.toml`, `native/src/lib.rs`, `src/main/scala/bridge/NativeEngine.scala`, `src/main/scala/bridge/FfmBindings.scala`.
- **Acceptance Criteria**:
  - [ ] `cargo build --release` inside `native/` produces `audio_engine.dll`.
  - [ ] Exposes minimal flat C-ABI functions (`engine_create`, `engine_destroy`, `engine_version`) with safe error codes.
  - [ ] Scala `bridge/` loads `audio_engine.dll` via Java 25 FFM inside a `Resource[IO, NativeEngine]` and logs native version on startup.

---

### AR-007: Single-Instance Application Guard
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: Native / OS · **Dependencies**: `AR-006`
- **Summary**: Enforce strictly one running instance of the application on Windows so two copies never fight over Windows Default Output or `settings.json`.
- **PR Scope**: `native/src/instance.rs`, FFM binding in `src/main/scala/bridge/`, startup check in `src/main/scala/app/Main.scala`.
- **Acceptance Criteria**:
  - [ ] Startup acquires a Windows Named Mutex (`Local\AudioRoutingSingleInstanceMutex`) before initializing audio or settings.
  - [ ] Launching a second instance signals the already-running instance to restore/focus its window (even if hidden in System Tray) and exits cleanly.

---

### AR-008: WASAPI Device Enumeration and Transport Detection
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / Devices · **Dependencies**: `AR-006`
- **Summary**: Enumerate all active Windows playback endpoints via WASAPI (`IMMDeviceEnumerator`, `IPropertyStore`), detect each device's transport type (`Bluetooth`, `USB`, `AUX`, `HDMI`, `Built-in`), and query hardware format & initial WASAPI latency.
- **PR Scope**: `native/src/devices.rs`, C-ABI export `list_output_devices`, `src/main/scala/devices/AudioDevice.scala`, `src/main/scala/devices/DeviceService.scala`.
- **Acceptance Criteria**:
  - [ ] Accurately returns persistent Windows Device ID, friendly name, sample rate, channel count, transport type, default status, and reported WASAPI stream latency.
  - [ ] Distinguishes Bluetooth A2DP endpoints cleanly from wired AUX/USB/HDMI/Built-in speakers.
  - [ ] Scala `DeviceService` cleanly decodes the FFM result into immutable `List[AudioDevice]`.

---

### AR-009: Windows Default Output Switch and Crash-Safe Restore
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / Routing · **Dependencies**: `AR-004`, `AR-008`
- **Summary**: Implement programmatic Windows Default Playback Device switching (`IPolicyConfig`) to guarantee strict output isolation, paired with crash-safe original default restoration.
- **PR Scope**: `native/src/devices.rs` (`get_default_device`, `set_default_device`), `src/main/scala/routing/DefaultDeviceGuard.scala`.
- **Acceptance Criteria**:
  - [ ] Switching default device works reliably on both Windows 10 and Windows 11 without admin privileges.
  - [ ] Original Windows Default Device ID is immediately flushed to `settings.json` before switching and cleared upon clean restore.
  - [ ] Original default is automatically restored on routing stop, normal app exit (`Resource` finalizer), JVM shutdown hook, and on next startup if the previous session crashed unexpectedly.

---

### AR-010: Real-Time Device Hot-Plug Notifications
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: Native / Devices · **Dependencies**: `AR-008`
- **Summary**: Register a Windows `IMMNotificationClient` COM listener in Rust to detect live device additions, removals, default changes, and state transitions (Bluetooth connect/disconnect, AUX plug/unplug) without polling.
- **PR Scope**: `native/src/hotplug.rs`, FFM event poll/callback bridge, `src/main/scala/devices/HotPlugMonitor.scala`.
- **Acceptance Criteria**:
  - [ ] Connecting or disconnecting a Bluetooth headset, USB DAC, or AUX cable emits a typed `DeviceEvent` into Cats Effect within < 200 ms.
  - [ ] COM callback lifecycle is cleanly unregistered on engine shutdown with zero memory leaks.

---

### AR-011: Pluggable Capture Source and WASAPI Loopback
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / Audio · **Dependencies**: `AR-006`, `AR-008`
- **Summary**: Define the pluggable `AudioCaptureSource` trait in Rust (preserving the Approach 3 seam for future virtual drivers) and implement the v1 Windows WASAPI Loopback capture engine on a dedicated MMCSS `"Pro Audio"` thread with a silent keep-alive render stream.
- **PR Scope**: `native/src/capture.rs`.
- **Acceptance Criteria**:
  - [ ] Clean `AudioCaptureSource` trait decouples audio capture from fan-out & rendering.
  - [ ] Captures native 32-bit IEEE Float PCM via `AUDCLNT_STREAMFLAGS_LOOPBACK` with `QueryPerformanceCounter` (QPC) microsecond timestamps per packet.
  - [ ] Runs lightweight `0.0f` silent keep-alive render stream on Primary so loopback clock never stalls during silence/video pauses.
  - [ ] Capture thread runs with Windows MMCSS `"Pro Audio"` real-time priority (`AvSetMmThreadCharacteristicsW`).

---

### AR-012: Lock-Free Off-Heap Ring Buffer and Delay Line
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / Audio · **Dependencies**: `AR-006`
- **Summary**: Build a zero-allocation, lock-free Single-Producer Single-Consumer (SPSC) ring buffer in Rust per Secondary device that doubles as a dynamic alignment delay line ($\Delta_i$).
- **PR Scope**: `native/src/sync.rs` (ring buffer & delay-line module + Rust unit tests).
- **Acceptance Criteria**:
  - [ ] Zero heap allocations or mutex locks inside read/write audio paths.
  - [ ] Supports configurable target alignment delay $\Delta_i$ (0 ms to 500+ ms) and smooth target updates without clicks.
  - [ ] Tracks buffer fill level, underruns, and overruns accurately; verified with Rust unit tests.

---

### AR-013: Low-Latency WASAPI Multi-Device Render
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / Audio · **Dependencies**: `AR-011`, `AR-012`
- **Summary**: Implement per-Secondary-device event-driven WASAPI render streams in Rust using `IAudioClient3::InitializeSharedAudioStream` (requesting minimum hardware period, falling back cleanly to `IAudioClient`) on dedicated MMCSS `"Pro Audio"` threads.
- **PR Scope**: `native/src/render.rs`, C-ABI `start_routing` / `stop_routing` / `add_secondary` / `remove_secondary` in `native/src/lib.rs`, FFM bindings in `bridge/`.
- **Acceptance Criteria**:
  - [ ] Simultaneously streams captured audio to any number ($N \ge 1$) of Secondary output devices (Bluetooth, AUX, USB, HDMI).
  - [ ] Uses `IAudioClient3` low-latency shared mode where supported + `AUDCLNT_STREAMFLAGS_EVENTCALLBACK` + MMCSS `"Pro Audio"`.
  - [ ] Adding or removing a Secondary device does not interrupt capture or other active Secondary streams.

---

### AR-014: Adaptive Sample Rate Converter and Drift Controller
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Native / DSP · **Dependencies**: `AR-012`, `AR-013`
- **Summary**: Implement high-fidelity 32-bit float Adaptive Sample Rate Conversion (ASRC) and a smooth PI drift feedback loop per Secondary stream to seamlessly handle mismatched sample rates (`44.1 kHz` ↔ `48 kHz`) and continuous hardware quartz clock drift.
- **PR Scope**: `native/src/sync.rs` (ASRC resampler + PI controller + Rust DSP unit tests).
- **Acceptance Criteria**:
  - [ ] Cleanly converts between mismatched capture/render sample rates (e.g., `48 kHz` → `44.1 kHz`) and channel counts (stereo/mono) with zero audible artifacts.
  - [ ] PI control loop smoothly clamps rate adjustment within pitch-inaudible bounds ($\pm 0.05\%$–$0.1\%$) so devices glide back to 0 ms sync error without clicks or pops.
  - [ ] Rust unit tests verify sine-wave fidelity and drift convergence.

---

### AR-015: Live Audio Telemetry Snapshot API
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: Native / FFM · **Dependencies**: `AR-013`, `AR-014`
- **Summary**: Expose a non-blocking C-ABI telemetry snapshot from the Rust engine so Scala/Cats Effect can monitor real-time sync accuracy, pipeline latency $L_{\text{pipe}}$, clock drift, and buffer health without locking audio threads.
- **PR Scope**: `native/src/lib.rs` (`poll_telemetry`), FFM bindings in `src/main/scala/bridge/`, immutable Scala telemetry model.
- **Acceptance Criteria**:
  - [ ] Reports per-device `IAudioClock::GetPosition` QPC delta, measured $L_{\text{pipe}}$, current buffer fill (ms), active ASRC ratio/drift (ppm), and underrun/overrun counts.
  - [ ] Lock-free atomic snapshot read adds zero latency to real-time audio threads.

---

### AR-016: Latency Estimator and Highest-Latency Primary Election
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: JVM / Routing · **Dependencies**: `AR-004`, `AR-009`, `AR-013`
- **Summary**: Implement the core routing brain in Scala: 4-layer latency estimator (WASAPI live measurement + transport guardrail + saved learned/manual profiles), Highest-Latency Primary election ($D_{\text{primary}} = \arg\max L(D_i)$), exact Secondary alignment delay $\Delta_i$, and 1-device zero-overhead fast path.
- **PR Scope**: `src/main/scala/routing/LatencyEstimator.scala`, `src/main/scala/routing/PrimaryElection.scala`, `src/main/scala/routing/RoutingController.scala` + unit tests.
- **Acceptance Criteria**:
  - [ ] Always ranks Bluetooth devices above wired AUX/USB even when a Bluetooth driver reports a stub/low AVDTP delay.
  - [ ] Computes $\Delta_i = \max(0, L_{\max} - (L(D_i) + L_{\text{pipe}}))$ for all Secondaries and sets Primary as Windows Default Output.
  - [ ] Selecting only 1 device runs in zero-overhead fast path (sets Windows Default with no loopback engine running).
  - [ ] Adding a faster device starts its Secondary stream with zero Primary switch; adding a slower device automatically re-elects Primary.

---

### AR-017: Continuous Background Live Adaptation and Learning
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: JVM / Routing · **Dependencies**: `AR-015`, `AR-016`
- **Summary**: Run a lightweight Cats Effect background fiber during active playback that consumes live telemetry, smoothly updates Secondary target delays, persists learned EMA device latency profiles to `RuntimeSettings`, and performs hysteresis-guarded Primary re-election if a Secondary device's latency sustainably surpasses Primary.
- **PR Scope**: `src/main/scala/routing/AdaptiveSyncFiber.scala`, `src/main/scala/calibration/DeviceProfileStore.scala`.
- **Acceptance Criteria**:
  - [ ] Live telemetry fiber starts/stops cleanly with routing lifecycle (`Resource`).
  - [ ] Hysteresis + stability window prevents rapid Primary flapping on minor jitter.
  - [ ] Learned steady-state latency updates device profiles in `RuntimeSettings` (never overwriting an explicit manual calibration offset).

---

### AR-018: Windows Master Volume Sync and Per-Device Gain
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: Native + JVM · **Dependencies**: `AR-013`, `AR-016`
- **Summary**: Synchronize Windows system volume / laptop media keys (`IAudioEndpointVolumeCallback`) as the global master volume & mute across all selected devices, combined with independent per-device manual volume sliders (`0–100%`) and mute controls.
- **PR Scope**: `native/src/volume.rs`, smooth gain ramping in `native/src/render.rs`, FFM volume controls, persistence in `RuntimeSettings`.
- **Acceptance Criteria**:
  - [ ] Pressing laptop Volume Up / Down / Mute immediately scales/mutes all active output devices together.
  - [ ] Uses a dedicated Windows `EventContext` GUID so app-initiated updates never cause volume feedback loops.
  - [ ] Per-device volume (`effective = master × deviceBalance`) and mute apply with smooth gain ramping (no zipper noise) and persist per Device ID in `settings.json`.

---

### AR-019: Hot-Plug Failover Auto-Reconnect and Sleep Recovery
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: JVM / Routing · **Dependencies**: `AR-010`, `AR-016`
- **Summary**: Make active audio routing resilient to real-world interruptions: mid-movie Bluetooth disconnects, device reconnections during the same session, and Windows Sleep/Wake cycles.
- **PR Scope**: `src/main/scala/routing/SessionResilience.scala`, Windows `WM_POWERBROADCAST` / device-invalidation handling in `native/`.
- **Acceptance Criteria**:
  - [ ] If a Secondary device disconnects, remaining devices continue uninterrupted.
  - [ ] If the Primary device disconnects, the next highest-latency selected device is automatically promoted to Primary cleanly.
  - [ ] If a previously selected device reconnects during the same session, it automatically rejoins and resumes playback in sync.
  - [ ] Waking the laptop from Sleep cleanly re-initializes invalidated WASAPI handles without crashing.

---

### AR-020: Modern Windows 11 Main UI and DWM Styling
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: UI / JavaFX · **Dependencies**: `AR-004`, `AR-016`, `AR-018`
- **Summary**: Build the clean, modern, uncluttered Windows 11 card-based main view using AtlantaFX, Ikonli Fluent UI icons, and native Windows 11 DWM dark/light titlebar styling via FFM.
- **PR Scope**: `src/main/scala/ui/MainWindow.scala`, `src/main/scala/ui/DeviceCard.scala`, `src/main/scala/ui/DwmStyling.scala`, custom CSS polish.
- **Acceptance Criteria**:
  - [ ] Clean header with live status pill (`Active · N Devices` / `Ready`) and `⚙ Settings` button.
  - [ ] Master routing toggle + clean per-device cards showing Fluent UI transport icon (`Bluetooth`/`USB`/`AUX`/`Built-in`), ON/OFF switch, per-device volume slider, and mute icon (zero audio-engineer jargon on main screen).
  - [ ] Calm footer with quick Dark/Light theme toggle; native Windows 11 titlebar matches theme.
  - [ ] Window dynamically updates on hot-plug events via `Dispatcher[IO]` + `Platform.runLater`.

---

### AR-021: Settings Overlay General Preferences and Themes
- **Status**: `⬜ Remaining` · **Priority**: `P2 - Medium` · **Area**: UI / JavaFX · **Dependencies**: `AR-020`
- **Summary**: Implement the clean `⚙ Settings` overlay (`General` tab) for everyday user preferences backed directly by `RuntimeSettings`.
- **PR Scope**: `src/main/scala/ui/SettingsView.scala`.
- **Acceptance Criteria**:
  - [ ] Allows selecting Theme (`System` / `Dark` / `Light`) and Accent Color with instant live preview.
  - [ ] Provides toggles for *Minimize to System Tray on close*, *Auto-resume last selected devices*, and *Start with Windows*.
  - [ ] All changes update in-memory `RuntimeSettings` via `.copy(...)` and commit atomically to `settings.json`.

---

### AR-022: Windows System Tray and Window Close Lifecycle
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: UI / OS · **Dependencies**: `AR-020`, `AR-021`
- **Summary**: Add Windows System Tray integration so clicking `X` while routing keeps audio playing cleanly in the background, with a full tray menu for quick control and graceful shutdown.
- **PR Scope**: `src/main/scala/ui/SystemTrayManager.scala`, window close handler updates in `MainWindow.scala`.
- **Acceptance Criteria**:
  - [ ] Clicking `X` while routing is active minimizes cleanly to the Windows System Tray (respecting user preference in Settings).
  - [ ] Tray menu offers *Open*, *Pause / Resume Routing*, and *Quit*.
  - [ ] *Quit* cleanly stops routing, restores original Windows Default Output, commits `settings.json`, flushes async logs, and exits.

---

### AR-023: Expert Sync Panel and Manual Device Calibration UI
- **Status**: `⬜ Remaining` · **Priority**: `P2 - Medium` · **Area**: UI / Calibration · **Dependencies**: `AR-017`, `AR-021`
- **Summary**: Build the tucked-away `Advanced / Expert Sync` tab inside Settings for power users and edge-case headsets: live sync telemetry view, per-device manual ms fine-tuning, and interactive guided calibration (click-sync & visual-flash sync).
- **PR Scope**: `native/src/calibration.rs` (`play_calibration_pulse`), `src/main/scala/calibration/CalibrationService.scala`, `src/main/scala/ui/ExpertSyncView.scala`.
- **Acceptance Criteria**:
  - [ ] Neatly separated under `Settings → Advanced / Expert` (never clutters main view).
  - [ ] Shows live elected Primary device, per-device measured latency, clock drift (ppm), and buffer health.
  - [ ] Provides live `-10ms / -1ms / +1ms / +10ms` adjustment + *"Reset to Auto"* saved per Device ID.
  - [ ] Includes guided pair click-sync and single-device visual-flash sync modes.

---

### AR-024: Windows Packaging and Production Ship Config
- **Status**: `⬜ Remaining` · **Priority**: `P2 - Medium` · **Area**: Release / Setup · **Dependencies**: `AR-022`, `AR-023`
- **Summary**: Create a self-contained Windows 10/11 installer (`jpackage`) bundling the slimmed JDK 25 runtime, Scala app, and `audio_engine.dll`, and finalize the production `storage.data-dir` path (e.g., `%LOCALAPPDATA%\AudioRouting`).
- **PR Scope**: Packaging build script/config (`jpackage`), ship-time `application.conf` override/profile, release documentation.
- **Acceptance Criteria**:
  - [ ] Produces a runnable Windows installer / portable bundle that runs on a clean Windows 10/11 PC with zero pre-installed JDK or Rust required.
  - [ ] Ship build uses the finalized Windows user data directory instead of `.temp`.

---

### AR-025: Test Card Same-Type Multi-Device Sync and Isolation
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Testing / QA · **Dependencies**: `AR-020`
- **Summary**: Real-hardware end-to-end verification on Windows 10 & Windows 11 testing multiple devices of the **same type** (2+ Bluetooth headsets simultaneously, and 2+ wired outputs like AUX + USB).
- **Test Checklist**:
  - [ ] 2 Bluetooth headsets play YouTube/movie audio simultaneously with no hearable echo or desync.
  - [ ] 2 Wired outputs (AUX + USB) play simultaneously with minimal software latency ($L_{\text{pipe}} \approx 5\text{–}10\text{ ms}$) and zero clicks/pops.
  - [ ] Unselected devices (Laptop Speakers) remain **100% silent** throughout without changing Windows settings manually.
  - [ ] Selecting only 1 device uses zero-overhead fast path (0% CPU, 0 ms added lag).

---

### AR-026: Test Card Mixed-Type Sync Lip-Sync and Long Drift
- **Status**: `⬜ Remaining` · **Priority**: `P0 - Critical` · **Area**: Testing / QA · **Dependencies**: `AR-017`, `AR-025`
- **Summary**: Real-hardware validation of **mixed-type** combinations (Bluetooth + Wired AUX + USB) focusing on everyday user perception: **actor lip-sync** and long-duration clock-drift stability.
- **Test Checklist**:
  - [ ] Bluetooth + Wired AUX elects Bluetooth as Primary automatically and delays AUX so both hit ears in tight sync with zero echo.
  - [ ] Actor lip-sync on YouTube, Netflix, and VLC looks natural and accurate across both Primary and Secondary devices out of the box (no manual tweaking).
  - [ ] 60+ minute continuous playback stays locked in sync with zero progressive drift, crackling, or underruns (verify live ASRC & learned EMA profile saved in `settings.json`).
  - [ ] Adding a slower device mid-stream smoothly re-elects Primary; adding a faster device causes zero interruption.

---

### AR-027: Test Card Edge Cases Recovery and Persistence
- **Status**: `⬜ Remaining` · **Priority**: `P1 - High` · **Area**: Testing / QA · **Dependencies**: `AR-022`, `AR-023`, `AR-026`
- **Summary**: Comprehensive QA verification of all Windows OS edge cases, volume controls, crash safety, persistence, and logging guarantees.
- **Test Checklist**:
  - [ ] Laptop Volume Up / Down / Mute keys scale and mute all selected devices together; per-device sliders & mute work smoothly with zero zipper noise.
  - [ ] Turning off a Bluetooth headset mid-movie keeps remaining devices playing; turning it back on automatically rejoins & resumes playback.
  - [ ] Laptop Sleep → Wake recovers audio routing cleanly without crashing.
  - [ ] Launching a second instance brings the existing window (even from System Tray) to the front without starting a duplicate process.
  - [ ] Closing `X` minimizes to tray while routing; Tray → *Quit* restores original Windows Default Output cleanly.
  - [ ] Force-killing the process (`taskkill /F`) while routing leaves `settings.json` uncorrupted (last committed state) and restores original Windows Default Output on next launch.
  - [ ] Deleting `settings.json` boots cleanly as first-time start; corrupting `settings.json` backs up `.bak` and boots cleanly.
  - [ ] Logs appear cleanly in both Console and rolling files under `.temp/logs/` with zero UI or audio stutter.
