package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.lang.LCLang;
import dev.livingcities.registry.LCSounds;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.common.data.SoundDefinitionsProvider;

/** Generates {@code assets/livingcities/sounds.json}. Referenced .ogg files must exist in src/main/resources. */
public final class LCSoundDefinitionsProvider extends SoundDefinitionsProvider {
    public LCSoundDefinitionsProvider(PackOutput output, ExistingFileHelper helper) {
        super(output, LivingCities.MOD_ID, helper);
    }

    @Override
    public void registerSounds() {
        add(LCSounds.DIAGNOSTIC_BEEP, definition()
                .subtitle(LCLang.SUBTITLE_DIAGNOSTIC_BEEP)
                .with(sound(LivingCities.id("diagnostic_beep"))));
        for (var effect : LCSounds.effects()) {
            var definition = definition().subtitle(effect.subtitle());
            for (int take = 1; take <= effect.takes(); take++) {
                definition.with(sound(LivingCities.id(effect.event().getId().getPath() + "_" + take)));
            }
            add(effect.event(), definition);
        }
        add(LCSounds.CASH_REGISTER, definition()
                .subtitle(LCLang.SUBTITLE_CASH_REGISTER)
                .with(sound(LivingCities.id("cash_register"))));
    }
}
