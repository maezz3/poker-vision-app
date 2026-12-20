# Poker Vision Trainer

<p align="center">
  <img src="docs/icon.png" width="128" alt="Иконка Poker Vision Trainer">
</p>

**Тренажёр чтения покерных комбинаций с камерой** — Android-приложение на Kotlin и Jetpack Compose.
Наведите камеру на реальные карты: встроенная модель YOLOv8n → TensorFlow Lite распознаёт их
в реальном времени, а приложение показывает лучшую комбинацию из 5–7 карт и объясняет её.
Внутри — три тренажёра, справочник комбинаций и раздельная статистика. Работает полностью
офлайн, без аккаунтов, рекламы и интернета.

[![Android CI](https://github.com/maezz3/poker-vision-app/actions/workflows/android-ci.yml/badge.svg)](https://github.com/maezz3/poker-vision-app/actions/workflows/android-ci.yml)
![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.3-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![TensorFlow Lite](https://img.shields.io/badge/TensorFlow%20Lite-2.16-FF6F00?logo=tensorflow&logoColor=white)
![Tests](https://img.shields.io/badge/tests-132%20JVM%20%7C%2014%20instrumented-1B5E49)

[![Скачать APK](https://img.shields.io/badge/%D0%A1%D0%BA%D0%B0%D1%87%D0%B0%D1%82%D1%8C-APK%20v1.0.0%20%C2%B7%20demo-1B5E49?logo=android&logoColor=white)](https://github.com/maezz3/poker-vision-app/releases/latest)

## Возможности

- **Распознавание карт по камере** — YOLOv8n (52 класса) в формате TFLite, обучена на реальных
  фото двух колод: латинские индексы `A/K/Q/J/10` и русские `Т/К/Д/В`.
- **Real-time overlay** — рамки и подписи карт поверх превью, плавное сглаживание 60 fps и
  стабилизация набора карт; комбинация обновляется под камерой на лету.
- **«Угадай комбинацию»** — случайная раздача 5–7 карт, 10 вариантов ответа, разбор лучшей
  пятёрки с выделением карт рамкой.
- **«Собери комбинацию»** — задание (например, «Собери стрит-флеш»), реальные карты перед
  камерой и живая проверка: «Видно карт: N», «Сейчас: Две пары — не то», «Готово!».
- **«Кто выиграл?»** — 5 общих карт стола и по 2 карты двух игроков; выбор победителя или ничьей
  с разбором обеих рук по комбинации и всем кикерам.
- **Справочник и прогресс** — 10 комбинаций с редкостью, примерами и личной статистикой;
  раздельные счётчики по режимам, точность, серии и рекорды.
- **Ручная коррекция карт** — на экране результата можно заменить распознанную карту или убрать
  лишнюю; комбинация пересчитывается сразу.
- **Светлая и тёмная темы**, факты о покере, локальные шрифты и иконки, карты рисуются кодом.
- **Приватность** — нет сетевых запросов и разрешений на интернет; снимки обрабатываются в памяти
  и никуда не сохраняются.

## Скриншоты

### Главное

| | | |
|:---:|:---:|:---:|
| <img src="docs/screenshots/home_light.jpg" width="100%" alt="Главный экран, светлая тема"> | <img src="docs/screenshots/camera_realtime_light.jpg" width="100%" alt="Real-time распознавание карт в камере"> | <img src="docs/screenshots/collect_success.jpg" width="100%" alt="Собери комбинацию: стрит-флеш собран"> |
| **Главный экран**<br>светлая тема | **Real-time распознавание**<br>рамки, уверенность и комбинация под превью | **«Собери комбинацию»**<br>задание выполнено с реальными картами |

### Тренажёры

| | | |
|:---:|:---:|:---:|
| <img src="docs/screenshots/guess_correct.jpg" width="100%" alt="Угадай комбинацию: верный ответ"> | <img src="docs/screenshots/guess_wrong.jpg" width="100%" alt="Угадай комбинацию: неверный ответ и разбор"> | <img src="docs/screenshots/winner_answered.jpg" width="100%" alt="Кто выиграл: разбор двух рук"> |
| **«Угадай комбинацию»**<br>верный ответ и разбор | **«Угадай комбинацию»**<br>ошибка и правильная комбинация | **«Кто выиграл?»**<br>победитель и разбор обеих рук |

### Камера и распознавание

| | | |
|:---:|:---:|:---:|
| <img src="docs/screenshots/camera_result_light.jpg" width="100%" alt="Результат распознавания, светлая тема"> | <img src="docs/screenshots/camera_realtime_dark.jpg" width="100%" alt="Real-time распознавание, тёмная тема"> | <img src="docs/screenshots/camera_result_dark.jpg" width="100%" alt="Результат распознавания, тёмная тема"> |
| **Результат распознавания**<br>светлая тема, 7 карт | **Real-time в тёмной теме**<br>рамки и подписи поверх камеры | **Результат в тёмной теме**<br>карты с уверенностью и «Сбросить» |

### Интерфейс и прогресс

| | |
|:---:|:---:|
| <img src="docs/screenshots/collect_progress.jpg" width="100%" alt="Собери комбинацию: сейчас две пары — не то"> | <img src="docs/screenshots/home_dark.jpg" width="100%" alt="Главный экран, тёмная тема"> |
| **«Собери комбинацию» в процессе**<br>подсказка «Сейчас: Две пары — не то» | **Главный экран**<br>тёмная тема |
| <img src="docs/screenshots/progress.jpg" width="100%" alt="Экран прогресса с раздельной статистикой режимов"> | <img src="docs/screenshots/reference.jpg" width="100%" alt="Справочник покерных комбинаций"> |
| **Прогресс**<br>раздельная статистика трёх режимов и комбинаций | **Справочник**<br>10 комбинаций, редкость, примеры и личная статистика |

## Распознавание на реальных фото

Реальные фото (автор проекта), рамки и подписи — предсказания встроенной модели
(порог уверенности 0.25, class-aware NMS и подавление кросс-классовых дублей):

| | |
|:---:|:---:|
| ![5 карт: A♦, 3♣, K♥, 8♣, 6♥](docs/samples/sample_01_table_5_cards.jpg) | ![5 карт: 8♠, J♣, 6♠, 9♣, 7♥](docs/samples/sample_02_dark_5_cards.jpg) |
| ![5 карт: K♥, 3♦, 9♥, 4♠, A♥](docs/samples/sample_03_dark_5_cards.jpg) | ![4 карты: Q♠, 5♠, A♦, 2♣](docs/samples/sample_04_wood_4_cards.jpg) |

На реальной валидации (75 фото, 324 карты, все 52 класса) модель даёт **Precision 0.926,
Recall 0.961, mAP50 0.979, mAP50-95 0.959**.

## Как запустить

**Быстрее всего — скачать готовый APK** в разделе
[Releases](https://github.com/maezz3/poker-vision-app/releases/latest): это демо-сборка с
debug-подписью для Android 7.0+, которую можно установить на телефон, разрешив установку из
неизвестных источников.

Собрать самостоятельно: нужны Android Studio Rabbit 3+ (или JDK 17+ и Android SDK Platform 37
с Build-Tools 36.0.0), устройство или эмулятор с Android 7.0+ и камерой.

```bash
./gradlew assembleDebug          # debug-APK
./gradlew test                   # JVM-тесты
./gradlew installDebug           # установка на подключённое устройство/эмулятор
```

Готовый APK: `app/build/outputs/apk/debug/app-debug.apk`. В Android Studio достаточно открыть
папку проекта, дождаться Gradle Sync и нажать Run.

<details>
<summary><b>Подробнее: сборка, требования, отчёты и CI</b></summary>

- **JDK:** 17+; Android Studio использует встроенный JBR. Если `JAVA_HOME` указывает на старую
  Java, укажите JDK 17+ (например, JBR из Android Studio).
- **Android SDK:** Platform 37 (`compileSdk = 37`) и Build-Tools 36.0.0. Для CLI-сборки нужен
  `ANDROID_HOME` / `ANDROID_SDK_ROOT` или `local.properties` (в репозиторий не входит).
- **Пакет:** `applicationId` и `namespace` — `com.example.pokervision`; `minSdk 24`,
  `targetSdk 34`, `compileSdk 37`.

Команды (Windows — `gradlew.bat ...`):

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew test
./gradlew connectedDebugAndroidTest
./gradlew installDebug
```

- `assembleRelease` собирает release-APK с R8 и удалением неиспользуемых ресурсов (без подписи).
- Отчёты: `app/build/reports/tests/testDebugUnitTest/index.html` (JVM-тесты) и
  `app/build/reports/androidTests/connected/debug/index.html` (UI-тесты).
- Если файл `gradlew` потерял бит исполнения на Linux/macOS: `chmod +x gradlew`.
- **CI:** `.github/workflows/android-ci.yml` на каждый push/PR ставит JDK 17 и Android SDK
  (Platform 37, Build-Tools 36.0.0) и запускает `assembleDebug test lintDebug`.
  Instrumented-тесты в CI не входят — для них нужен эмулятор/устройство.
- **Демо-режим без модели:** в `ml/DetectorProvider.kt` можно включить
  `USE_FAKE_DETECTOR = true` — `FakeCardDetector` вернёт фиксированную руку `A♠ A♥ A♦ K♣ K♠`
  (фулл-хаус), удобно для проверки UI без камеры.

</details>

## Как это работает

- **Кадр с камеры → YOLOv8n → TFLite.** CameraX делает снимок или отдаёт кадры `ImageAnalysis`;
  изображение поворачивается по `rotationDegrees`, вписывается в letterbox 640×640, проходит
  через `Interpreter` и декодируется с class-aware NMS и подавлением кросс-классовых дублей.
- **Real-time.** Кадры анализа (1280×960) берутся с троттлингом 100 мс; рамки сглаживаются
  `LiveOverlaySmoother` на 60 fps, набор карт стабилизируется `LiveHandStabilizer` (3 появления
  в окне 5 кадров), после чего под превью показывается готовая комбинация.
- **Оценка руки.** `HandEvaluator` перебирает все сочетания по 5 карт из 5–7 (не более 21):
  определяет комбинацию, лучшую пятёрку, кикеры и «колесо» A-2-3-4-5; `compare()` сравнивает
  две руки с учётом всех тайбрейкеров для режима «Кто выиграл?».
- **Тренажёры.** `TrainerDeck` равновероятно генерирует все 10 комбинаций для «Угадай»,
  `WinnerDeck` раздаёт стол и две руки для «Кто выиграл?», `CollectViewModel` проверяет
  стабильную руку с камеры в «Собери».
- **Данные — только локально.** Прогресс по режимам и комбинациям и выбранная тема хранятся в
  DataStore Preferences; сетевых зависимостей нет.

<details>
<summary><b>Подробнее: архитектура, пайплайн и структура проекта</b></summary>

### Структура

```text
app/src/main/kotlin/com/example/pokervision/
├── MainActivity.kt                  # Activity, ViewModel-фабрики, тема, PokerVisionApp
├── model/                           # Suit, Rank, Card, StandardDeck, DetectedCard, HandRank,
│                                    # HandResult, HandReference, PokerFacts, TrainerMode, подписи
├── poker/
│   ├── HandEvaluator.kt             # оценка 5–7 карт: 10 комбинаций, кикеры, A-2-3-4-5, compare()
│   ├── TrainerDeck.kt               # генератор раздач «Угадай» (равновероятно 10 комбинаций)
│   └── WinnerDeck.kt                # «Кто выиграл?»: стол 5 карт + две руки по 2
├── data/
│   ├── ProgressRepository.kt        # DataStore poker_progress: статистика режимов и рангов
│   └── ThemeRepository.kt           # DataStore poker_settings: системная/светлая/тёмная тема
├── ml/
│   ├── CardDetector.kt              # интерфейс + CardDetectionException
│   ├── FakeCardDetector.kt          # фиксированная рука для демо
│   ├── TfliteCardDetector.kt        # letterbox, Interpreter, постпроцессинг
│   ├── LetterboxTransform.kt        # геометрия letterbox и обратный пересчёт bbox
│   ├── YoloPostProcessor.kt         # decode, NMS, маппинг 52 классов, IoU, дедупликация
│   ├── LiveHandStabilizer.kt        # стабилизация набора карт (окно 5 / 3 появления)
│   ├── LiveOverlaySmoother.kt       # 60 fps сглаживание рамок между кадрами детекции
│   └── DetectorProvider.kt          # переключатель Fake/TFLite
├── camera/
│   ├── CameraPreview.kt             # Preview + ImageCapture + ImageAnalysis, overlay, «Снять»
│   ├── PreviewMapping.kt            # FIT_CENTER и перевод нормализованных боксов в пиксели
│   └── ImageSizing.kt               # подбор inSampleSize для JPEG (до 2048 px)
└── ui/
    ├── PokerVisionApp.kt            # NavHost: home/camera/trainer/collect/winner/reference/progress
    ├── HomeScreen.kt                # статистика, hero-тренажёр, режимы, прогресс, плашка фактов
    ├── TrainerScreen.kt / TrainerViewModel.kt   # «Угадай комбинацию»
    ├── CollectScreen.kt / CollectViewModel.kt   # «Собери комбинацию» с камерой
    ├── WinnerScreen.kt / WinnerViewModel.kt     # «Кто выиграл?»
    ├── ReferenceScreen.kt           # справочник 10 комбинаций + личная статистика + факты
    ├── ProgressScreen.kt / ProgressViewModel.kt # итог, статистика режимов и комбинаций, сброс
    ├── MainScreen.kt / MainViewModel.kt / MainUiState.kt # камера: превью, результат, коррекция
    ├── components/                  # PokerTopBar, PlayingCardFace/Back, диалоги, переключатель режимов
    └── theme/                       # Theme.kt (светлая/тёмная палитры), Type.kt (три шрифта)
```

### Потоки данных

**Снимок:** `CameraPreview` (`ImageCapture` → JPEG → уменьшение до 2048 px по большей стороне →
поворот по `rotationDegrees` → `Bitmap`) → `MainViewModel.onImageCaptured` → `CardDetector.detect`
на `Dispatchers.Default` → проверка количества карт (5–7) → `HandEvaluator.evaluate` →
`MainUiState.Result(HandResult, List<DetectedCard>)`. Ошибки камеры, снимка, детектора и
неверного количества карт показываются понятным сообщением с кнопкой повтора.

**Real-time:** `ImageAnalysis` (`STRATEGY_KEEP_ONLY_LATEST`, 4:3 ~1280×960, троттлинг 100 мс) →
`ImageProxy.toBitmap()` + поворот → `MainViewModel.detectLiveFrame` на отдельном executor →
нормализованные `bbox` → `LiveOverlaySmoother` → Compose `Canvas` поверх `PreviewView`
(`PreviewMapping.fitCenterRect`) → `LiveHandStabilizer` (окно 5 кадров, минимум 3 появления
карты) → `HandEvaluator.evaluate` для стабильных 5–7 карт → карточка комбинации под превью.
Кадр анализа и `Bitmap` всегда освобождаются; при обработке снимка новые кадры пропускаются.

**Тренажёры и прогресс:** `TrainerDeck` строит 5-карточную основу нужной комбинации и расширяет
её до 5–7 карт с проверкой через `HandEvaluator`, что лучшая комбинация не изменилась.
`WinnerDeck.deal()` тасует `StandardDeck`, раздаёт 5 карт стола и по 2 карты игрокам и сравнивает
две 7-карточные руки через `HandEvaluator.compare`. `CollectViewModel` оценивает стабильную руку
с камеры и засчитывает задание, если комбинация совпала (стрит-флеш принимает рояль).
`ProgressRepository` пишет в DataStore (`poker_progress`) раздельные счётчики по `TrainerMode`
(`mode_<MODE>_answered/correct/streak/best_streak`) и по каждому `HandRank` для «Угадай»;
старые общие ключи при первом новом ответе переносятся в `GUESS`.

</details>

<details>
<summary><b>Подробнее: стек и версии</b></summary>

| Компонент | Версия | Назначение |
|---|---|---|
| Android Gradle Plugin | 9.5.3 | встроенный Kotlin |
| Gradle Wrapper | 9.6.1 | `gradle/wrapper/gradle-wrapper.properties` + checksum |
| Kotlin / Compose Compiler Plugin | 2.3.20 | `org.jetbrains.kotlin.plugin.compose` |
| Compose BOM | 2026.03.01 | Compose UI/Foundation 1.10.6, Material3 1.4.0 |
| compileSdk / targetSdk / minSdk | 37 / 34 / 24 | |
| Lifecycle (runtime, viewmodel) | 2.10.0 | `ViewModel`, `collectAsStateWithLifecycle` |
| Navigation Compose | 2.10.2 | Home / Камера / 3 тренажёра / Справочник / Прогресс |
| DataStore Preferences | 1.3.0 | локальный прогресс и тема |
| CameraX (core, camera2, lifecycle, view) | 1.7.0 | Preview + ImageCapture + ImageAnalysis |
| TensorFlow Lite | 2.16.1 | `org.tensorflow:tensorflow-lite` |
| TensorFlow Lite Support | 0.4.4 | `ImageProcessor`, `TensorImage`, `FileUtil` |
| JUnit / coroutines-test | 4.13.2 / 1.10.2 | JVM-тесты |
| AndroidX Test / Espresso | 1.3.0 / 1.7.0 / 3.8.0-alpha04 | instrumented-тесты |

Hilt, Room, Retrofit и WorkManager не используются. `tensorflow-lite-support:0.4.4` и его
транзитивный `tensorflow-lite-support-api:0.4.4` объявляют одинаковый namespace, поэтому в
`gradle.properties` установлено `android.uniquePackageNames=false` (предупреждение manifest
merger ожидаемо). Espresso `3.8.0-alpha04` зафиксирован только в `androidTestImplementation`,
чтобы Compose UI-тесты работали на эмуляторе API 37.

</details>

## Модель

В репозитории лежит обученная модель `app/src/main/assets/poker_yolo.tflite` (12.3 МБ):
YOLOv8n, 52 класса. Изначально модель обучили на синтетическом датасете **Roboflow Playing Cards v3**
(**10 100 фото**, 720×720, рамки вокруг уголковых индексов), а затем дообучили на **489 реальных
фото** двух колод (полные рамки карт) в два этапа — с добавлением фото лицевых карт `J/Q/K` и
`В/Д/К`. На реальной валидации (75 фото, 324 объекта): **P 0.926, R 0.961, mAP50 0.979,
mAP50-95 0.959**.

<details>
<summary><b>Подробнее: классы, экспорт, контракт и замена модели</b></summary>

- **Обучение:** базовый YOLOv8n обучен на синтетике Roboflow Playing Cards v3 (10 100 фото,
  уголковые рамки, 52 класса); затем два этапа fine-tune на реальных фото двух колод
  (489 размеченных снимков, полные рамки карт, плюс фото лицевых карт для второго этапа).
- **Формат:** вход `FLOAT32 [1, 640, 640, 3]` (RGB, `0..1`), выход `FLOAT32 [1, 56, 8400]`
  (сырой YOLOv8 без встроенного NMS, нормированные координаты `cx, cy, w, h` в `0..1`).
- **Классы (52):** `10C, 10D, 10H, 10S, 2C..2S, ..., 9C..9S, AC..AS, JC..JS, KC..KS, QC..QS`
  (внутри ранга масти `C, D, H, S`). Русские обозначения на реальных картах — те же классы:
  `Т→A, Д→Q, В→J, К→K`. Порядок закреплён в `YoloPostProcessor.classCards` и тесте.
- **Экспорт:** `yolo export model=best.pt format=tflite imgsz=640` через **Ultralytics 8.4.82**
  (в 8.4.83+ `format=tflite` заменён на LiteRT-экспорт, не работающий на Windows).
- **Препроцессинг:** letterbox 640×640 с серыми полями `(114, 114, 114)` (как при обучении),
  `NormalizeOp(0f, 255f)`; геометрия вынесена в `LetterboxTransform`.

Ключевые константы `TfliteCardDetector.kt`:

```kotlin
MODEL_ASSET = "poker_yolo.tflite"
INPUT_SIZE = 640
CONFIDENCE_THRESHOLD = 0.25f      // снижен с 0.35: реальные/повёрнутые карты дают 0.28–0.34
IOU_THRESHOLD = 0.45f
NMS_CLASS_AGNOSTIC = false        // class-aware NMS: соседние повёрнутые карты не глушат друг друга
OUTPUT_BOXES_NORMALIZED = true    // координаты выхода 0..1
DUPLICATE_BOX_IOU_THRESHOLD = 0.7f // suppressCrossClassDuplicates: одна карта двумя классами
```

**Постпроцессинг:** порог уверенности → class-aware NMS → `suppressCrossClassDuplicates`
(если одна карта предсказана двумя классами с IoU > 0.7, остаётся более уверенный бокс) →
маппинг индекса класса в `Rank`/`Suit` → обратный letterbox `bbox` → удаление дубликатов
одинаковых карт (`distinctBy { it.card }`).

**Замена модели:**

1. Положите новый `.tflite` в `app/src/main/assets/poker_yolo.tflite`.
2. Проверьте `DetectorProvider.USE_FAKE_DETECTOR = false`.
3. Сверьте константы `TfliteCardDetector.kt` с форматом модели: для координат в пикселях
   `0..640` поставьте `OUTPUT_BOXES_NORMALIZED = false`; для квантованного входа/выхода,
   встроенного NMS или обучения без letterbox потребуется адаптация препроцессинга и
   `YoloPostProcessor`.
4. Если порядок классов в датасете другой — обновите `YoloPostProcessor.classCards` и тест
   `YoloPostProcessorTest.classIndexToCard_matchesPlayingCardsDatasetOrder`.

</details>

## Тесты

**132 JVM-теста (JUnit4)** и **14 instrumented-тестов** (12 Compose UI + 2 теста TFLite-детектора;
13 проходят, 1 пропускается при наличии модели). В CI запускаются `assembleDebug test lintDebug`.

<details>
<summary><b>Подробнее: список тестов</b></summary>

### JVM — 132 теста

- `HandEvaluatorTest` — **40**: все 10 комбинаций, флеш-рояль, стрит-флеш, кикеры, 5/6/7 карт,
  «колесо» A-2-3-4-5, дубликаты и границы; `compare()` (кикеры, ничья на рояль-борде, фулл-хаус,
  колесо против 6-хай стрита, лучшая пятёрка из 7).
- `YoloPostProcessorTest` — **13**: обе формы выхода YOLOv8, порог уверенности, нормированные
  координаты `0..1`, NMS (class-aware/class-agnostic), кросс-классовые дубли, маппинг 52 классов.
- `LetterboxTransformTest` — **9**: поля для landscape/portrait/square, масштабирование, обратный
  пересчёт `bbox`, обрезка боксов в сером поле.
- `ImageSizingTest` — **7**: подбор `inSampleSize` для 12/48 МП, граничные и некорректные значения.
- `MainViewModelTest` — **19**: `Idle → Processing → Result`, 5/6/7 карт, сортировка по
  confidence, ошибки, `reset()`, закрытие детектора, ручная замена/удаление карты.
- `LiveHandStabilizerTest` — **5**: появление после 3 кадров, ложный кадр, короткий пропуск,
  смена сцены, `reset()`.
- `PreviewMappingTest` — **5**: `FIT_CENTER`, перевод `bbox` в пиксели, проверка аргументов.
- `LiveOverlaySmootherTest` — **4**: появление, движение, исчезновение рамки, пустое состояние.
- `TrainerDeckTest` — **3**: все 10 комбинаций, согласованность `deal()`, примеры справочника.
- `TrainerViewModelTest` — **4**: старт, верный/неверный ответ, запись в `GUESS`, `nextDeal()`.
- `ProgressStatsTest` — **4**: нулевая точность, округление, раздельная агрегация режимов.
- `CollectViewModelTest` — **6**: задание, решение/нерешение, запись `COLLECT`, `nextTask()`,
  `matches` (рояль за стрит-флеш).
- `WinnerDeckTest` — **5**: 9 уникальных карт, согласованность победителя, ничья, пара тузов
  против пары королей, кикер.
- `WinnerViewModelTest` — **5**: старт, верный/неверный ответ, ничья, запись `WINNER`, `nextDeal()`.
- `HomeViewModelTest` — **3**: первый факт, случайный факт при возврате, листание по кругу.

### Instrumented — 14 тестов

- `HomeScreenTest` — **1**: режимы на Home, статистика, клики, окно «О приложении», факты.
- `TrainerScreenTest` — **4**: раздача и ответ, экран ошибки и разбор, вкладки «Собери» и
  «Кто выиграл».
- `WinnerScreenTest` — **3**: стол/руки и выбор ответа, верный ответ с разбором, неверный ответ.
- `MainScreenTest` — **4**: результат с фулл-хаусом, 7 карт с подсказкой, экран ошибки, диалог
  замены карты.
- `TfliteCardDetectorTest` — **2**: отсутствие модели (пропускается, когда модель есть) и
  инференс на реальном фото `real_photo_qc.jpg` (J♥, Q♠, 7♠, Q♣, K♦) с проверкой letterbox,
  декодирования, NMS, подавления дубля 7♠/6♠ и маппинга классов.

</details>

## Оформление и ресурсы

Светлая и тёмная палитры с повышенной контрастностью переключаются на Home (системная → светлая →
тёмная) и сохраняются в DataStore. Карты рисуются кодом на Compose `Canvas` без растровых
ассетов — с пипсами, фигурами и тёмно-зелёной рубашкой. Лицензии и источники — в
`THIRD_PARTY_NOTICES.md` и `docs/licenses/`.

<details>
<summary><b>Подробнее: шрифты, иконки и карты</b></summary>

- **Шрифты (локально в `res/font/`, SIL OFL 1.1):** **Onest** (текст, кнопки, описания),
  **Playfair Display** (заголовки, названия комбинаций, крупные цифры), **JetBrains Mono**
  (индексы на картах и подписи real-time overlay).
- **Иконки (`res/drawable/ic_*.xml`):** [Tabler Icons](https://tabler.io/icons) (MIT) — камера,
  карты, книга, график, масти, тема, check/close/refresh, меч для «Кто выиграл?»;
  [Lucide](https://lucide.dev/icons) (ISC) — стрелки `arrow-left`/`arrow-right`.
- **Карты:** `PlayingCardFace` рисует всё на одном `Canvas` (фон, рамка, текст через `Paint`,
  масти — `Path` из SVG Tabler через `PathParser`), латинские индексы `A/K/Q/J/10` в двух
  зеркальных углах, классическая раскладка пипсов для 2–10, крупная масть у туза, монограмма
  в рамке у `J/Q/K`; `PlayingCardBack` — тёмно-зелёный узор с мастью. Один draw-узел на карту
  позволяет плавно прокручивать сетку из 52 карт и справочник.
- **Темы:** полные палитры `LightColors`/`DarkColors` в `Theme.kt` (`ThemeMode.SYSTEM/LIGHT/DARK`),
  выбор хранится в `ThemeRepository` (`poker_settings`).

</details>

## TODO — что ещё можно сделать

- [ ] Достижения, цель дня и таймер в тренажёрах (с непростыми условиями получения).
- [ ] Подсказки «какой карты не хватает» в «Собери», режимы 5/6/7 карт.
- [ ] «Ауты и шансы» — отдельный тренажёр подсчёта аутов и вероятности усиления дро-руки.
- [ ] Подписанный release APK/AAB и подготовка к публикации.
- [ ] `strings.xml`, полная локализация и доступность (`contentDescription`, размеры шрифтов).
- [ ] Опционально модель v3: больше фото латинских `J/Q/K` и кириллических `В/Д/К` в обучении;
  при частых обновлениях `.tflite` — Git LFS или GitHub Releases.
- [ ] Подготовка к публикации в Google Play: `targetSdk 35+` и переход на LiteRT / более свежий
  TFLite из-за 16-КБ выравнивания native-библиотеки.

## Ограничения

- Модель обучена на 489 реальных фото двух колод. На новой колоде или дизайне карт возможны
  единичные ошибки (`Q/K`, `8/9` при бликах и поворотах); на экране результата любую карту можно
  исправить вручную.
- Real-time детекция идёт с троттлингом 100 мс; overlay сглаживается на 60 fps, окно стабилизации
  5 кадров фиксирует комбинацию через 3 похожих кадра (~0.5–0.8 с).
- Снимки обрабатываются в памяти и не сохраняются в галерею или файлы; приложение не использует
  интернет и не запрашивает сетевых разрешений.
- Debug-сборка использует debug-подпись; production-подпись release-сборки пока не настроена.

<details>
<summary><b>Технические заметки</b></summary>

- `libtensorflowlite_jni.so` из TFLite 2.16.1 не выровнен под 16-КБ страницы (Lint предупреждает
  `Aligned16KB`). При `targetSdk = 34` это не блокирует запуск; перед публикацией с
  `targetSdk 35+` нужен LiteRT или более свежий TFLite.
- Lint может предлагать более новые версии Compose/Kotlin/Gradle и ругаться на `targetSdk = 34`:
  версии зафиксированы под связку AGP 9.5.3 + Compose BOM 2026.03.01 + Kotlin 2.3.20.
- `FakeCardDetector` (`USE_FAKE_DETECTOR = true`) всегда возвращает одну и ту же руку — это
  демонстрация UI, а не распознавание.

</details>

## Лицензии

Шрифты распространяются по SIL OFL 1.1, иконки Tabler — MIT, Lucide — ISC. Полные тексты и
атрибуция — в [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md) и `docs/licenses/`.
