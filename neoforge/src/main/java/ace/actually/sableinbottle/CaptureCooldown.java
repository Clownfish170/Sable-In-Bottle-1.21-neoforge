package ace.actually.sableinbottle;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class CaptureCooldown {
    private static final String READY = "sableinbottle.capture_ready";
    private static final String TOTAL = "sableinbottle.capture_total";

    private record Sync(long ready, int total) implements CustomPacketPayload {
        static final Type<Sync> TYPE = new Type<>(SableInBottle.id("capture_cooldown"));

        @Override
        public Type<Sync> type() {
            return TYPE;
        }
    }

    static void register(IEventBus bus) {
        bus.addListener((RegisterPayloadHandlersEvent event) ->
            event.registrar("1").playToClient(Sync.TYPE,
                net.minecraft.network.codec.StreamCodec.composite(
                    ByteBufCodecs.VAR_LONG, Sync::ready,
                    ByteBufCodecs.VAR_INT, Sync::total, Sync::new),
                (packet, context) -> {
                    var data = context.player().getPersistentData();
                    data.putLong(READY, packet.ready());
                    data.putInt(TOTAL, packet.total());
                }));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> sync(event.getEntity()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerChangedDimensionEvent event) -> sync(event.getEntity()));
    }

    public static void start(Player player) {
        int ticks = BottleConfig.cooldownTicks();
        player.getPersistentData().putLong(READY, player.level().getGameTime() + ticks);
        player.getPersistentData().putInt(TOTAL, ticks);
        sync(player);
    }

    public static boolean active(Player player) {
        return BottleConfig.cooldownTicks() > 0
            && player.getPersistentData().getLong(READY) > player.level().getGameTime();
    }

    private static void sync(Player player) {
        if (!(player instanceof ServerPlayer serverPlayer)) return;
        var data = player.getPersistentData();
        int total = data.contains(TOTAL) ? data.getInt(TOTAL) : BottleConfig.cooldownTicks();
        PacketDistributor.sendToPlayer(serverPlayer, new Sync(data.getLong(READY), active(player) ? total : 0));
    }

    static int barWidth(Player player) {
        var data = player.getPersistentData();
        return width(data.getLong(READY) - player.level().getGameTime(), data.getInt(TOTAL));
    }

    static int width(long remaining, int total) {
        if (remaining <= 0 || total <= 0) return -1;
        if (remaining >= total) return 0;
        return Math.round(13f * (total - remaining) / (total - 1));
    }
}
