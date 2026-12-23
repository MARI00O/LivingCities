package dev.livingcities.registry;

import dev.livingcities.dialogue.DialogueSet;
import dev.livingcities.job.JobDefinition;
import dev.livingcities.quest.QuestDefinition;
import dev.livingcities.citizen.name.NamePool;
import dev.livingcities.LivingCities;
import dev.livingcities.shop.ShopDefinition;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.neoforged.neoforge.registries.DataPackRegistryEvent;

/**
 * Datapack registries. Their entries are loaded from {@code data/<namespace>/livingcities/<registry>/*.json}
 * and synchronized to clients, so screens can read definitions directly.
 */
public final class LCDatapackRegistries {
    /** Shop definitions: {@code data/<namespace>/livingcities/shop/<name>.json}. */
    public static final ResourceKey<Registry<ShopDefinition>> SHOP = ResourceKey.createRegistryKey(LivingCities.id("shop"));

    /** Citizen name pools: {@code data/<namespace>/livingcities/name_pool/<name>.json}. */
    public static final ResourceKey<Registry<NamePool>> NAME_POOL = ResourceKey.createRegistryKey(LivingCities.id("name_pool"));

    /** Dialogue lines with conditions: {@code data/<namespace>/livingcities/dialogue/<name>.json} (server only). */
    public static final ResourceKey<Registry<DialogueSet>> DIALOGUE = ResourceKey.createRegistryKey(LivingCities.id("dialogue"));

    /** Quest definitions: {@code data/<namespace>/livingcities/quest/<name>.json} (server only). */
    public static final ResourceKey<Registry<QuestDefinition>> QUEST = ResourceKey.createRegistryKey(LivingCities.id("quest"));

    /** Job definitions: {@code data/<namespace>/livingcities/job/<name>.json} (synchronized to clients). */
    public static final ResourceKey<Registry<JobDefinition>> JOB = ResourceKey.createRegistryKey(LivingCities.id("job"));

    private LCDatapackRegistries() {
    }

    public static void onNewRegistry(DataPackRegistryEvent.NewRegistry event) {
        event.dataPackRegistry(SHOP, ShopDefinition.CODEC, ShopDefinition.CODEC);
        event.dataPackRegistry(NAME_POOL, NamePool.CODEC, NamePool.CODEC);
        event.dataPackRegistry(DIALOGUE, DialogueSet.CODEC);
        event.dataPackRegistry(QUEST, QuestDefinition.CODEC);
        event.dataPackRegistry(JOB, JobDefinition.CODEC, JobDefinition.CODEC);
    }
}
