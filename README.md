<p align="center"><img src="docs/icon.svg" width="120" alt="YoloFox"></p>

<h1 align="center">YoloFox</h1>

<p align="center">Firefox для Android, где можно сжечь сайт<br>вместе со всеми его следами</p>

<p align="center">
  <img src="https://img.shields.io/badge/Android-8%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Android: 8+">
  <a href="https://github.com/mozilla-firefox/firefox"><img src="https://img.shields.io/badge/%D0%BE%D1%81%D0%BD%D0%BE%D0%B2%D0%B0-Firefox_162.0.2-6750A4?style=for-the-badge" alt="основа: Firefox 162.0.2"></a>
  <img src="https://img.shields.io/badge/%D0%BB%D0%B8%D1%86%D0%B5%D0%BD%D0%B7%D0%B8%D1%8F-MPL_2.0-4F378B?style=for-the-badge" alt="лицензия: MPL 2.0">
</p>

<p align="center"><a href="https://github.com/pyfoldek/yolofox/releases/latest"><b>Скачать APK</b></a> · <a href="https://yolo.pyfold.org">Все приложения Yolo</a></p>

Полноценный форк, собранный из исходников Mozilla Fenix, а не обёртка над WebView.

## Возможности

- **Призрак:** ничего не попадает в историю, сайты не могут просить разрешения
- **Сжечь сайт:** закрывает вкладки сайта и стирает его куки, хранилище, кэш, разрешения и историю
- **Ластик:** нажми на любой элемент страницы, и он исчезнет насовсем
- **Тёмная страница:** затемняет один сайт или все светлые
- **uBlock Origin** ставится одним нажатием из каталога Mozilla

## Приватность с первого запуска

- Строгая защита от слежки, только HTTPS во всех вкладках, Global Privacy Control
- Телеметрия, эксперименты, отчёты о сбоях, рекламные ярлыки, истории и поисковые подсказки выключены
- Нет приветственных экранов Mozilla и окон согласия

**Что всё ещё обращается к Mozilla:** дополнения и их обновления, списки Safe Browsing, отзыв сертификатов, удалённые настройки движка и Firefox Sync, если в него войти.

## Оформление

Один цвет управляет всеми цветами приложения, 12 готовых. Скругление и отступы настраиваются, есть чёрная тема для OLED.

## Установка

Файл `YoloFox-arm64-v8a.apk` лежит в [Releases](https://github.com/pyfoldek/yolofox/releases). Ставится рядом с Firefox.

> [!IMPORTANT]
> Обновления не приходят сами. Исправления безопасности Mozilla появляются только с новой сборкой YoloFox.

## Как устроен

В репозитории лежат только изменения. GitHub Actions берёт выпуск Firefox из `upstream.env`, накладывает `patches/` и `overlay/`, собирает и подписывает приложение. Движок Gecko — готовая сборка Mozilla из того же коммита.

| Путь | Зачем |
|---|---|
| `patches/` | правки файлов Firefox |
| `overlay/` | новые файлы |
| `tools/apply.sh` | накладывает то и другое на чистые исходники |
| `tools/export.sh` | сохраняет правки из `upstream/` обратно |
| `tools/colors.py`, `tools/brand.py` | цвета XML и логотип |

## Лицензия

Код под [MPL 2.0](https://www.mozilla.org/MPL/2.0/), шрифт под [OFL](brand/OFL.txt). Firefox является товарным знаком Mozilla Foundation, проект с Mozilla не связан.
