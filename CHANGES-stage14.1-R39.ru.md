# R39 · Улица и терминалы

[Инструкция](STAGE14.1-R39.ru.md) · Изменения относительно R38

Обновлены обе скамейки, гидрант, фонарь, опора, светофор, банкомат и три цвета торгового автомата. Добавлены звуки операций, посадки и материалов. Сохранены игровые идентификаторы, цены и длительность фаз светофора. Отдельный ExtraSkins для R39 отличается от версии R38 только метаданными.

## Добавлено

- `CHANGES-stage14.1-R39.ru.md`
- `STAGE14.1-R39.ru.md`
- `src/main/resources/assets/livingcities/sounds/atm_cash_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_cash_2.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_deposit_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_deposit_2.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_done_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_error_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_key_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_key_2.ogg`
- `src/main/resources/assets/livingcities/sounds/bench_flex_1.ogg`
- `src/main/resources/assets/livingcities/sounds/bench_flex_2.ogg`
- `src/main/resources/assets/livingcities/sounds/bench_flex_3.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_lift_1.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_lift_2.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_set_1.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_set_2.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_tap_1.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_tap_2.ogg`
- `src/main/resources/assets/livingcities/sounds/cast_tap_3.ogg`
- `src/main/resources/assets/livingcities/sounds/post_fix_1.ogg`
- `src/main/resources/assets/livingcities/sounds/post_fix_2.ogg`
- `src/main/resources/assets/livingcities/sounds/post_free_1.ogg`
- `src/main/resources/assets/livingcities/sounds/post_free_2.ogg`
- `src/main/resources/assets/livingcities/sounds/post_tap_1.ogg`
- `src/main/resources/assets/livingcities/sounds/post_tap_2.ogg`
- `src/main/resources/assets/livingcities/sounds/post_tap_3.ogg`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_atm.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_city_bench.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_fire_hydrant.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_lamp_post.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_park_bench.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_street_lamp.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_traffic_light.png`
- `src/main/resources/assets/livingcities/textures/block/furniture/st39_vending_machine.png`
- `tools/streets/generate.js`
- `tools/streets/surfaces.js`
- `tools/streets/terminals.js`

## Изменено

- `ART_STANDARD.ru.md`
- `CREDITS.md`
- `PROJECT_CONTEXT.md`
- `README.md`
- `ROADMAP.md`
- `gradle.properties`
- `src/generated/resources/assets/livingcities/lang/en_us.json`
- `src/generated/resources/assets/livingcities/lang/ru_ru.json`
- `src/generated/resources/assets/livingcities/sounds.json`
- `src/main/java/dev/livingcities/citizen/entity/SeatEntity.java`
- `src/main/java/dev/livingcities/client/screen/AtmScreen.java`
- `src/main/java/dev/livingcities/datagen/LCTranslations.java`
- `src/main/java/dev/livingcities/furniture/FurnitureSounds.java`
- `src/main/java/dev/livingcities/network/c2s/BankActionPayload.java`
- `src/main/java/dev/livingcities/registry/LCBlocks.java`
- `src/main/java/dev/livingcities/registry/LCSounds.java`
- `src/main/resources/assets/livingcities/models/block/city_bench.json`
- `src/main/resources/assets/livingcities/models/block/fire_hydrant.json`
- `src/main/resources/assets/livingcities/models/block/furniture/atm_item.json`
- `src/main/resources/assets/livingcities/models/block/furniture/atm_lower.json`
- `src/main/resources/assets/livingcities/models/block/furniture/atm_upper.json`
- `src/main/resources/assets/livingcities/models/block/furniture/vending_machine_item.json`
- `src/main/resources/assets/livingcities/models/block/furniture/vending_machine_lower.json`
- `src/main/resources/assets/livingcities/models/block/furniture/vending_machine_upper.json`
- `src/main/resources/assets/livingcities/models/block/lamp_post.json`
- `src/main/resources/assets/livingcities/models/block/park_bench.json`
- `src/main/resources/assets/livingcities/models/block/street_lamp.json`
- `src/main/resources/assets/livingcities/models/block/traffic_light.json`
- `src/main/resources/assets/livingcities/sounds/atm_prompt_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_read_1.ogg`
- `src/main/resources/assets/livingcities/sounds/atm_read_2.ogg`
- `src/main/resources/assets/livingcities/sounds/hydrant_test_1.ogg`
- `src/main/resources/assets/livingcities/sounds/hydrant_test_2.ogg`
- `src/main/resources/assets/livingcities/sounds/vending_drop_1.ogg`
- `src/main/resources/assets/livingcities/sounds/vending_drop_2.ogg`
- `src/main/resources/assets/livingcities/textures/block/traffic_light_green.png`
- `src/main/resources/assets/livingcities/textures/block/traffic_light_red.png`
- `src/main/resources/assets/livingcities/textures/block/traffic_light_yellow.png`
- `tools/atelier/geometry.js`
- `tools/furnigen/generate_furniture.py`
- `tools/soundgen/foley.py`

## Удалено

Файлы не удалялись.
