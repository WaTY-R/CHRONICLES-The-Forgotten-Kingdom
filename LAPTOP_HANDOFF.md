# CHRONICLES 0.9.9 · Передача с ноутбука

Актуальная точка указана в REVISION домашнего комплекта. Начните с START_HERE.md и PROJECT_CONTEXT.md. Дальнейшие сведения относятся к предыдущим этапам.

17 декабря 2026 · Minecraft 1.20.1 · Forge 47.4.28 · Java 17 · Gradle 8.10.2

**Рабочая точка для игровых проверок** — [PR #83](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/83), ветка `fix/099-offline-regressions`. Последний коммит игрового кода — [7d309ef](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/commit/7d309efab41ec44d74ce78f1f900e6bb44c4a555). В итоговое дерево включены документация и отдельный установщик из dev 9ca4892. [Issue #6](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/issues/6) остаётся открытым. Релиз 1.0.0 не подготовлен к публикации.

| Блок | Результат |
|---|---|
| Исходная база | dev c1c2aaf, test 8142166. [#79](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/79) уже объединил dev с main 6a19c82. Лицензия MPL-2.0 и уведомления участников сохранены. |
| Профили | [#81](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/81) → test c33fe89 → [#82](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/82) → dev 50c4ac7. Деревья совпадают. Для пяти профилей проверены секции Prism, параметры памяти, потоки, отключение модели, повторное применение и откат. |
| Рейсы | [#45](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/45) 444d769 включён в [#80](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/80) b601438 и далее в #83. Не применять повторно. Поддерживаются старые шесть полей, пауза, возврат, ограничение времени и защита от повторного обмена. |
| Диалоги, RPG и история | 0c2fc1c. Строгая обработка UTF-8 и текстовых фрагментов потока. Проверены сжатие истории, повреждённые счётчики опыта, границы индексов, запрет присвоения чужой старой печати. Полные игровые сценарии остаются открытыми. |
| Интерфейс | ff170eb. Клиентский JAR содержит общие ресурсы chronicles_ui. Для F4 сохранено имя skills_bg с запасной текстурой obsidian. При отсутствии полных панорам и рамок используются доступные ресурсы, штатная панель остаётся видимой без оверлея. Дополнительный пакет resources/ui095 включает модели печатей и замены звуков. |
| Поселения и проверка данных | 2f2c0ab. Один снимок жителей для профессий и хозяйства, пересчёт после переселения и смерти, пропуск повреждённого UUID с предупреждением. Расходы, длительность цикла и награды не изменялись. В tools/verify.py добавлена проверка связей ресурсов и навыков. |

## Финальная передача

Сверить снимок по results/FINAL.md в комплекте. Для точного воспроизведения после клонирования выполнить git switch --detach с указанным там полным SHA. Установщик уже прошёл [#84](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/84) и [#85](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/85). [Установка и откат](INSTALLATION.md), [проблемы](docs/KNOWN_ISSUES.md), [обязательные условия](RELEASE_CHECKLIST.md). Начать с проверки хешей, копии закрытого экземпляра и GAME_QA.csv. Использовать только один из вариантов пакета.

## Продолжение дома

1. Закрыть игру. Сделать отдельную копию домашнего профиля и сохранить местные изменения. Сверить [недостающие материалы](MISSING_FILES.md). Проверять на отдельной копии мира.
2. Для точного воспроизведения получить исходники в новый короткий каталог. В архиве есть снимок исходников без .git. Для проверки истории использовать клон.

```powershell
git clone --branch fix/099-offline-regressions https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom.git ChroniclesQA
Set-Location ChroniclesQA
git rev-parse HEAD
python tools/verify.py
python tools/test_profiles.py
python tools/fetch_mod.py
.\gradlew.bat clean build --max-workers=2 --console=plain
Get-Content build/SHA256SUMS
```

3. Сверить результаты с [QA_099](docs/QA_099.md). Собранные JAR можно брать из проверенного архива. В копии профиля исключить одновременную загрузку старых и новых версий. На выделенный сервер не ставить kingdom-ui. Сверить config/ftbquests с местными правками. Не заменять личные настройки диалогов примером.
4. Установить при необходимости папку ui095 в resourcepacks так, чтобы pack.mcmeta лежал в корне пакета. Полный домашний пакет поставить выше при проверке его собственных текстур. Сначала проверить без него. Пять профилей описаны в [PROFILES_099](docs/PROFILES_099.md).
5. Выполнить [игровой список](PENDING_GAME_TESTS.md). Зафиксировать результаты, SHA, версии и доказательства в docs/QA_099.md. Для продолжения разработки сверить свежие dev, test и #83. После тестов использовать порядок из [DEVELOPMENT](docs/DEVELOPMENT.md). Не переносить в dev посторонние изменения test. Не закрывать #6 до полной приёмки.

## Зависимости и права

Версии, адреса и хеши сборки зафиксированы в [gradle/dependencies.json](gradle/dependencies.json). Официальные источники из этого списка включают [Forge 47.4.28](https://maven.minecraftforge.net/net/minecraftforge/forge/1.20.1-47.4.28/), [FTB Library 2001.2.7](https://maven.ftb.dev/releases/dev/ftb/mods/ftb-library-forge/2001.2.7/), [FTB Quests 2001.4.9](https://maven.ftb.dev/releases/dev/ftb/mods/ftb-quests-forge/2001.4.9/) и [FTB Teams 2001.3.0](https://maven.ftb.dev/releases/dev/ftb/mods/ftb-teams-forge/2001.3.0/).

Версии Modrinth — [MCA 7.7.3](https://modrinth.com/mod/1W98a849/version/jcaQPEz7), [Puffish Skills 0.19.2](https://modrinth.com/mod/hqQqvaa4/version/zfbPzmtb), [Iron’s Spellbooks 3.16.4](https://modrinth.com/mod/s4OWxYQQ/version/cBUZsds9), [Iron’s Lib 2.4.0](https://modrinth.com/mod/9nfaJPtX/version/GxKHQobH), [Patchouli 85](https://modrinth.com/mod/nU0bVIaL/version/94dtOLgZ), [Architectury 9.2.14](https://modrinth.com/mod/lhGA9TYQ/version/1MKTLiiG), [Curios 5.14.1](https://modrinth.com/mod/vvuO3ImH/version/IPQlZkz1), [GeckoLib 4.8.6](https://modrinth.com/mod/8BmcQJ2H/version/l8N3pwg6), [Player Animation Library 1.0.2-rc1](https://modrinth.com/mod/gedNE4y2/version/xe2EVE6q).

Файлы передаются для внутреннего QA. Сохраняются LICENSE, условия модулей и [ограничения сторонних материалов](docs/LICENSE_AUDIT.md). Полный профиль и права на его распространение пока не подтверждены.
