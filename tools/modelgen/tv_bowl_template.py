"""Place both TV finishes and the fruit bowl on full-height supports."""
from kitchen_template import OUTPUT, write_template


def tv_bowl(put):
    put(0, 0, 0, "tv_stand_spruce")
    put(1, 0, 0, "kitchen_counter_oak")
    put(2, 0, 0, "tv_stand_spruce")
    put(0, 1, 0, "tv_steel", lit="false")
    put(1, 1, 0, "fruit_bowl")
    put(2, 1, 0, "tv_black", lit="true")


if __name__ == "__main__":
    count = write_template(OUTPUT.with_name("tv_bowl.nbt"), (3, 2, 1), tv_bowl)
    assert count == 6
