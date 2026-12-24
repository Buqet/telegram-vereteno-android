# Vereteno Android

Android-оболочка для Rust-ядра [Vereteno](https://github.com/Buqet/telegram-vereteno).

## Независимые репозитории

- Rust core: `Buqet/telegram-vereteno`
- Android app: `Buqet/telegram-vereteno-android`

Android подключает Rust core через Git tag в `native/Cargo.toml`. Версии и релизы разделены: изменение Rust не выпускает APK автоматически, а обновление UI не требует релиза Rust.

## Обновление Rust core

1. Выпустить новый tag в Rust-репозитории, например `v0.2.0`.
2. Изменить `tag = "v0.2.0"` в `native/Cargo.toml`.
3. Собрать и протестировать Android отдельно.
4. Выпустить Android-релиз с собственной версией.

## Локальная сборка

Требуются Android SDK/NDK, JDK 21 и `cargo-ndk`.

```bash
cargo install cargo-ndk
# Android Studio / Gradle
./gradlew assembleDebug
```

## Релизы

GitHub Actions собирает APK только при push tag вида `android-v*`, например `android-v0.1.0`. Rust-релизы используют собственные tags и workflow в основном репозитории.

Сборка разделяется по ABI: `arm64-v8a`, `armeabi-v7a` и `x86_64`. Для ручного тестирования workflow также публикует подписанный debug APK; release APK остаётся unsigned до добавления production signing key.
