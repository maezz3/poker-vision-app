# Сторонние ресурсы и лицензии

## Шрифты (SIL Open Font License 1.1)

Файлы лежат в `app/src/main/res/font/`, полные тексты лицензий — в `docs/licenses/`.

- **Onest** — основной шрифт интерфейса (текст, кнопки, описания).  
  Источник: [google/fonts — ofl/onest](https://github.com/google/fonts/tree/main/ofl/onest), лицензия: `OFL-Onest.txt`.
- **Playfair Display** — акцентный шрифт (заголовки, названия комбинаций, крупные цифры).  
  Источник: [google/fonts — ofl/playfairdisplay](https://github.com/google/fonts/tree/main/ofl/playfairdisplay), лицензия: `OFL-PlayfairDisplay.txt`.
- **JetBrains Mono** — моноширинный шрифт (индексы на картах и подписи в real-time overlay).  
  Источник: [google/fonts — ofl/jetbrainsmono](https://github.com/google/fonts/tree/main/ofl/jetbrainsmono), лицензия: `OFL-JetBrainsMono.txt`.

## Иконки (векторные drawable в `app/src/main/res/drawable/ic_*.xml`)

- **Tabler Icons** — `ic_capture`, `ic_cards`, `ic_book`, `ic_chart_bar`, `ic_check`, `ic_close`,
  `ic_refresh`, `ic_info_circle`, `ic_bulb`, `ic_swords`, `ic_suit_heart`, `ic_suit_diamond`,
  `ic_suit_clubs`, `ic_suit_spades`, `ic_theme_sun`, `ic_theme_moon`, `ic_theme_system`.  
  Источник: [tabler/tabler-icons](https://github.com/tabler/tabler-icons), лицензия: **MIT**, текст — `LICENSE-TablerIcons.txt`.
- **Lucide Icons** — `ic_arrow_left`, `ic_arrow_right`.  
  Источник: [lucide-icons/lucide](https://github.com/lucide-icons/lucide), лицензия: **ISC**, текст — `LICENSE-Lucide.txt`.

Иконки получены в виде SVG через Iconify API и сконвертированы в Android VectorDrawable без изменения геометрии.

## Игральные карты

Карты в приложении (`PlayingCardFace`, `PlayingCardBack`) нарисованы кодом на Compose Canvas/Layout;
растровые изображения карт не используются.
