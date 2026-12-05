# QuoteUnquote Agent Guide

## Project

QuoteUnquote is an Android quotation app and configurable home-screen widget. The app is undergoing a Java-to-Kotlin migration, so preserve existing language/interoperation patterns rather than rewriting whole areas.

- Root modules: `:app`, `:cloudLib`, `:utilsLib`.
- `settings.gradle.kts` maps `:cloudLib` and `:utilsLib` to `QuoteUnquote.cloudLib/cloudLib/` and `QuoteUnquote.utilsLib/utilsLib/`.
- `QuoteUnquote.cloudLib.functions/` is a separate Python cloud backend; it is not an Android Gradle module.
- Java 17, Kotlin 2.5, Gradle 9.6, AGP 9.2.1, compile/target SDK 37, and min SDK 31.
- Dependencies and versions are centralized in `gradle/libs.versions.toml`. Update it and the relevant module build file instead of adding ad hoc versions.

## Architecture

The main app follows a Model-Repository-DAO split:

- `QuoteUnquoteWidget` owns the `AppWidgetProvider` lifecycle and builds `RemoteViews`.
- `QuoteUnquoteModel` coordinates quotation, history, cloud, and widget behavior.
- `DatabaseRepository` selects and accesses quotation and history data.
- Room DAOs/entities live in `app/src/main/java/com/.../db/{q,h}/`.
- Configuration Activities and Fragments under `configure/` own preferences and UI.
- `ListViewProvider`/`ListViewService` support widget collection views.
- Alarm, notification, scraper, import, intent, and cloud helpers live under `utils/`, `cloud/`, or `sync/`.

Do not bypass this flow with UI-to-database access or add a parallel dependency-injection system. Keep manual singletons and facades consistent with nearby code. Prefer Kotlin for new standalone classes, but maintain Java source layout and public APIs when touching legacy classes used from both languages.

### Data and state

- `QuotationDatabase` is the internal quotation database; it is loaded from `app/src/main/assets/quotations.db.prod`.
- `ExternalDatabase` contains user-imported quotations; its asset is `quotations.external.db`.
- `HistoryDatabase`/`HistoryExternalDatabase` contain per-widget current, previous, favourite, and reported state.
- Room databases use a mix of WAL mode, migrations, asset seeds, and destructive migration. Read the database declaration before changing schema or entity fields.
- Existing history migrations must be preserved. Do not enable destructive migration for `HistoryDatabase` without an explicit requirement.
- Quotation selections include internal, external, favourites, browse/search, and web sources. Changes should be propagated through `ContentSelection`, `DatabaseRepository`, `QuoteUnquoteModel`, and widget/list rendering as applicable.
- Shared preferences are coordinated through `PreferencesFacade` and widget-keyed preference classes such as `AppearancePreferences`, `QuotationsPreferences`, `NotificationsPreferences`, and `SyncPreferences`.
- The digest identifies a quotation; preserve digest/history behavior when changing quotation entities or selection logic.

### Android UI and background work

- Widget layouts and updates use `RemoteViews`; use explicit `PendingIntent`s for widget actions.
- Use `ViewBinding` for XML configuration UI. Some newer file-editing UI uses Jetpack Compose with `composeView.setContent`; use state hoisting and existing composable patterns.
- Preserve widget IDs, per-widget preference keys, configuration result behavior, boot/package-replaced handling, exact alarms, notifications, TTS, and backup/restore flows.
- Use `Timber` for logging. Do not introduce `android.util.Log` for application logging.
- RxJava 2, RxAndroid, RxBinding, Room RxJava, and `ExecutorService` are used in legacy code. Follow the surrounding implementation; do not convert a complete subsystem opportunistically.
- Use coroutines for focused new async logic where Kotlin is used, and keep Android main-thread/worker-thread boundaries explicit.
- Maintain `POST_NOTIFICATIONS`, exact alarm, boot, RemoteViews, and exported-component declarations in the manifest when behavior changes require them.
- Keep all user-facing text in `strings.xml`; reuse existing strings/resources before adding duplicates. Preserve localized and RTL resources.
- `app/src/main/res/xml/quote_unquote_widget_info.xml` is the widget contract: changes must stay compatible with provider metadata and RemoteViews layouts.

## Modules and source sets

- `app/src/main/java/`: legacy Java application code.
- `app/src/main/kotlin/`: newer Kotlin app code.
- Tests mirror this split under `app/src/test/{java,kotlin}/` and `app/src/androidTest/{java,kotlin}/`.
- The app defines `googleplay`, `fdroid`, `espresso`, and `uiautomator` flavors. Google Play-only Firebase code and signing must not leak into F-Droid builds.
- Cloud and utils libraries also define the app flavors. Keep their variant source sets and flavor-specific dependencies in mind.
- Room schemas belong in `app/schemas/`; update them when Room schema changes are made.

## Build and validation

Use JDK 17 and the repository wrapper.

```sh
./gradlew assembleFdroidDebug
./gradlew assembleGoogleplayDebug
./gradlew testFdroidDebugUnitTest
./gradlew testGoogleplayDebugUnitTest
./gradlew :app:testGoogleplayDebugUnitTestCoverage
./gradlew connectedFdroidDebugAndroidTest
./gradlew lintFdroidDebug
./gradlew lintGooglePlayDebug
```

Task names are flavor/build-variant sensitive. App CI uses `:app:testGoogleplayDebugUnitTestCoverage`; use a specific variant rather than a broad task when a targeted check is sufficient.

Static analysis:

```sh
./gradlew detekt
./gradlew ktlint
./gradlew :app:checkstyle
./gradlew :app:spotlessCheck
./gradlew :app:spotlessApply
```

`spotlessApply` may format Gradle/Kotlin/XML files across the app target. Inspect the diff and avoid unrelated formatting changes.

For an emulator/device, instrumentation tests require the matching variant and a connected Android device or emulator:

```sh
./gradlew :app:connectedGoogleplayDebugAndroidTest
./gradlew :app:connectedFdroidDebugAndroidTest
```

CI is a useful baseline:

- `.github/workflows/static-analysis.yml`: Detekt, ktlint, and lint.
- `.github/workflows/coverage-test.yml`: Google Play debug unit-test/Jacoco coverage.
- `.github/workflows/coverage-androidTest.yml`: connected Android-test coverage.

## Tests

- Unit tests use JUnit 4, MockK, Robolectric, AndroidX test helpers, and coroutines test utilities.
- Prefer existing test doubles and helpers rather than creating competing test infrastructure.
- Android tests use Espresso, UIAutomator, Compose testing, and AndroidX rules.
- Place widget/model/database tests near the affected app package; use `src/test` for JVM/Robolectric tests and `src/androidTest` for device/emulator behavior.
- Any behavior fix must include a focused regression test that would fail without the change. Update existing tests rather than duplicating fixtures.
- Database, cloud restore/backup, and widget tests may depend on assets or schema fixtures under `app/src/test/resources/`, `app/src/androidTest/assets/`, and `app/src/main/assets/`.

## Secrets and local configuration

- Never commit `local.properties`, `app/google-services.json`, keystores, decrypted credentials, or endpoint values.
- `local.properties` supplies release signing and, where applicable, the cloud endpoint configuration. The build creates placeholder files if missing, but real release builds require the decoded values.
- Use the environment variables `REMOTE_DEVICE_ENDPOINT_PRODUCTION` and `REMOTE_DEVICE_ENDPOINT_DEVELOPMENT` for cloud endpoint overrides when needed.
- GPG-encrypted secrets and CI decode steps are intentional. Do not replace or weaken them with plain-text repository configuration.

## Change rules

- Make surgical changes; keep the existing Java/Kotlin boundary and module ownership.
- Update only directly related resources, manifest entries, Room schemas, build variants, documentation, and tests.
- For a touched file, resolve deprecations and lintable API misuse proactively without broad unrelated modernization.
- When changing a preference: update its preference class, configuration UI, `PreferencesFacade`/widget key if needed, and widget update path.
- When changing a quote source or database query: update selection enums/preferences, repository/model flow, history behavior, and relevant widget/list tests.
- When changing a Room entity or database version: update the schema/fixture, migration strategy, and restoration/backup mapping where affected.
- Use existing doubles and test assets for widget, database, import, restore, and fragment changes.
- Run the smallest relevant variant test plus the applicable lint/static check. Escalate to coverage or connected tests only when the changed behavior requires it.
