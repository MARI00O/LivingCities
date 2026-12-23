package dev.livingcities.network.c2s;

import dev.livingcities.LivingCities;
import dev.livingcities.economy.OperationResult;
import dev.livingcities.network.LCNetwork;
import dev.livingcities.network.PayloadChecks;
import dev.livingcities.network.s2c.FeedbackPayload;
import dev.livingcities.shop.ShopMenu;
import dev.livingcities.shop.ShopService;
import dev.livingcities.registry.LCSounds;
import net.minecraft.sounds.SoundSource;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Buy from or sell to the shop whose menu is open.
 *
 * @param offerIndex index of the offer in the shop definition
 * @param buy        {@code true} to buy, {@code false} to sell
 * @param quantity   number of offer units (clamped to 1..64 on the server)
 * @param useCard    pay/receive via the bank account instead of cash
 */
public record ShopTradePayload(int containerId, int offerIndex, boolean buy, int quantity, boolean useCard)
        implements CustomPacketPayload {
    public static final Type<ShopTradePayload> TYPE = new Type<>(LivingCities.id("shop_trade"));

    public static final StreamCodec<ByteBuf, ShopTradePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ShopTradePayload::containerId,
            ByteBufCodecs.VAR_INT, ShopTradePayload::offerIndex,
            ByteBufCodecs.BOOL, ShopTradePayload::buy,
            ByteBufCodecs.VAR_INT, ShopTradePayload::quantity,
            ByteBufCodecs.BOOL, ShopTradePayload::useCard,
            ShopTradePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ShopTradePayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.containerMenu instanceof ShopMenu menu) || menu.containerId != payload.containerId()) {
            return;
        }
        if (!menu.stillValid(player) || !PayloadChecks.canReach(player, menu.pos())) {
            return;
        }
        OperationResult result = ShopService.trade(player, menu, payload.offerIndex(), payload.buy(),
                Math.clamp(payload.quantity(), 1, 64), payload.useCard());
        if (result != null) {
            if (!result.success()) {
                player.playNotifySound(LCSounds.PAYMENT_DECLINED.get(), SoundSource.PLAYERS, 0.34F, 1.0F);
            }
            LCNetwork.sendToPlayer(player, FeedbackPayload.of(result));
        }
    }
}
