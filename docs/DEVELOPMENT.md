# Руководство разработчика

## Сборка 0.9.8

Начните с [инструкции](BUILD_REPORT.md). Для сборки JDK 17 обязателен. [QA](QA_098.md) отделяет результаты стенда от игровых проверок. Для локального ИИ скопируйте config/chronicles-dialogue.properties.example в приватный профиль. Ключи и пути оставьте вне репозитория.

## Проверка модели поселений

Для запуска достаточно JDK 17 или новее. В корне репозитория:

```bash
mkdir -p build/village-tests
javac -encoding UTF-8 -d build/village-tests src/main/java/chronicles/civilizations/Village.java src/test/java/chronicles/civilizations/VillageTest.java
java -ea -cp build/village-tests chronicles.civilizations.VillageTest
```

Обязательно используйте `-ea`: без включённых Java assertions тест намеренно завершается с ошибкой. Эта проверка не тестирует Minecraft API, сериализацию SavedData, чанки, сетевую синхронизацию или интеграцию с модами.

GitHub Actions запускает эту проверку для PR в test и dev и после обновлений dev.

## Тестирование SSE-ответов локальной модели

Парсер потока `SseDataReader` можно проверить без Forge. Он поддерживает разделение событий пустой строкой, несколько `data:` в событии, CRLF, ограничение размера и отмену запроса.

```bash
mkdir -p build/sse-tests
javac -encoding UTF-8 -d build/sse-tests src/main/java/chronicles/expansion/SseDataReader.java src/test/java/chronicles/expansion/SseDataReaderTest.java
java -cp build/sse-tests chronicles.expansion.SseDataReaderTest
```

Это проверяет обработку фреймов SSE, **но не** соединение с llama.cpp или игровой интерфейс.

## Порядок работы

Готовьте тематические ветки от dev. Сначала нужен PR в test, успешный CI и проверка итогового дерева. Открывайте второй PR из той же проверенной ветки в dev. Не переносите посторонние изменения из общей test. Ветка main остаётся под контролем владельца. Указывайте авторство только для реального совместного вклада.

Открытые проверки отражены в [Issue #6](https://github.com/davitayvazyan2807/CHRONICLES-The-Forgotten-Kingdom/issues/6).
