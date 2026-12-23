"""Audit LivingCities' Java models without a Minecraft installation.

Run from the project root:
    python tools/artcheck/audit_models.py --json modelreport.json --markdown models.md

Code 1 means a broken asset link or definition. Geometry warnings are for review.
The model index uses resource ids without the livingcities: namespace. The name
of each texture maps to its block and item models, including inherited uses.
"""
import argparse
import json
from collections import Counter, defaultdict
from itertools import combinations
from pathlib import Path


NAMESPACE = "livingcities:"
# Built-in models used by this project. Vanilla files are not bundled in the project.
TEMPLATES = {
    "block/block": (),
    "block/cube_all": ("all",),
    "block/cube_bottom_top": ("bottom", "top", "side"),
    "block/carpet": ("wool",),
    "block/orientable": ("top", "front", "side"),
    "item/generated": ("layer0",),
    "item/template_spawn_egg": (),
}
PLANES = {"east": (0, "to"), "west": (0, "from"), "up": (1, "to"),
          "down": (1, "from"), "north": (2, "from"), "south": (2, "to")}


def automatic_uv(side, start, end):
    x, y, z = start
    X, Y, Z = end
    return {
        "down": [x, 16-Z, X, 16-z], "up": [x, z, X, Z],
        "north": [16-X, 16-Y, 16-x, 16-y], "south": [x, 16-Y, X, 16-y],
        "east": [16-Z, 16-Y, 16-z, 16-y], "west": [z, 16-Y, Z, 16-y],
    }[side]


def inspect_geometry(name, elements, report):
    # Compare only parallel faces with the same normal, never ordinary shared
    # opposing faces on adjoining boxes. Do not compare rotated boxes by AABB.
    planes = defaultdict(list)
    stats = report["counts"]
    stats["elements"] += len(elements)
    for i, element in enumerate(elements, 1):
        start, end = element["from"], element["to"]
        if any(a > b or a < -16 or b > 32 for a, b in zip(start, end)):
            report["errors"].append(f"{name} #{i}: invalid box {start}..{end}")
        rotated = element.get("rotation", {}).get("angle", 0) != 0
        stats["rotated_elements"] += int(rotated)
        for side, face in element["faces"].items():
            stats["faces"] += 1
            axis, edge = PLANES[side]
            uv = face.get("uv", automatic_uv(side, start, end))
            entry = dict(model=name, element=i, side=side, texture=face["texture"], uv=uv)
            if min(uv) < 0 or max(uv) > 16:
                report["uv_out_of_range"].append(entry)
            if uv[0] == uv[2] or uv[1] == uv[3]:
                report["uv_collapsed"].append(entry)
            if not rotated:
                planes[side, element[edge][axis]].append((i, element, face["texture"]))

    for (side, plane), faces in planes.items():
        axis = PLANES[side][0]
        for (i, a, first), (j, b, second) in combinations(faces, 2):
            w, h = [min(a["to"][n], b["to"][n]) - max(a["from"][n], b["from"][n])
                    for n in range(3) if n != axis]
            if min(w, h) > 1e-6:
                report["coplanar"].append(dict(model=name, elements=[i, j], side=side, plane=plane,
                                               area=round(w*h, 4), textures=[first, second]))


def model_refs(node):
    if isinstance(node, dict):
        if "model" in node:
            yield node["model"]
        for child in node.values():
            yield from model_refs(child)
    elif isinstance(node, list):
        for child in node:
            yield from model_refs(child)


def audit(root):
    report = dict(counts=Counter(), errors=[], external=[], uv_collapsed=[],
                  uv_out_of_range=[], coplanar=[], texture_models={})
    errors = report["errors"]
    stats = report["counts"]
    assets = {"models": {}, "blockstates": {}, "textures": {}}
    for source in ("main", "generated"):
        for kind, entries in assets.items():
            folder = root / "src" / source / "resources/assets/livingcities" / kind
            for path in sorted(folder.rglob("*.png" if kind == "textures" else "*.json")):
                key = path.relative_to(folder).with_suffix("").as_posix()
                if key in entries:
                    errors.append(f"{kind}/{key}: duplicate resource")
                try:
                    entries[key] = path if kind == "textures" else json.loads(path.read_bytes())
                except ValueError as exc:
                    errors.append(f"{path}: {exc}")
    models, states = assets["models"], assets["blockstates"]
    report["lineage"] = {}
    uses = {name: set() for name in assets["textures"]}
    stats.update({key: len(entries) for key, entries in assets.items()})
    for key in assets:
        if not stats[key]:
            errors.append(f"No {key} under {root}/src")

    def reference(owner, ref):
        if ref.startswith(NAMESPACE):
            if ref[len(NAMESPACE):] not in models:
                errors.append(f"{owner}: missing model {ref}")
        elif ref.removeprefix("minecraft:") not in TEMPLATES:
            report["external"].append(ref)

    # A parent can deliberately leave a slot open for its children. Only check
    # required slots against the effective palette of each instantiable model.
    targets = {NAMESPACE + name for name in models if name.startswith("item/")}
    parents = {model.get("parent") for model in models.values()}
    for model in models.values():
        targets.update(model_refs(model.get("overrides", [])))
    for key, state in states.items():
        refs = list(model_refs(state))
        targets.update(refs)
        if not refs:
            errors.append(f"blockstates/{key}: no model")
        for ref in refs:
            reference("blockstates/" + key, ref)
        stats["state_references"] += len(refs)

    for name, model in models.items():
        if "elements" in model:
            stats["geometry_models"] += 1
            inspect_geometry(name, model["elements"], report)
        for ref in model_refs(model.get("overrides", [])):
            reference(name, ref)
            stats["overrides"] += 1
        current, stack = name, {}
        template = ""
        while current in models:
            if current in stack:
                errors.append(f"{name}: circular parent {current}")
                break
            stack[current] = models[current]
            parent = models[current].get("parent")
            if not parent:
                break
            reference(current, parent)
            if not parent.startswith(NAMESPACE):
                template = parent.removeprefix("minecraft:")
                break
            current = parent[len(NAMESPACE):]
        palette = {}
        elements = []
        for layer in reversed(stack.values()):
            palette.update(layer.get("textures", {}))
            elements = layer.get("elements", elements)
        if NAMESPACE + name in parents and NAMESPACE + name not in targets:
            stats["parent_only"] += 1
            continue
        report["lineage"][name] = list(stack)
        slots = {"#" + slot for slot in palette}
        slots.update("#" + slot for slot in TEMPLATES.get(template, ()))
        slots.update(face["texture"] for e in elements for face in e["faces"].values())
        for slot in sorted(slots):
            value, seen = slot, set()
            while value.startswith("#") and value[1:] in palette and value not in seen:
                seen.add(value)
                value = palette[value[1:]]
            if value.startswith("#"):
                errors.append(f"{name}: unresolved texture slot {slot} -> {value}")
            elif value.startswith(NAMESPACE):
                image = value[len(NAMESPACE):]
                if image in uses:
                    uses[image].add(name)
                else:
                    errors.append(f"{name}: missing texture {image}")
            else:
                report["external"].append(value)

    report["texture_models"] = {key: sorted(items) for key, items in sorted(uses.items())}
    report["external"] = sorted(set(report["external"]))
    report["errors"] = sorted(set(errors))
    for key in ("errors", "uv_collapsed", "uv_out_of_range", "coplanar"):
        stats[key] = len(report[key])
    return report


def markdown(report):
    c = report["counts"]
    lines = ["# Living Cities · Проверка моделей", "",
             f"Файлов состояний блоков — {c['blockstates']}, моделей блоков и предметов — {c['models']}. "
             f"Моделей со своей геометрией — {c['geometry_models']}, элементов — {c['elements']}, граней — {c['faces']}.",
             "", f"Ошибок в ресурсах и внутренних ссылках — **{c['errors']}**. "
             "Проверены родители, варианты, подмены предметов, переменные текстур и наличие PNG. "
             "Слоты родительских шаблонов проверяются с учётом расцветок дочерних моделей. "
             "Стандартные шаблоны Minecraft проверяются по именам и известным слотам. "
             "Скины и интерфейсы могут использоваться напрямую кодом.", ""]
    for error in report["errors"]:
        if ": unresolved texture slot " in error:
            model, link = error.split(": unresolved texture slot ", 1)
            lines += [f"- В модели `{model}` отсутствует значение для ссылки `{link}`."]
        else:
            lines += ["- " + error]
    if report["errors"]:
        lines += [""]
    if report["external"]:
        lines += ["Дополнительные внешние ссылки не проверялись.", *report["external"]]
    lines += ["## Участки для осмотра", "",
              "Если ширина или высота UV равна нулю, грань растягивает одну линию текстуры. "
              "Выход за пределы 0–16 может захватить соседние пиксели атласа. "
              "Совпадение поверхностей может вызвать мерцание, но часть таких граней скрыта внутри объекта "
              "или использует одинаковый рисунок. Видимость и мерцание следует проверять в игре.", "",
              f"Геометрия считается один раз, без повторов по расцветкам. Нумерация элементов начинается с 1. "
              f"При сравнении плоскостей пропущено повёрнутых элементов — {c['rotated_elements']}.", ""]
    for key, title in (("uv_out_of_range", "UV за пределами текстуры"),
                       ("uv_collapsed", "Нулевая ширина или высота UV"),
                       ("coplanar", "Пары пересекающихся граней в одной плоскости")):
        rows = report[key]
        grouped = Counter(row["model"] for row in rows)
        lines += [f"### {title}", "", f"Случаев — **{len(rows)}**. Моделей — **{len(grouped)}**.", ""]
        if rows:
            lines += ["| Модель | Число | Пример |", "|---|---:|---|"]
        for k, count in grouped.most_common():
            examples = [row for row in rows if row["model"] == k]
            if key == "coplanar":
                row = max(examples, key=lambda x: x["area"])
                example = f"{row['elements'][0]} и {row['elements'][1]} · {row['side']}"
            else:
                row = examples[0]
                example = f"{row['element']} · {row['side']} · {row['uv']}"
            lines += [f"| `{k}` | {count} | {example} |"]
        lines += [""]
    return "\n".join(lines)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root", type=Path, default=Path(__file__).resolve().parents[2])
    parser.add_argument("--json", type=Path)
    parser.add_argument("--markdown", type=Path)
    args = parser.parse_args()
    result = audit(args.root)
    if args.json:
        args.json.write_text(json.dumps(result, ensure_ascii=False, indent=2), encoding="utf-8")
    if args.markdown:
        args.markdown.write_text(markdown(result), encoding="utf-8")
    print(dict(result["counts"]))
    raise SystemExit(1 if result["errors"] else 0)
