# Living Cities 0.14.1-r5 · Отличия от 0.14.1-r4

Добавлены секции остановки и шаблон для осмотра. Изменены генерация улиц, проверка посадки, модели фонаря, бака и гидранта. Обновлены 7 PNG, добавлены 6 PNG.

## Добавлено (43)

- `CHANGES-stage14.1-R5.ru.md`
- `STAGE14.1-R5.ru.md`
- `src/gameTest/java/dev/livingcities/city/gen/ShelterTests.java`
- `src/generated/resources/assets/livingcities/blockstates/shelter_end.json`
- `src/generated/resources/assets/livingcities/blockstates/shelter_roof.json`
- `src/generated/resources/assets/livingcities/blockstates/shelter_timetable.json`
- `src/generated/resources/assets/livingcities/blockstates/shelter_window.json`
- `src/generated/resources/assets/livingcities/models/block/trash_bin_amber.json`
- `src/generated/resources/assets/livingcities/models/block/trash_bin_blue.json`
- `src/generated/resources/assets/livingcities/models/block/trash_bin_empty_amber.json`
- `src/generated/resources/assets/livingcities/models/block/trash_bin_empty_blue.json`
- `src/generated/resources/assets/livingcities/models/block/trash_bin_half_amber.json`
- `src/generated/resources/assets/livingcities/models/block/trash_bin_half_blue.json`
- `src/generated/resources/assets/livingcities/models/item/shelter_end.json`
- `src/generated/resources/assets/livingcities/models/item/shelter_roof.json`
- `src/generated/resources/assets/livingcities/models/item/shelter_timetable.json`
- `src/generated/resources/assets/livingcities/models/item/shelter_window.json`
- `src/generated/resources/data/livingcities/advancement/recipes/decorations/shelter_end.json`
- `src/generated/resources/data/livingcities/advancement/recipes/decorations/shelter_roof.json`
- `src/generated/resources/data/livingcities/advancement/recipes/decorations/shelter_timetable.json`
- `src/generated/resources/data/livingcities/advancement/recipes/decorations/shelter_window.json`
- `src/generated/resources/data/livingcities/loot_table/blocks/shelter_end.json`
- `src/generated/resources/data/livingcities/loot_table/blocks/shelter_roof.json`
- `src/generated/resources/data/livingcities/loot_table/blocks/shelter_timetable.json`
- `src/generated/resources/data/livingcities/loot_table/blocks/shelter_window.json`
- `src/generated/resources/data/livingcities/recipe/shelter_end.json`
- `src/generated/resources/data/livingcities/recipe/shelter_roof.json`
- `src/generated/resources/data/livingcities/recipe/shelter_timetable.json`
- `src/generated/resources/data/livingcities/recipe/shelter_window.json`
- `src/main/resources/assets/livingcities/models/block/shelter_end.json`
- `src/main/resources/assets/livingcities/models/block/shelter_roof.json`
- `src/main/resources/assets/livingcities/models/block/shelter_timetable.json`
- `src/main/resources/assets/livingcities/models/block/shelter_window.json`
- `src/main/resources/assets/livingcities/textures/block/shelter_board.png`
- `src/main/resources/assets/livingcities/textures/block/shelter_frame.png`
- `src/main/resources/assets/livingcities/textures/block/shelter_glass.png`
- `src/main/resources/assets/livingcities/textures/block/shelter_roof.png`
- `src/main/resources/assets/livingcities/textures/block/trash_bin_side_amber.png`
- `src/main/resources/assets/livingcities/textures/block/trash_bin_side_blue.png`
- `src/main/resources/data/livingcities/structure/bus_shelter.nbt`
- `tools/modelgen/lamp_hydrant.py`
- `tools/modelgen/shelter.py`
- `tools/modelgen/shelter_template.py`

## Изменено (36)

- `CREDITS.md`
- `MODEL_AUDIT.ru.md`
- `PROJECT_CONTEXT.md`
- `README.md`
- `ROADMAP.md`
- `gradle.properties`
- `src/generated/resources/assets/livingcities/blockstates/trash_bin.json`
- `src/generated/resources/assets/livingcities/lang/en_us.json`
- `src/generated/resources/assets/livingcities/lang/ru_ru.json`
- `src/generated/resources/data/livingcities/tags/block/city_blocks.json`
- `src/generated/resources/data/minecraft/tags/block/mineable/pickaxe.json`
- `src/main/java/dev/livingcities/citizen/ai/CitizenPlaces.java`
- `src/main/java/dev/livingcities/city/gen/ModernStreets.java`
- `src/main/java/dev/livingcities/content/street/StreetFurnitureBlock.java`
- `src/main/java/dev/livingcities/datagen/LCBlockStateProvider.java`
- `src/main/java/dev/livingcities/datagen/LCRecipeProvider.java`
- `src/main/java/dev/livingcities/datagen/LCTranslations.java`
- `src/main/java/dev/livingcities/registry/LCBlocks.java`
- `src/main/java/dev/livingcities/registry/LCItems.java`
- `src/main/resources/assets/livingcities/models/block/fire_hydrant.json`
- `src/main/resources/assets/livingcities/models/block/street_lamp.json`
- `src/main/resources/assets/livingcities/models/block/trash_bin.json`
- `src/main/resources/assets/livingcities/models/block/trash_bin_empty.json`
- `src/main/resources/assets/livingcities/models/block/trash_bin_half.json`
- `src/main/resources/assets/livingcities/textures/block/fire_hydrant.png`
- `src/main/resources/assets/livingcities/textures/block/street_lamp_bottom.png`
- `src/main/resources/assets/livingcities/textures/block/street_lamp_glass.png`
- `src/main/resources/assets/livingcities/textures/block/trash_bin_garbage.png`
- `src/main/resources/assets/livingcities/textures/block/trash_bin_inner.png`
- `src/main/resources/assets/livingcities/textures/block/trash_bin_metal.png`
- `src/main/resources/assets/livingcities/textures/block/trash_bin_side.png`
- `tools/artcheck/blockbench.py`
- `tools/artcheck/catalog.py`
- `tools/artcheck/catalog_template.html`
- `tools/modelgen/trash_bin_models.py`
- `tools/texgen/generate_textures.py`

## Удалено (0)

Нет.
