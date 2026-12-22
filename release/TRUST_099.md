# Проверка происхождения FATAL UNKNOWN

Официальный API https://api.modrinth.com/v2/version/o3iXCBa8 и страница https://modrinth.com/mod/fantasy-furniture/version/9.0.0 подтверждают Fantasy Furniture 9.0.0 для 1.20–1.20.1, Forge и NeoForge. Дополнительный источник https://www.curseforge.com/minecraft/mc-mods/fantasys-furniture/files/4702176/additional-files .

Локальный SHA-512 совпал с официальным значением
8768e1ed7c06a09fd4df3f16a8be7680f19c632240ccc3662df9e42572035a3e5957327e77f88c987f2fb6a284f1e2c8b8b6ad1f23e46be36e0adda60bbe2791 .

В проверенный JAR встроен ApexCore 10.0.0, а в него Commonality 7.0.0. Контрольные суммы каждого вложенного файла сохранены в trust-proof.json. Проверка родительского файла удостоверяет совпадение этих байтов с опубликованным пакетом. Новые бинарники не устанавливались.

В Commonality находится xyz.apex.forge.commonality.trust.TrustManager. javap показывает открытие дополнительного потока Zone.Identifier и обработку IOException. В этой ветке код пишет fatal и сохраняет TrustState.UNKNOWN. На домашних JAR отсутствует этот поток. Сообщение не доказывает сбой TLS и не является доказательством вредоносности. Связанные три мода продолжают инициализацию.

Статус BLOCKED_EXTERNAL для устранения самого сообщения. Подтверждено происхождение пакета. Модели доверия, TLS, сертификаты, потоки происхождения файлов и журнальные фильтры не изменены. Исправление сообщения должно быть выполнено или разрешено поставщиком.
