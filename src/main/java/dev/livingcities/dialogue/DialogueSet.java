package dev.livingcities.dialogue;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.List;

/**
 * A datapack dialogue file: {@code data/<namespace>/livingcities/dialogue/<name>.json} with a list of
 * {@link DialogueEntry entries}. Any number of files may add lines to any context; a datapack can replace a
 * built-in file by using the same id.
 */
public record DialogueSet(List<DialogueEntry> entries) {
    public static final Codec<DialogueSet> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DialogueEntry.CODEC.listOf().fieldOf("entries").forGetter(DialogueSet::entries)
    ).apply(instance, DialogueSet::new));

    public DialogueSet {
        entries = List.copyOf(entries);
    }
}
