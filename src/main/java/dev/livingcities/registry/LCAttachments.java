package dev.livingcities.registry;

import dev.livingcities.LivingCities;
import dev.livingcities.economy.BankAccount;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

/** Data attachments. Player attachments are saved with the player and copied on death where noted. */
public final class LCAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, LivingCities.MOD_ID);

    /** The player's bank account (server-authoritative, synced via BankSyncPayload). */
    public static final Supplier<AttachmentType<BankAccount>> BANK_ACCOUNT = ATTACHMENTS.register("bank_account",
            () -> AttachmentType.builder(BankAccount::new).serialize(BankAccount.CODEC).copyOnDeath().build());

    private LCAttachments() {
    }
}
