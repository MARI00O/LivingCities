# Living Cities 14.1 R9 · Электрочайник

Minecraft Java 1.21.1, NeoForge 21.1.255, JDK 21.

В R9 входят [кофемашина R8](STAGE14.1-R8.ru.md) и обновлённый чайник. У чайника теперь есть ручка с двумя креплениями, металлический носик с тёмным отверстием, крышка с латунным ободом, выключатель и двухсторонняя шкала воды. Уровень воды и индикатор декоративные. Сохранились действие по ПКМ, габариты, повороты и три расцветки. Уже установленные чайники обновятся автоматически.

Закройте игру и замените старый JAR Living Cities в папке mods на `livingcities-0.14.1-r9.jar`. Для запуска из IntelliJ IDEA откройте папку LivingCities с файлом build.gradle, выберите Gradle JVM 21 и выполните `.\gradlew.bat runClient`. В проект разработки добавлять JAR не нужно.

В мире с командами можно получить комплект для кухни.

```mcfunction
/give @s livingcities:kettle_red
/give @s livingcities:kettle_white
/give @s livingcities:kettle_steel
/give @s livingcities:coffee_machine_steel
```

Модель задаётся в `tools/furnigen/stage13_models.py` функцией kettle, текстуры — в `tools/furnigen/furniture_textures.py` функциями kettle_gauge и kettle_spout. Команда `python tools/artcheck/blockbench.py out/blockbench` создаёт проекты Blockbench. ZIP Studio содержит исходники чайника и кофемашины для Blender и Blockbench.

Сборка Gradle прошла. Проверены повороты, размеры, текстуры и геометрия. Изображения получены в Blender. Клиент Minecraft и приложение Blockbench для этой проверки не запускались.
