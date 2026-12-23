"""Write the optional /place template livingcities:bus_shelter preview (Java 1.21.1)."""
import gzip
from pathlib import Path
from struct import pack

OUTPUT = Path(__file__).resolve().parents[2] / "src/main/resources/data/livingcities/structure/bus_shelter.nbt"


def string(value):
    data = value.encode("ascii")
    return pack(">H", len(data)) + data


def tag(kind, name, data):
    return bytes([kind]) + string(name) + data


def sequence(name, kind, entries):
    return tag(9, name, pack(">Bi", kind, len(entries)) + b"".join(entries))


def vector(name, *values):
    return sequence(name, 3, [pack(">i", v) for v in values])


def main():
    # Coordinates start at the curb. Omit air, supports below grade and unrelated street furniture.
    palette, blocks = [], []

    def put(x, y, z, key, facing="north"):
        props = tag(8, "facing", string(facing)) + b"\0"
        state = tag(8, "Name", string("livingcities:" + key)) + tag(10, "Properties", props) + b"\0"
        if state not in palette:
            palette.append(state)
        blocks.append(vector("pos", x, y, z) + tag(3, "state", pack(">i", palette.index(state))) + b"\0")

    for x in range(5):
        edge = x in (0, 4)
        put(x, 0, 1, "shelter_end" if edge else "city_bench")
        put(x, 1, 1, "shelter_timetable" if x == 4 else "shelter_end" if edge else "shelter_window")
        put(x, 2, 1, "shelter_roof", "south")
        put(x, 2, 0, "shelter_roof")
    put(5, 0, 1, "bus_stop_sign", "south")
    root = tag(3, "DataVersion", pack(">i", 3955)) + vector("size", 6, 3, 2)
    root += sequence("palette", 10, palette) + sequence("blocks", 10, blocks) + sequence("entities", 10, [])
    OUTPUT.parent.mkdir(parents=True, exist_ok=True)
    OUTPUT.write_bytes(gzip.compress(tag(10, "", root + b"\0"), mtime=0))


if __name__ == "__main__":
    main()
