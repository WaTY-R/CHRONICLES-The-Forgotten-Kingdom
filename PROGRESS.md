# CHRONICLES · журнал интеграции

## 0.9.0 · 16.12.2026

- Базовая версия dev после PR #5. Для новых изменений используется [изолированное тестирование](docs/INTEGRATION.md).
- Добавлен пример локальных настроек без секретов для #6. Полная воспроизводимость Forge и проверка выделенного сервера остаются открытыми.
- [Концепция 2.0](ROADMAP_2.0.md) вынесена отдельно. В эту итерацию входят изменения первой части.

## Результаты 0.9.0 QA

Контрольная версия без официального релиза. Все рабочие ветки прошли через test и отдельные PR в dev. См. #6 и [условия кампании](docs/SEVEN_SEALS.md).

| Изменение | Ветка | Коммит | PR test | PR dev |
|---|---|---|---|---|
| Правила и пример настроек | feature/090-integration-guide | 09fe3b5 | [#7](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/7) | [#8](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/8) |
| Границы, фракции и производство | feature/090-settlement-regions | fda3b54 | [#9](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/9) | [#15](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/15) |
| Музыка областей | feature/090-border-music | 8f9c909 | [#10](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/10) | [#12](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/12) |
| Профиль JVM | fix/090-qa-threads | 6e118a3 | [#13](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/13) | [#14](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/14) |
| Семь печатей, FTB и личный журнал | feature/090-seven-seals | 15416aa | [#11](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/11) | [#16](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/pull/16) |

### Локальная проверка

- Java 17, Minecraft 1.20.1 и Forge 47.4.28. Из test повторно собраны 34 класса поселений и 38 классов расширения. Байт-код совпал с игровыми JAR. Использован локальный кэш SRG. В Actions выполняются только VillageTest и SseDataReaderTest.
- ProvinceTest проверил 6561 клетку и границы при отрицательных координатах. Shift090 проверил 6336 сочетаний. Также прошли VillageTest, RealmTest, HousingTest, Oath090, SseDataReaderTest. Восемь звуковых дорожек прошли декодирование и контроль пиков.
- В отдельном мире с уже существующими поселениями, в мирном выживании, при выключенных командах открылись область, первые две главы и торговое поручение. FTB загрузил все 16 новых заданий. Отмечено 2 выполненных. Журнал показал границы, фракцию и задания, зависящие от состояния склада и торгового партнёра.
- Из трёх запусков два завершились входом в игру и штатным выходом. Второй завершился ошибкой создания нативного потока при старте JEI. Повтор с ActiveProcessorCount=6 прошёл. Причина исчерпания системных ресурсов остаётся открытой. В трёх записях NBT совпали область, UUID поселения, путь шахтёра и обе печати без дубликатов.
- Локальный архив QA прошёл проверку CRC, 182 JAR. В репозиторий не загружались бинарники и личные данные.

### SHA-256 локальных результатов
- chronicles-civilizations-0.9.0.jar  9a620876878203d8727af854d79e957c00950f94ada4214baf9c8cd7e5424da4
- chronicles-expansion-0.9.0.jar  65f950ffb4e0d616fa7c9e4127d5b313e606de25f6bd2f9e9d46019636939c60
- Chronicles-UI-0.9.0.zip  6088167b3bf3fe9ea649e3e32a0c9972bab851cfc6e18811976f8d48bdd056ac

Следующий сценарий — добыть железо и сдать его на склад по заданию, проверить однократную награду и перейти к руинам. Открыты остальные главы, боссы, метки атласа, полный цикл семей MCA и торговли, поведение двух клиентов и локальной модели. Для #6 остаются чистая сборка Gradle и выделенный сервер. Сверка контрольных сумм проведена в текущей среде и не подтверждает воспроизводимость с нуля.

## 0.9.5 · Готическое возрождение
После PR #23 и #24 содержимое dev совпало с test. Контролируемая проверка семи глав с Союзом дорог завершена на 7/7, FTB 11/16. Остальные развязки требуют игрового теста. Схема проверки в docs/GITHUB_095.md. Визуальный слой resources/ui095 накладывается поверх локального Chronicles UI 0.9.0. Для сборки интерфейса добавить SliderSkin в список клиентских mixin. #6 остаётся открытым.
