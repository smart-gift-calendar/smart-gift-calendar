# AGENTS.md

## Project
Smart Gift Calendar: Android app (Kotlin, Jetpack Compose, MVVM, Room, DataStore), Persian RTL UI, Jalali dates.

## Structure
- app/src/main/java/com/smartgiftcalendar/app/data: repositories, Room entities, DAOs, migrations
- app/src/main/java/com/smartgiftcalendar/app/ui: screens and ViewModels
- app/src/test: unit, migration, flow and screenshot (Paparazzi) tests
- docs/ and DATABASE-DESIGN.md: design documents

## Rules for AI agents
- Read the docs and existing code first. Reuse existing code; do not duplicate features.
- Every schema change needs a new Room migration and a migration test. Never drop user data.
- Check permissions in the repository layer, not only in the UI. Default deny.
- UI strings go in res/values/strings.xml (Persian).
- Never delete or disable tests to make a build pass.
- Document only what is implemented. Update docs with every change.
- Never commit secrets.

## Build and test (GitHub Actions, workflow "Build APK")
- gradle assembleDebug
- gradle testDebugUnitTest verifyPaparazziDebug
