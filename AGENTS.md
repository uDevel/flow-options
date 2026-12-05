# Changes to `main`

Make repository changes on a separate branch and use a pull request to merge them into `main`. This applies to every change, including workflow edits and urgent fixes. Direct commits, pushes, and file edits on `main` through the GitHub UI or API are prohibited.

# Pull Request Reviews

After pushing fixes that address pull request review comments, reply to each addressed review thread summarizing the fix (referencing the commit when applicable) and resolve the thread when fully addressed.

# Project Architecture & Code Quality Rules

## Core Architecture
- **UI Layer:** Use Jetpack Compose with Unidirectional Data Flow (UDF). Keep Composables stateless by hoisting state to `ViewModel` or state holders.
- **Domain Layer:** Extract complex or reusable business logic out of ViewModels into single-purpose `UseCase` classes.
- **Data Layer:** Use the Repository pattern to abstract data sources (Retrofit, Room, DataStore).

## SOLID Principles Enforcement
- **Single Responsibility (SRP):** Keep classes, functions, and Composables small and focused on one task. Never put network calls, database queries, or heavy data mapping inside a `ViewModel` or Composable.
- **Open/Closed (OCP):** Favor composition, Kotlin `sealed` interfaces/classes for UI states and events, and extension functions over modifying existing stable classes.
- **Liskov Substitution (LSP):** Ensure all implementations of an interface strictly honor its contract. Do not throw `UnsupportedOperationException` in subclass overrides.
- **Interface Segregation (ISP):** Prefer small, role-specific interfaces (e.g., separate `AuthRepository` and `ProfileRepository`) rather than monolithic "God" interfaces.
- **Dependency Inversion (DIP):** Always depend on abstractions (interfaces) rather than concrete implementations. Inject dependencies via constructor injection using Hilt/Koin; never instantiate repositories or data sources directly inside classes.

## Neatness & Kotlin Conventions
- **File Organization:** Group files by feature (`feature/login/...`) rather than by layer (`ui/`, `data/`). Keep one top-level public class or primary Composable per file.
- **Naming:** Suffix implementations clearly (e.g., `DefaultUserRepository` implementing `UserRepository`).
- **Immutability:** Default to `val`, immutable collections, and `StateFlow` for exposing UI state.
- **Comments:** Write self-documenting code. Only add KDoc or comments to explain *why* a non-obvious workaround exists, never *what* the code does.