# Living Cities · Проверка моделей

Файлов состояний блоков — 755, моделей блоков и предметов — 2126. Моделей со своей геометрией — 564, элементов — 9685, граней — 47655.

Ошибок в ресурсах и внутренних ссылках — **0**. Проверены родители, варианты, подмены предметов, переменные текстур и наличие PNG. Слоты родительских шаблонов проверяются с учётом расцветок дочерних моделей. Стандартные шаблоны Minecraft проверяются по именам и известным слотам. Скины и интерфейсы могут использоваться напрямую кодом.

## Участки для осмотра

Если ширина или высота UV равна нулю, грань растягивает одну линию текстуры. Выход за пределы 0–16 может захватить соседние пиксели атласа. Совпадение поверхностей может вызвать мерцание, но часть таких граней скрыта внутри объекта или использует одинаковый рисунок. Видимость и мерцание следует проверять в игре.

Геометрия считается один раз, без повторов по расцветкам. Нумерация элементов начинается с 1. При сравнении плоскостей пропущено повёрнутых элементов — 89.

### UV за пределами текстуры

Случаев — **0**. Моделей — **0**.


### Нулевая ширина или высота UV

Случаев — **0**. Моделей — **0**.


### Пары пересекающихся граней в одной плоскости

Случаев — **93**. Моделей — **29**.

| Модель | Число | Пример |
|---|---:|---|
| `block/furniture/dumbbell_rack` | 8 | 1 и 2 · down |
| `block/furniture/treadmill` | 8 | 3 и 5 · up |
| `block/furniture/shoe_rack` | 7 | 4 и 6 · south |
| `block/furniture/tall_bookcase_item` | 6 | 11 и 12 · south |
| `block/furniture/tall_bookcase_upper` | 6 | 1 и 4 · up |
| `block/furniture/aquarium` | 4 | 3 и 4 · north |
| `block/furniture/aquarium_on` | 4 | 3 и 4 · north |
| `block/furniture/crate` | 4 | 1 и 3 · down |
| `block/furniture/doghouse` | 4 | 8 и 9 · up |
| `block/furniture/game_console` | 4 | 3 и 4 · down |
| `block/furniture/picnic_table_item` | 4 | 4 и 5 · west |
| `block/furniture/planter` | 4 | 1 и 5 · down |
| `block/furniture/chandelier` | 3 | 1 и 2 · up |
| `block/furniture/chandelier_on` | 3 | 1 и 2 · up |
| `block/furniture/coat_rack` | 3 | 7 и 8 · down |
| `block/furniture/bicycle` | 2 | 3 и 5 · west |
| `block/furniture/picnic_table_foot` | 2 | 4 и 5 · west |
| `block/furniture/picnic_table_head` | 2 | 4 и 5 · west |
| `block/furniture/radio` | 2 | 1 и 5 · down |
| `block/furniture/radio_on` | 2 | 1 и 5 · down |
| `block/furniture/rocking_chair` | 2 | 8 и 14 · down |
| `block/furniture/round_table` | 2 | 4 и 5 · down |
| `block/furniture/exercise_bike` | 1 | 3 и 5 · down |
| `block/furniture/garden_lamp` | 1 | 2 и 3 · up |
| `block/furniture/garden_lamp_on` | 1 | 2 и 3 · up |
| `block/furniture/grandfather_clock_item` | 1 | 4 и 5 · south |
| `block/furniture/grandfather_clock_lower` | 1 | 4 и 5 · south |
| `block/furniture/guitar_stand` | 1 | 2 и 3 · south |
| `block/furniture/workbench` | 1 | 12 и 13 · down |
