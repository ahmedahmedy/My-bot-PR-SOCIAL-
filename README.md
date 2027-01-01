# PR Social

A native Android (Kotlin + Jetpack Compose + Material 3) workspace rewritten from the imported `ahmedahmedy/My-bot-PR-SOCIAL-` repository, including the new **Surfing** page.

## Screens & Features

- **Home**: PR Social command desk with bot engine status toggle, local workspace stats (Queued, Published, Active Rules, Saved Waves), quick actions, Surfing spotlight card, and filterable automation activity feed.
- **Surfing**: Dedicated browsing and trend discovery hub featuring a custom wave hero banner, live `https://` URL surf bar, category filters, saved bookmarks, custom surf spots, one-tap **Draft Post** handoff to the Posts queue, and a safe in-app `WebView` browser with back, reload, and external browser controls.
- **Posts**: Full local CRUD post queue with status filters (`Draft`, `Scheduled`, `Published`), modal composer bottom sheet, duplicate, edit, delete, and local publish actions.
- **Bots**: Automation rules manager with ON/OFF toggles, add/delete rules, master bot engine switch, Light/Dark/System theme selector, and workspace reset.

## Architecture & Persistence

- **UI**: Jetpack Compose, Material 3, adaptive `NavigationBar` / `NavigationRail`, bundled `Space Grotesk` and `Plus Jakarta Sans` fonts, Coil 3 `AsyncImage`.
- **State**: MVVM (`MainViewModel` + `StateFlow`) with **Preferences DataStore** (`kotlinx.serialization` JSON persistence).
- **Navigation**: Type-safe Navigation Compose routes (`HomeRoute`, `SurfingRoute`, `PostsRoute`, `BotsRoute`).

## Notes & Scope

- The imported repository contained only `README.md` (`# My-bot-PR-SOCIAL-`), so this project provides a complete runnable local-first PR Social workspace ready for expansion with live social network APIs.
- External social platform API integrations (X, LinkedIn, Instagram publishing) are operated in local workspace mode without requiring external OAuth keys.