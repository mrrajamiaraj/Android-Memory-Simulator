# PageFlow — Android Memory Simulator
### Project Plan (CSE323 OS Project — Project 2)

---

## 1. Tech Stack

| Layer | Choice | Why |
|---|---|---|
| Language | Kotlin | Standard for modern Android, concise, null-safe |
| UI | Jetpack Compose | Declarative — makes animating frame/page-fault state changes far easier than XML+View system |
| Architecture | MVVM | `ViewModel` holds simulation state; UI just observes `StateFlow` |
| Simulation core | Plain Kotlin module (no Android deps) | Lets you unit-test algorithms without an emulator, and reuse the logic if you ever want a CLI/desktop version |
| Charts | Compose Canvas (custom-drawn) or `Vico`/`MPAndroidChart` wrapper | Custom Canvas gives you full control for the frame-timeline animation; a chart lib is faster for the summary bar chart |
| Persistence (optional) | Room or just in-memory | Only needed if you want to save past simulation runs |

Minimum viable: single-module app, `app/src/main/java/.../core` for simulation logic, `.../ui` for Compose screens.

---

## 2. Core Simulation Engine

Keep this 100% Android-independent — pure Kotlin, unit-testable.

```kotlin
data class PageRequest(val pageId: Int)

data class FrameState(
    val frameIndex: Int,
    val pageId: Int?,      // null = empty frame
    val loadedAtStep: Int,
    val lastUsedStep: Int
)

data class SimulationStep(
    val stepIndex: Int,
    val requestedPage: Int,
    val isFault: Boolean,
    val evictedPage: Int?,
    val framesAfter: List<FrameState>
)

data class SimulationResult(
    val algorithm: String,
    val steps: List<SimulationStep>,
    val totalFaults: Int,
    val totalRequests: Int,
    val faultRatio: Double
)

interface PageReplacementAlgorithm {
    val name: String
    fun run(referenceString: List<Int>, frameCount: Int): SimulationResult
}
```

Each algorithm (FIFO, LRU, etc.) implements `PageReplacementAlgorithm` and produces a **full step-by-step trace**, not just a final fault count — that trace is what drives the animation later, so build this first and get it right.

### Algorithms to implement
Since you said "need all," here's a sensible build order — first three are the classic/expected set for a course project, last two are stretch goals that make the app stand out:

1. **FIFO** — evict the page that's been in memory longest. Easiest to implement (just a queue), good first target to validate your engine end-to-end.
2. **LRU** — evict the least recently used page. Track `lastUsedStep` per frame.
3. **Optimal (Belady's)** — evict the page whose next use is furthest in the future (needs lookahead into the reference string). Great for showing "theoretical best" vs the practical algorithms.
4. **Clock / Second-Chance** — approximates LRU cheaply with a reference bit + circular pointer. Good talking point in your report (real OSes use this, not LRU).
5. **LFU** — evict least frequently used. Easy add once you have the frame-state structure, and it's a nice 5th data point for comparison charts.

Build and unit-test each in isolation with a known reference string (e.g. the classic `7,0,1,2,0,3,0,4,2,3,0,3,2,3` example) before touching any UI.

---

## 3. App Structure & Screens

```
com.yourteam.pageflow/
├── core/
│   ├── model/            (PageRequest, FrameState, SimulationStep, SimulationResult)
│   └── algorithms/       (FifoAlgorithm, LruAlgorithm, OptimalAlgorithm, ClockAlgorithm, LfuAlgorithm)
├── ui/
│   ├── input/            (InputScreen: reference string + frame count entry)
│   ├── simulation/        (SimulationScreen: step-by-step animated playback)
│   ├── compare/           (CompareScreen: run all algorithms, show fault-count bar chart)
│   └── theme/
└── viewmodel/
    ├── SimulationViewModel.kt
    └── CompareViewModel.kt
```

### Screen 1 — Input
- Text field for a custom reference string (comma-separated page numbers) **or** a "generate random" button with a length slider.
- Slider/stepper for number of frames (typically 3–5).
- Algorithm picker (single-select for detailed view, multi-select checkboxes for compare mode).

### Screen 2 — Simulation (the centerpiece)
- Horizontal timeline of requested pages at the top; highlight the current step.
- Frame boxes below, updating live as you step forward — color-code: green = hit, red = fault, with the evicted page briefly flashing out.
- Play / pause / step-forward / step-back / speed slider controls, so it behaves like a debugger, not just an animation you watch passively.
- Running counters: faults so far, hit ratio.

### Screen 3 — Compare
- Run the same reference string through 2+ algorithms at once.
- Bar chart: total faults per algorithm.
- Optional: overlay fault-ratio-vs-frame-count line chart (run each algorithm across frame counts 1–7) — this is the kind of graph that makes a report/demo look great, since it visually shows Belady's Anomaly for FIFO.

---

## 4. Suggested Milestones

1. **Week 1** — Core engine: data classes + FIFO + LRU + Optimal, with unit tests against a known reference string.
2. **Week 2** — Input screen + Simulation screen wired to ViewModel, no animation yet (just show final state).
3. **Week 3** — Add step-by-step animation/playback controls; add Clock and LFU.
4. **Week 4** — Compare screen + charts; polish UI; write report/demo script.

---

## 5. Nice Talking Points for Your Report/Demo
- **Belady's Anomaly**: show FIFO where increasing frame count *increases* faults on a specific reference string — a strong, concrete OS concept to demonstrate live.
- **Clock vs LRU**: same result quality, far cheaper to implement in real hardware — good "theory vs practice" discussion point.
- Compare screen doubles as your "results" section for the project report — just take screenshots.

---

Want me to start scaffolding the actual Kotlin code (data classes + FIFO/LRU/Optimal algorithms with unit tests) next?
