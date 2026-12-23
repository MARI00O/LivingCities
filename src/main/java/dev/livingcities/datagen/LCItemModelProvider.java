package dev.livingcities.datagen;

import dev.livingcities.LivingCities;
import dev.livingcities.registry.LCItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Item models for non-block items. */
public final class LCItemModelProvider extends ItemModelProvider {
    public LCItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, LivingCities.MOD_ID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        basicItem(LCItems.DIAGNOSTIC_CARD.get());
        LCItems.allCurrency().values().forEach(item -> basicItem(item.get()));
        basicItem(LCItems.HOTEL_CARD.get());
        basicItem(LCItems.DEBIT_CARD.get());
        basicItem(LCItems.BANDAGE.get());
        basicItem(LCItems.FIRST_AID_KIT.get());
        basicItem(LCItems.CROISSANT.get());
        basicItem(LCItems.GLAZED_DONUT.get());
        basicItem(LCItems.TAKEAWAY_COFFEE.get());
        basicItem(LCItems.CITIZEN_MARKER.get());
        basicItem(LCItems.QUEST_PARCEL.get());
        basicItem(LCItems.HOUSE_KEY.get());
        basicItem(LCItems.ENGAGEMENT_RING.get());
        // Stage 11: phones (a case adds a tinted rim below the phone), cases
        for (var phone : LCItems.smartphones()) {
            String name = phone.getId().getPath();
            var cased = withExistingParent(name + "_cased", mcLoc("item/generated"))
                    .texture("layer0", modLoc("item/phone_case_overlay"))
                    .texture("layer1", modLoc("item/" + name));
            withExistingParent(name, mcLoc("item/generated"))
                    .texture("layer0", modLoc("item/" + name))
                    .override().predicate(LivingCities.id("case"), 1.0F).model(cased).end();
        }
        dev.livingcities.furniture.Garment.STYLES.forEach(style -> basicItem(style.item()));
        LCItems.phoneCases().forEach(item -> basicItem(item.get()));
        withExistingParent(LCItems.CITIZEN_SPAWN_EGG.getId().getPath(), mcLoc("item/template_spawn_egg"));
    }
}
