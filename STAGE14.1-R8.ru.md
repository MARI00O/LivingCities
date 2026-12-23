# Living Cities 14.1 R8 · Кофемашина

Minecraft Java 1.21.1, NeoForge 21.1.255, JDK 21.

Кофемашина получила панель с манометром, поддон, паровую трубку и фарфоровую чашку с ручкой. На пенке видно сердечко. Зёрна нарисованы на непрозрачной текстуре бункера, чтобы исключить пересечение со стеклом. Стрелка и индикаторы декоративные. Габариты, повороты, три расцветки и получение эффекта кофе по ПКМ сохранены. Уже поставленные блоки обновятся при загрузке ресурсов.

После резервного копирования мира закройте игру и замените старый JAR Living Cities в папке mods на `livingcities-0.14.1-r8.jar`. Для запуска из IntelliJ IDEA откройте каталог LivingCities с build.gradle, выберите Gradle JVM 21 и выполните `.\gradlew.bat runClient`. Дополнительный JAR для запуска проекта не нужен.

В мире с командами получите все три варианта, поставьте на столешницу и проверьте действие правой кнопкой.

```mcfunction
/give @s livingcities:coffee_machine_white
/give @s livingcities:coffee_machine_black
/give @s livingcities:coffee_machine_steel
```

В папке tools/furnigen модель задана функцией coffee_machine в stage13_models.py, четыре текстуры — функциями espresso_* в furniture_textures.py. Для экспорта файлов Blockbench выполните `python tools/artcheck/blockbench.py out/blockbench`. В ZIP Studio также есть сцена Blender и текстуры.

Сборка Gradle прошла. Проверены ссылки на текстуры, UV, размеры и повороты модели. Сравнение выполнено в Blender. Клиент Minecraft и приложение Blockbench для этой проверки не запускались.
