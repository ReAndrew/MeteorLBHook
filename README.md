# MCL — слой совместимости Meteor для LiquidBounce

MCL загружает Fabric-аддоны с точкой входа `meteor`, регистрирует их модули в LiquidBounce и передаёт им события игры через Orbit. В Fabric слой занимает идентификатор `meteor-client` версии `26.3.2`.

[Скачать MCL](https://github.com/ReAndrew/MeteorLBHook/releases/latest) · [English guide](src/main/resources/META-INF/MCL.md) · [GitHub Actions](https://github.com/ReAndrew/MeteorLBHook/actions/workflows/ci.yml) · [Совместимость](TODO.md#проверка-аддонов)

**Нашли баг или несовместимый аддон?** [Создайте Issue](https://github.com/ReAndrew/MeteorLBHook/issues/new?template=bug.yml). Укажите версии и шаги воспроизведения. Из фрагмента лога удалите токены, личные данные и IP-адреса. Можно писать по-русски.

## Установка

1. Подготовьте профиль Minecraft 26.3 с Java 25, Fabric Loader от 0.19.5 и LiquidBounce от 0.43.1. В тестовом профиле использовались Loader 0.20.1, Fabric API 0.169.4+26.3 и Fabric Language Kotlin 1.14.1.
2. Уберите из профиля оригинальный Meteor Client и предыдущие версии MCL. У них один идентификатор Fabric. Скопируйте **один** JAR из [релиза](https://github.com/ReAndrew/MeteorLBHook/releases/latest) в `mods/` рядом с LiquidBounce. После одобрения в [каталоге LB](https://liquidbounce.net/resources?type=Addon) можно установить MCL командой `.marketplace subscribe 964`. При подписке уберите из `mods/` вручную установленный MCL.
3. Добавьте доверенные аддоны под эту версию игры и их зависимости. Аддоны исполняются как обычные моды с правами клиента. Тестовые JAR и папка `refs` для установки слоя не нужны.

### Подключение через Hotwire

После замены MCL перезапустите клиент один раз. Уже установленные аддоны загрузятся при старте. Если в профиле есть [Hotwire](https://github.com/dearIrene/hotwire-public/blob/main/API.md), через него можно добавлять новые аддоны во время игры. Hotwire устанавливается отдельно.

Когда Hotwire завершит установку и вернётся в состояние `READY`, MCL зарегистрирует новые точки входа `meteor` и обновит ClickGUI. Если Hotwire отложил установку до следующего запуска, перезапустите клиент. Для удаления аддона или смены его версии также нужен перезапуск. После выключения аддона в Hotwire уже созданные модули могут оставаться активными до выхода.

В отдельном клиенте с Hotwire `0.9.8.2-beta` проверено подключение Meteorist `26.3-2` из главного меню. В MCL появились 38 модулей и три элемента HUD аддона. В пяти профилях Fabric дополнительно проверяется, что повторное обнаружение не создаёт копии модуля, настроек и вкладки.

## Управление

- Откройте ClickGUI LiquidBounce. Категории аддонов появятся рядом с категориями LB. Настройки, бинды, подсказки и конфигурацию отображает и сохраняет LB.
- В `Render` есть два модуля MCL, оба по умолчанию выключены. `better-tooltips` добавляет подсказки и просмотр контейнеров. Зажмите левый Alt для превью или нажмите среднюю кнопку для штатного окна LB. В творческом режиме по умолчанию сохраняется копирование предмета. `item-highlight` подсвечивает слоты с выбранными предметами.
- В `Render` появится и `break-indicators`, если аддон добавит ему настройки и обработчик отрисовки. Проверен [отдельный миксин Meteor Plus](playtest/06/reports/break-indicators.log).
- Бинды модулей синхронизируются с LB. Режим `Hold` соответствует `toggleOnBindRelease` у Meteor. Для полей координат доступна кнопка `Locate`. Она подставляет позицию блока под прицелом или игрока.
- Вкладки аддонов находятся в `Settings → Meteor Tabs`, включая `Quick Settings` у Numby Hack и [Hontun](playtest/06/reports/cef/clickgui-hontun.png). Виджеты модулей появляются в группе `Meteor Widgets` после входа в мир.
- Когда аддон открывает отдельное окно, его элементы доступны в `Settings → Meteor / <заголовок>` до закрытия ClickGUI. У окна без заголовка группа называется `Meteor Window`.
- Окна подтверждения `OkPrompt` и `YesNoPrompt` используют стандартный диалог Minecraft. Если у запроса есть ID, выбор «больше не показывать» действует до конца сеанса.
- Для отдельной настройки и для `ModuleScreen` MCL создаёт временную панель. Она меняет исходные настройки модуля. Скопированные через буфер обмена значения можно вставить в модуль с тем же именем. При закрытии панель удаляется.
- Аддоны могут искать модули по алиасам LB. Например, `AutoLogin` и `AutoRegister` открывают доступ к `AutoAccount`. При совпадении имён приоритет у точного имени аддона, поэтому `auto-login` из Meteorist остаётся отдельным модулем.
- Аккаунты и прокси открываются в AltManager и ProxyManager LB. Аддонам доступны имя, UUID и тип уже загруженного профиля, а также адрес, порт и состояние SOCKS5. Прокси HTTP не отображаются, в API Meteor нет такого типа. Токены и реквизиты прокси остаются у LB. Новые записи аддонов хранятся отдельно в памяти.
- Если аддон расширяет BetterChat, его настройки появляются в `BetterChat → Meteor`. Эта группа по умолчанию выключена.
- `NoRender` читает флаги `AntiBlind`. Настройки, добавленные к нему аддоном, появляются в `AntiBlind → Meteor`. `AutoEat` управляет только группой `SmartEat → AutoEat`. Для её работы сам SmartEat должен быть включён.
- `InventoryTweaks.mouseDragItemMove()` читает состояние штатного ItemScroller. Обработку перетаскивания с Shift выполняет LB.
- Кнопка аддона выглядит как переключатель. Каждое изменение запускает действие один раз. Для кнопок с пометкой `toggle twice` переключите значение дважды за пять секунд. Действия не сохраняются в конфигурацию.
- Для Discord включите RichPresence в LB и группу `Settings → RichPresence → Meteor`. Если установлен Numby, выключите `numby-details` для своих строк. Задайте текст в `line-1-messages` и `line-2-messages`. Пустой список оставляет соответствующую строку LB. Подключение к Discord, приложение, кнопки, изображения и время остаются у LB. При отключении группы возвращается текст LB.
- Команды используют префикс LB. При конфликте добавляется `meteor-`, например `.meteor-clear`.
- При ошибке аддона Notifier показывает `MCL Addon Error`, при ошибке интеграции с LB — `MCL LB Error`. Пример текста — `ERROR: NullPointerException. check logs`. Подробности в `logs/latest.log`. Одинаковая ошибка подавляется на минуту. Уведомления выводятся после входа в мир.

### Meteor HUD

В `Settings → Meteor HUD` включите нужный элемент. Настройки находятся в теме LB, а сами элементы остаются на игровом оверлее. У `numby-text` и `meteorist` выберите готовый вариант в `Presets` или введите текст со Starscript в `text`. При пустом тексте элемент скрыт. Для ручного размещения включите `Custom Position` и настройте привязку и смещения в пикселях GUI. Справа и снизу используйте отрицательные смещения. При выключенной ручной позиции MCL размещает элементы в колонке слева.

Команды `.meteorhud list`, `.meteorhud add <имя>` и `.meteorhud remove <имя>` управляют теми же экземплярами, что и переключатели LB. Например, `.meteorhud add lag-notifier` включает индикатор задержки. При нормальном соединении он скрыт.

LB сохраняет параметры одного элемента каждого типа. Копии, которые аддон сам создаёт через `Hud.add` с координатами, живут отдельно. MCL вызывает `tick` раз за игровой тик и рисует активные элементы на каждом кадре. Перетаскивания в редакторе HUD LB нет.

После выбора пресета, изменения числа строк кнопкой виджета или регистрации нового HUD MCL обновляет страницу ClickGUI. Положение прокрутки может сброситься. Обычный ввод в поле не вызывает перезагрузку.

## Что проверено

В test8 исправлен запуск Wayclef 0.9.0-beta.7. Оба перенаправления из его миксинов применились. Проверены импорт настроек по старому имени `soprano-navigation`, модуль `wayclef-navigation` и команда `wayclef`. Камерой управляет FreeCam из LB. Проверка не затрагивала навигацию в мире.

### Набор для проверки

Команда `python3 .github/ci/fetch.py --addons-only` загружает десять оригинальных JAR в `MODS_TO_CHECK/` и проверяет их SHA-256. Это девять разных аддонов. **Две версии Meteorist нужно проверять по очереди.** Для Dino Printer дополнительно нужны [Litematica 0.29.2](https://modrinth.com/mod/litematica/version/wY6SgUwn) и [MaLiLib 0.30.3](https://modrinth.com/mod/malilib/version/231JjEDd). Зависимости Dino Printer в набор не входят.

После сборки `bash tests/addons.sh folder` проверяет байткод всех JAR в этой папке без их запуска. Результаты находятся в `build/folder/`. Проверяются ссылки на API, селекторы миксинов, прямые вызовы заглушек и источники событий. Проверка в Actions использует только закреплённые в репозитории версии. Полный запуск игры и тесты Hotwire выполняются отдельно.

### Профили LiquidBounce

Тестовая версия LiquidBounce — `0.43.1+26.3`, официальный снимок сборки № 68. SHA-256 файла `../refs/deps/LiquidBounce.jar` — `5d9182ddc91e29f0ce1f4b66f4e777fb562dbf63fb9367db9d99ded8489a95ba`. Исходники LB для сверки темы лежат в `../refs/LiquidBounce`, коммит `43a2a7e8e`. Файлы игрового профиля не используются тестами.

| Набор Fabric | Модули | Настройки модулей | Элементы ClickGUI |
| --- | ---: | ---: | ---: |
| Без аддонов | 2 | 11 | 15 |
| Numby Hack 2.9.1 | 26 | 194 | 215 |
| Meteorist 26.3-1 | 39 | 510 | 617 |
| Meteorist 26.3-2 | 40 | 518 | 627 |
| Numby Hack и Meteorist 26.3-2 | 64 | 701 | 828 |

Числа включают два модуля MCL. У самих аддонов в последней строке 62 модуля, 690 настроек и семь элементов HUD. У MCL также есть `lag-notifier`. Отдельно проверяются восемь групп [Meteor HUD](playtest/06/reports/cef/clickgui-hud.png), 11 текстовых пресетов и изменение [очереди Walkerist](playtest/06/reports/cef/clickgui-walker.png). При игровом тесте проверяются переключение `confetti`, бинд, кнопка Quick Settings, группа RichPresence, команды, уведомления, отрисовка текста и сохранение настройки Meteorist при перезапуске.

Штатная Svelte-тема проверяется во [встроенном Chromium](playtest/06/reports/cef/client.log) и в [Firefox](playtest/06/reports/verify-all.log). При вводе обеих строк в ClickGUI клиент LB отправляет их через Unix-сокет в тестовый приёмник Discord IPC. Проверяются сохранение изображений, кнопок и времени, а также возврат исходного статуса. Отображение в настоящем Discord и поведение каждого игрового модуля по отдельности ещё не проверены.

В семи проверенных JAR разрешились все найденные прямые ссылки на классы, поля и методы Meteor и Discord IPC. Дополнительно проверяются имена классов Meteor в аннотациях `@Mixin`. У Hontun, Meteor Plus и Meteor Rejects есть пропуски. [Таблица по аддонам](TODO.md#проверка-аддонов) показывает результаты обоих этапов. Наличие класса не гарантирует успешное применение mixin.

В test6 исправлено [падение test5 на первом кадре](playtest/06/reports/test5-frame-repro.log). Hontun 1.1.0 искал закрытый метод `MeteorRenderPipelines.add(RenderPipeline)` через `getDeclaredMethod`. В MCL появился этот метод, а проверка ссылок теперь распознаёт и такой способ поиска по постоянному имени и списку литералов классов. [Результат до](playtest/06/reports/test5-lookup.log) · [Результат после](playtest/06/reports/links.log).

У Hontun загрузились без инициализации 952 из 952 классов. В [отдельном профиле](playtest/06/reports/hontun-gui.log) и [с Numby и Meteorist](playtest/06/reports/cef/client.log) загружен исходный `hontun-gui.mixins.json`. В нём 26 миксинов Meteor и пять клиентских, включая `MinecraftRenderFrameMixin`. На [вкладке Hontun](playtest/06/reports/cef/clickgui-hontun.png) доступны 17 элементов управления. Переключение `light-mode` меняет настройку аддона. Активной остаётся тема LiquidBounce. Minecraft скомпилировал два шейдера `ROUNDED_UI` и отрисовал [два прямоугольника](playtest/06/reports/rounded-ui.png). На снимке проверены скругление, смещение и отсечение. Полный Hontun не запускался. В test6 отсутствовала цель `ServerCommand`. С test9 запрос Hontun на вход через Microsoft открывает подтверждение для штатного входа LB. Аддон получает результат отмены.

Для части классов Meteorist, Meteor Plus и Meteor Rejects в тестовой среде отсутствуют внешние зависимости, включая Minescript, Xaero, полную версию Baritone, ExploitPreventer и SeedCrackerX. Расширенная проверка `bash tests/addons.sh all` завершается с кодом 1.

## Ограничения

Поддержка API частичная. В test9 осталось 14 методов с вызовом `StubLog` из прежних 97. Это 13 методов InfinityMiner и `MicrosoftLogin.login(String)`. Счётчик не охватывает все ограничения.

- `Modules.getAll()` перечисляет только модули, зарегистрированные через слой. Поэтому `keybinds` из Meteorist не показывает все бинды LB. Для общего списка используйте штатный виджет [Binds](playtest/06/reports/cef/notice-addon.png). В левом верхнем углу на снимке видны и Click GUI, и модуль Numby.
- Для зарегистрированных конвейеров GUI поддерживаются треугольники с форматами `POS2`, `POS2_COLOR`, `POS2_TEXTURE_COLOR`, буферами uniform и одной текстурой. При извлечении GUI такие команды выполняются поверх интерфейса, в основном буфере кадра. За компиляцию отвечает кэш Minecraft, за загрузку вершин — LB.
- Произвольная отрисовка тем Meteor, дополнительные цели рендера и редактор расположения Meteor HUD не воспроизводятся. Выбор цвета выполняет LB. У `WHueQuad` и `WBrightnessQuad` оставлены только классы для совместимости.
- Включение и бинд `Notebot` связаны с LB. Для нот и песен доступны `Note` и `Song`. Выбор NBS и запуск связаны с Notebot в LB. Локальный предпросмотр поддерживает паузу и продолжение. При воспроизведении на блоках после паузы песня запускается сначала. Настройки рендера и настройки блоков определяет LB.
- Flight использует Fly, NoFall и AntiHunger используют одноимённые модули LB. За отскок отвечает AntiBounce. Повороты проходят через RotationManager.
- При наличии Baritone MCL использует его API. Без него для движения доступен AutoWalk. Сборка не содержит Baritone.
- `FakePlayerEntity` использует локальные ID LB и стандартный скин. Аддон управляет появлением и удалением копий. В список команды LB они не добавляются.
- Точки сохраняют UUID, координаты и измерение при записи и чтении NBT. Список живёт в памяти, автоматического сохранения на диск и отрисовки точек пока нет.
- Подключение аккаунтов и прокси выполняется через штатные менеджеры LB. MCL не предоставляет токены и не проверяет соединения прокси.
- Исключения из списка еды в API `AutoEat` применяются только к запросам `shouldEat()`. Для второй руки LB не указывает инициатора действия. Состояние `eating` в этом случае оценивается по типу предмета и порогу голода.
- `FontUtils` поддерживает Inter Regular и Bold из ресурсов LB и читает явно выбранный файл. Автоматического обхода папок со шрифтами нет.
- Сбои загрузчика и применения mixin могут произойти до запуска Notifier. В таком случае смотрите первую причину сбоя в `logs/latest.log`.

## GitHub Actions

При каждом push, pull request и запуске из вкладки Actions [проверка MCL](.github/workflows/ci.yml) собирает мод на Java 25, проверяет API, виджеты, уведомления, совместимость десяти JAR из [списка версий](.github/ci/fixtures.lock) и запускает пять изолированных профилей Fabric с Numby и двумя версиями Meteorist. В артефакте `MCL-26.3-<номер>` лежат проверенный JAR и его SHA-256.

Чтобы отключить этап, добавьте в коммит пустой файл с точным именем в корне репозитория рядом с `build.sh`. Для включения удалите его из следующего коммита.

| Файлы в корне | Тесты | Артефакт |
| --- | --- | --- |
| Нет флагов | Да | Да |
| `skipTests` | Пропущены | Да |
| `skipBuild` | Да, на временной сборке | Нет |
| Оба файла | Пропущены | Нет, зависимости не скачиваются |

В свежей копии проекта запустите `python3 .github/ci/fetch.py --tests` и затем `bash tests/run.sh`. Для сборки без тестов достаточно `python3 .github/ci/fetch.py` и `bash build.sh --skip-tests`. Скрипт проверяет SHA-256 каждого входного файла. Соседний каталог `../refs` должен быть пустым или уже содержать именно эти версии. В CI используется официальный клиент Minecraft. Для тестов в игре, Hontun и Chromium нужны дополнительные локальные ресурсы.

## Сборка и тесты

Команды запускаются из `layer/`. Для сборки нужны Java 25, библиотеки в `libs/`, `../refs/deps/` и API в `../refs/hotwire/hotwire-core.jar`. API используется при компиляции и не попадает в JAR слоя. Для тестов Fabric нужны ресурсы в `../refs/`, Linux и Bubblewrap. Для запуска клиента используются Xvfb и Mesa. Тестовые профили создаются в `build/` с отключённой внешней сетью и удаляются при выходе. Ссылки на `playtest/` ведут к локальным отчётам и снимкам экрана, которые не входят в репозиторий.

```bash
bash build.sh
GRADLE_USER_HOME="$PWD/../refs/gradle" gradle --offline --no-daemon build
bash tests/run.sh
bash tests/run.sh theme
bash tests/cef-assets.sh
bash tests/run.sh cef
bash tests/profiles.sh
bash tests/client.sh vanilla break-indicators
bash tests/hontun-pipeline.sh
bash tests/client.sh vanilla client hontun-gui
bash tests/client.sh both cef hontun-gui
```

Первая команда собирает `build/meteor-compat.jar`, вторая — `build/libs/meteor-compat-26.3.2.jar`. Для побайтовой сверки добавьте к Gradle `--rerun-tasks`. При инкрементальной компиляции в отладочной информации могут отличаться имена аргументов анонимных классов. Скрипт `run.sh` собирает слой, проверяет основные аддоны и запускает пять профилей Fabric. В режиме `theme` нужны Firefox и geckodriver. Для режима `cef` на Linux x86_64 один раз запустите `bash tests/cef-assets.sh`. Скрипт получает Chromium из репозитория ресурсов LB в `../refs/cef` и сверяет SHA-256.

Оба режима добавляют одиночный мир с двумя аддонами и перезапуск с теми же настройками. В `build/client-both-theme/` или `build/client-both-cef/` остаются снимки ClickGUI и журналы `output.log`, `theme.log`, `discord.log`, `restart.log`. Ошибки с меткой `MCL_EXPECTED` намеренно вызываются в тестах аддона и хуков LB. Несколько одновременных исключений одного типа из аддона дают одно уведомление. Отдельное уведомление приходит от LB.

Команда `bash tests/client.sh vanilla break-indicators` извлекает из Meteor Plus один исходный миксин и подключает его во временном профиле. Точка входа аддона и другие его миксины не загружаются.

Скрипт `bash tests/hontun-pipeline.sh` проверяет создание `ROUNDED_UI` без запуска Minecraft. Для воспроизведения `NoSuchMethodException` укажите старый файл аргументом `bash tests/hontun-pipeline.sh playtest/05/meteor-compat-26.3.2-test5.jar`. При наличии локальной копии Hontun этот тест на текущей сборке также запускает `tests/run.sh`.

Параметр `hontun-gui` проверяет [виджеты](tests/hontun-gui/HontunGuiProbe.java) и [прямоугольники](tests/hontun-gui/HontunRoundedProbe.java) в Minecraft. Скрипт сверяет SHA-256 файла `../refs/hontun-1.1.0-26.3.jar` и копирует в профиль [графические классы, шейдеры и шрифты](playtest/06/reports/gui-inputs.log). Тест сам создаёт `HontunGuiTheme` и вызывает `HontunTab.register()`. В тестовой обвязке у класса `Hontun` есть только поле `THEME`, а `HontunGeo.setEnabled` ничего не делает. Точки входа Hontun и DraggableLists не запускаются. Тестовые классы не попадают в MCL.

Скрипт `profiles.sh` требует готовый `build/meteor-compat.jar`. Он проверяет в одиночном мире чистый профиль, Numby и обе версии Meteorist по отдельности. Повторить отдельный запуск можно через `bash tests/rpc.sh both` или `bash tests/client.sh both theme`.

Команда `bash tests/addons.sh all` запускает расширенную диагностику. Она возвращает код 1 при пропусках API, отсутствии опциональных классов или прямых вызовах заглушек. Отчёты лежат в `build/links.log`, `build/mixins.log`, `build/addons.log` и `build/addons/*.log`. Режим `core` допускает только известное отсутствие класса JobControl у опциональной интеграции Meteorist с Minescript.

## Что нашлось в истории Donut Addon

В коммите `92601bc` появился пакет `dev.donut.addon.mv.compat`. В снимке `a4c311f` [DonutAddon](../refs/donut-addon/src/main/kotlin/dev/donut/addon/DonutAddon.kt) регистрирует собственные модули, слушатели и HUD в LB. Его класс [MeteorClient](../refs/donut-addon/src/main/java/dev/donut/addon/mv/compat/MeteorClient.java) даёт перенесённым исходникам доступ к игре, локальной шине событий и журналу. Загрузчика сторонних JAR по точке входа `meteor` в этом пакете нет.

За основу для загрузки JAR взят [AC2LB](../refs/AC2LB/README.md). В текущем слое [AddonManager](src/main/java/meteordevelopment/meteorclient/addons/AddonManager.java) получает аддоны из Fabric, а [MeteorCompatAddon](src/main/java/meteordevelopment/meteorcompat/MeteorCompatAddon.java) связывает их с LB.

## Лицензия

В основе слоя лежат AC2LB и [Meteor Client](https://github.com/MeteorDevelopment/meteor-client) под [GPL-3.0-or-later](LICENSE). Orbit 0.2.4 и Starscript 0.2.5 распространяются под [MIT](src/main/resources/META-INF/LICENSE-Orbit-Starscript.txt). В разработке, проверке и сборке участвовал OpenAI Codex (GPT-6).
