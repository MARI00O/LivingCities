package dev.livingcities.client.phone;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/**
 * Phone sounds made of note block notes (Stage 11): five ringtones, the ringback tone of an outgoing call, the
 * message tone and the hang-up beeps. Played as UI sounds, so only the phone's owner hears them.
 */
public final class Ringtones {
    public static final int COUNT = 5;

    /** One note: tick inside the loop, instrument, note 0–24 (like a note block). */
    private record Note(int tick, Holder<SoundEvent> sound, int note) {
    }

    private record Tone(int length, Note... notes) {
    }

    private static final Tone[] RINGTONES = {
            // 0 Classic: the good old trill
            new Tone(40, n(0, SoundEvents.NOTE_BLOCK_BELL, 18), n(2, SoundEvents.NOTE_BLOCK_BELL, 14), n(4, SoundEvents.NOTE_BLOCK_BELL, 18),
                    n(6, SoundEvents.NOTE_BLOCK_BELL, 14), n(8, SoundEvents.NOTE_BLOCK_BELL, 18), n(10, SoundEvents.NOTE_BLOCK_BELL, 14)),
            // 1 Marimba
            new Tone(36, n(0, SoundEvents.NOTE_BLOCK_XYLOPHONE, 12), n(3, SoundEvents.NOTE_BLOCK_XYLOPHONE, 16), n(6, SoundEvents.NOTE_BLOCK_XYLOPHONE, 19),
                    n(9, SoundEvents.NOTE_BLOCK_XYLOPHONE, 24), n(12, SoundEvents.NOTE_BLOCK_XYLOPHONE, 19), n(15, SoundEvents.NOTE_BLOCK_XYLOPHONE, 16)),
            // 2 Chimes
            new Tone(40, n(0, SoundEvents.NOTE_BLOCK_CHIME, 19), n(4, SoundEvents.NOTE_BLOCK_CHIME, 15), n(8, SoundEvents.NOTE_BLOCK_CHIME, 17),
                    n(12, SoundEvents.NOTE_BLOCK_CHIME, 10), n(20, SoundEvents.NOTE_BLOCK_CHIME, 10), n(24, SoundEvents.NOTE_BLOCK_CHIME, 17),
                    n(28, SoundEvents.NOTE_BLOCK_CHIME, 19)),
            // 3 Retro
            new Tone(32, n(0, SoundEvents.NOTE_BLOCK_BIT, 12), n(2, SoundEvents.NOTE_BLOCK_BIT, 16), n(4, SoundEvents.NOTE_BLOCK_BIT, 19),
                    n(6, SoundEvents.NOTE_BLOCK_BIT, 24), n(10, SoundEvents.NOTE_BLOCK_BIT, 19), n(12, SoundEvents.NOTE_BLOCK_BIT, 24)),
            // 4 Guitar
            new Tone(44, n(0, SoundEvents.NOTE_BLOCK_GUITAR, 7), n(4, SoundEvents.NOTE_BLOCK_GUITAR, 11), n(8, SoundEvents.NOTE_BLOCK_GUITAR, 14),
                    n(12, SoundEvents.NOTE_BLOCK_GUITAR, 19), n(16, SoundEvents.NOTE_BLOCK_GUITAR, 14), n(20, SoundEvents.NOTE_BLOCK_GUITAR, 11)),
    };
    private static final Tone RINGBACK = new Tone(60, n(0, SoundEvents.NOTE_BLOCK_FLUTE, 6), n(3, SoundEvents.NOTE_BLOCK_FLUTE, 6),
            n(6, SoundEvents.NOTE_BLOCK_FLUTE, 6), n(9, SoundEvents.NOTE_BLOCK_FLUTE, 6), n(12, SoundEvents.NOTE_BLOCK_FLUTE, 6));

    private static Tone playing;
    private static int tick;
    private static float volume = 1.0F;
    private static int preview = -1;

    private Ringtones() {
    }

    private static Note n(int tick, Holder<SoundEvent> sound, int note) {
        return new Note(tick, sound, note);
    }

    public static void startRinging(int ringtone) {
        Tone tone = RINGTONES[Math.floorMod(ringtone, RINGTONES.length)];
        if (playing != tone) {
            playing = tone;
            tick = 0;
            volume = 1.0F;
            preview = -1;
        }
    }

    public static void startRingback() {
        if (playing != RINGBACK) {
            playing = RINGBACK;
            tick = 0;
            volume = 0.45F;
            preview = -1;
        }
    }

    /** Plays one loop of a ringtone (Settings). */
    public static void preview(int ringtone) {
        playing = RINGTONES[Math.floorMod(ringtone, RINGTONES.length)];
        tick = 0;
        volume = 0.8F;
        preview = playing.length();
    }

    public static void stop() {
        playing = null;
        preview = -1;
    }

    public static void tick() {
        if (playing == null) {
            return;
        }
        for (Note note : playing.notes()) {
            if (note.tick() == tick % playing.length()) {
                play(note.sound(), note.note(), volume);
            }
        }
        tick++;
        if (preview > 0 && tick >= preview) {
            stop();
        }
    }

    public static void messageTone() {
        play(SoundEvents.NOTE_BLOCK_CHIME, 18, 0.7F);
        Minecraft.getInstance().execute(() -> play(SoundEvents.NOTE_BLOCK_CHIME, 22, 0.7F));
    }

    public static void hangUpTone() {
        play(SoundEvents.NOTE_BLOCK_BIT, 6, 0.5F);
    }

    public static void click() {
        play(SoundEvents.NOTE_BLOCK_HAT, 12, 0.25F);
    }

    public static void shutter() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, 1.6F, 0.8F));
    }

    private static void play(Holder<SoundEvent> sound, int note, float volume) {
        float pitch = (float) Math.pow(2.0D, (note - 12) / 12.0D);
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound.value(), pitch, volume));
    }
}
