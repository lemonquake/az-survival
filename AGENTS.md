# Coding Guidelines & Best Practices for AZ Survivor

Welcome! This document outlines critical rules, design decisions, and common pitfalls for this codebase. Any AI agent or developer working on this project must read and follow these guidelines.

---

## 🛠 Compilation & Environments

1. **Gradle Wrapper**: Always use the gradle wrapper (`gradlew.bat` on Windows or `./gradlew` on Unix).
2. **Verify Compilation**: Always run a test compile with `./gradlew assembleDebug` or `./gradlew compileDebugKotlin` before submitting.
3. **signingConfig**: When debugging locally, ensure the debug signing config matches the one defined in `app/build.gradle.kts` (`signingConfigs.getByName("debugConfig")`). Do not accidentally check in changes that break local signing.

---

## ⚡ High-Frequency Game Loop & Physics Optimization

The physics engine (`GamePhysicsEngine.kt`) runs at 60 FPS (approx. every 16ms). Minimizing object allocations and thread synchronization overhead here is critical to avoid GC stuttering (jank) and lag.

### 1. Avoid Allocations in the Physics Loop
* **No `filter`, `map`, or `lambda` captures**: Do not use Kotlin collection operators like `filter` or `map` inside loops that run on every tick. These operators allocate new collections and iterators.
* **Use Indexed Loops**: Instead of `list.forEach`, use index-based loops to avoid iterator allocations:
  ```kotlin
  for (i in 0 until list.size) {
      val item = list.getOrNull(i) ?: continue
      // ... logic
  }
  ```

### 2. Cache List Reads & Synchronizations
* **No nested lock operations**: Avoid synchronizing on shared collections (like `synchronized(vm.groundSpellPools)`) inside entity iteration loops (like looping over all monsters). This creates severe lock contention.
* **Retrieve Once**: Fetch or filter the required entities (e.g., active `"void_rift"` spell pools or live players) *once* before the entity loop, save them to a local list or array, and then loop over that local reference.

### 3. Early Break on Collisions
* For non-penetrating projectiles or single-hit objects, break out of the collision detection loops immediately after a hit is registered. Do not continue testing collisions for that projectile against other entities.

---

## 🎨 Compose & UI Best Practices

1. **Minimizing Recompositions**:
   - Do not pass unstable parameters directly into Composables.
   - Use `remember` with appropriate keys to cache expensive UI values.
   - Wrap long-running or animation-based triggers in `LaunchedEffect`.
2. **State Reads**: Collect StateFlow using `.collectAsStateWithLifecycle()` to respect lifecycle transitions and prevent background resources from leaking.

---

## 💾 State Persistence & Room Database

1. **Mutex Protection**: Always synchronize modifications to the slot database state using `saveStateMutex` to prevent concurrent write race conditions.
2. **Coroutines Dispatcher**: Perform all database operations on `Dispatchers.IO` or within the database scope. Do not block the Main thread.
