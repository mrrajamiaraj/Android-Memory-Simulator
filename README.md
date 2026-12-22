# PageFlow: page replacement simulator for Android

[![CI](https://github.com/mrrajamiaraj/Android-Memory-Simulator/actions/workflows/ci.yml/badge.svg)](https://github.com/mrrajamiaraj/Android-Memory-Simulator/actions/workflows/ci.yml)

An interactive Android application that simulates virtual memory paging and page replacement algorithms. Built as a project for **CSE323 Operating Systems**.

PageFlow lets you enter a page-reference string, choose a frame count, and watch — step by step — how different page replacement algorithms decide which page to evict on a page fault. It also lets you compare multiple algorithms side by side and visualize Belady's Anomaly.

---

## Features

- **4 page replacement algorithms**: FIFO, LRU, Optimal (Belady's), and LFU
- **Step-by-step simulation**: animated frame occupancy, page fault/hit tracking, and eviction visualization
- **Compare mode**: run multiple algorithms on the same reference string and compare total faults, hits, and fault ratio
- **Belady's Anomaly demo**: visualizes how FIFO's fault count can *increase* with more frames, contrary to intuition
- **Preset reference strings**: quick-load common textbook examples for demos
- **Random reference string generator**: configurable length
- **Export results**: copy simulation/comparison results for use in reports

---

## Algorithms Implemented

| Algorithm | Strategy |
|---|---|
| **FIFO** | Evicts the page that has been in memory the longest |
| **LRU** (Least Recently Used) | Evicts the page that hasn't been used for the longest time |
| **Optimal** (Belady's) | Evicts the page whose next use is furthest in the future (theoretical best case, not implementable in a real OS since it requires future knowledge) |
| **LFU** (Least Frequently Used) | Evicts the page used least often |

---

## Tech Stack

- **Language**: Kotlin
- **UI**: Jetpack Compose (Material 3)
- **Architecture**: the simulation core (`core/`) is plain Kotlin with no Android imports, so it runs in ordinary unit tests; the Compose screens only display its results
- **Build system**: Gradle (Kotlin DSL)

### Project Structure
```
app/src/main/java/com/example/pageflow/
├── core/
│   ├── model/          # PageRequest, FrameState, SimulationStep, SimulationResult
│   └── algorithms/     # FifoAlgorithm, LruAlgorithm, OptimalAlgorithm, LfuAlgorithm
├── ui/
│   ├── input/           # Input screen (reference string, frame count, algorithm picker)
│   ├── simulation/       # Step-by-step simulation screen
│   ├── compare/          # Comparison table and Belady's Anomaly chart
│   └── theme/            # Colours and type
└── MainActivity.kt
```

---

## Setup — Getting the Project Running from GitHub

### Prerequisites
- **Android Studio** (latest stable version) — [download here](https://developer.android.com/studio)
- Android Studio's Standard install includes the JDK, Android SDK, and an emulator manager, so no separate installs are needed.

### Steps

1. **Clone the repository**
   ```
   git clone https://github.com/mrrajamiaraj/Android-Memory-Simulator.git
   ```
   Or in Android Studio: `File → New → Project from Version Control` → paste the repo URL.

2. **Open the project**
   - Launch Android Studio
   - `File → Open` → select the cloned `Android-Memory-Simulator` folder
   - Wait for Gradle to sync (bottom status bar) — this may take a few minutes the first time as it downloads dependencies

3. **Set up an emulator (if you don't have one)**
   - `Tools → Device Manager → Create Device`
   - Pick any modern phone profile (e.g. Pixel 7)
   - Download a system image if prompted (API 33+ recommended)
   - Finish

4. **Run the app**
   - Select your emulator (or a connected physical device) from the device dropdown in the toolbar
   - Click the green **▶ Run** button (or `Shift+F10`)
   - First launch may take 30–60 seconds to build and install

---

## How to Test

### Automated tests
Run the full unit test suite from Android Studio's terminal:
```
./gradlew testDebugUnitTest
```
This runs all algorithm unit tests (FIFO, LRU, Optimal, LFU), each validated against known reference strings with hand-traced expected results, plus rules checked on 200 random reference strings: Optimal never has more faults than any other algorithm, extra frames never hurt LRU or Optimal, and each step loads, keeps and evicts pages correctly.

CI runs the tests and builds the app on every pull request. Each run keeps a debug APK under **Artifacts** that you can install without Android Studio.

### Manual testing checklist

**1. Single algorithm simulation**
- Select "Single" mode, choose an algorithm (e.g. FIFO), tap **Run Simulation**
- Step through with Next/Back — confirm frame boxes, hit/fault badges, and running counters update correctly
- Confirm Next/Back disable correctly at the first and last step

**2. Repeat for each algorithm**
- Run FIFO, LRU, Optimal, and LFU on the same reference string and frame count
- Confirm fault counts differ sensibly (Optimal should always have the fewest or equal faults)

**3. Compare mode**
- Select "Compare" mode, choose multiple algorithms, run the comparison
- Confirm the fault/hit/ratio table matches the individually-run results from step 1–2

**4. Presets**
- Try each preset reference string from the dropdown — confirm it loads correctly and simulates without errors

**5. Random generator**
- Adjust the length slider and tap Generate — confirm a valid random reference string is produced

**6. Frame count variation**
- Change the frame count slider and rerun — confirm results update (generally, more frames → fewer faults)

**7. Edge cases**
- 1 frame
- Very short reference string (e.g. `1,2`)
- Repeated single page (e.g. `5,5,5,5`)
- Empty input — should not crash

**8. Belady's Anomaly**
- Open the Anomaly chart screen and confirm FIFO's fault count can increase as frame count increases on the demonstrating reference string, while LRU/Optimal do not exhibit this behavior

---

## Example Reference String

The classic example used throughout testing and demos:
```
7, 0, 1, 2, 0, 3, 0, 4, 2, 3, 0, 3, 2, 3
```
With 3 frames:
- FIFO: 10 faults
- LRU: 9 faults
- Optimal: 7 faults (theoretical minimum)

---

## Course Context

Built for **CSE323.9 Operating Systems** as a project demonstrating virtual memory management concepts, specifically page replacement algorithms and their real-world tradeoffs (Optimal is provably best but unrealizable; Clock/LRU approximations are what real operating systems actually use).

## Author

Maintained by [Md. Raja Mia Raj](https://github.com/mrrajamiaraj).
