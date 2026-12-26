package ace.actually.sableinbottle;

import ace.actually.sableinbottle.ModBlockEntities;
import ace.actually.sableinbottle.client.ShipInBottleRenderer;
import ace.actually.sableinbottle.ponder.ShipInBottlePonder;
import ace.actually.sableinbottle.ponder.ShipInBottlePonderPlugin;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.createmod.ponder.foundation.PonderIndex;
import net.createmod.ponder.foundation.PonderTooltipHandler;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@EventBusSubscriber(modid = SableInBottle.MOD_ID, value = Dist.CLIENT)
public class SableInBottleClient {
    private static int bottleSlot = -1;
    private static int selectedAt;
    private static int drawnAt = -1;

    private static void trackMainHand(ClientTickEvent.Post event) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        int slot = player != null && player.getMainHandItem().is(ModItems.SHIP_IN_A_BOTTLE.get())
            ? player.getInventory().selected : -1;
        if (slot == bottleSlot) return;
        bottleSlot = slot;
        selectedAt = player == null ? 0 : player.tickCount;
        drawnAt = -1;
    }

    @SubscribeEvent
    public static void registerHandAnimation(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                    ItemStack stack, float partialTick, float equip, float swing) {
                // Start when vanilla actually swaps the visible item, not on attack cooldown.
                // During a bottle-to-bottle switch vanilla still draws the outgoing stack.
                if (arm != player.getMainArm() || stack != player.getMainHandItem() || bottleSlot < 0
                        || player.getInventory().selected != bottleSlot) return false;
                if (drawnAt < 0 && player.tickCount - selectedAt <= 5) drawnAt = player.tickCount;
                float t = (player.tickCount - drawnAt + partialTick) / 7F;
                if (drawnAt < 0 || t < 0 || t >= 1 || swing > 0) return false;
                float side = arm == HumanoidArm.RIGHT ? 1 : -1;
                float lift = (1 - t) * (1 - t);
                float tilt = lift * (1 - 3 * t);
                pose.translate(-side * 0.10F * lift, -0.18F * lift, 0.08F * lift);
                pose.mulPose(Axis.ZP.rotationDegrees(side * 14 * tilt));
                return false;
            }
        }, ModItems.SHIP_IN_A_BOTTLE.get());
    }

    @SubscribeEvent
    public static void registerCooldownBar(RegisterItemDecorationsEvent event) {
        event.register(ModItems.SHIP_IN_A_BOTTLE.get(), (gui, font, stack, x, y) -> {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null || stack.has(DataComponents.CUSTOM_DATA)) return false;
            int width = CaptureCooldown.barWidth(player);
            if (width < 0) return false;
            gui.pose().pushPose();
            gui.pose().translate(0, 0, 200);
            gui.fill(x + 2, y + 13, x + 15, y + 15, 0xff000000);
            if (width > 0) gui.fill(x + 2, y + 13, x + 2 + width, y + 14, 0xff48dfc4);
            gui.pose().popPose();
            return true;
        });
    }

    @SubscribeEvent
    public static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            NeoForge.EVENT_BUS.addListener(SableInBottleClient::trackMainHand);
            ItemProperties.register(ModItems.SHIP_IN_A_BOTTLE.get(), SableInBottle.id("has_ship"),
                (stack, level, entity, seed) -> {
                    var data = stack.get(DataComponents.CUSTOM_DATA);
                    return data != null && data.copyTag().contains("ship") ? 1.0F : 0.0F;
                });

            // Ponder: hold the ponder key (W) while hovering the bottle to inspect
            // the saved physics structure. The plugin must be added before FMLLoadComplete.
            PonderIndex.addPlugin(new ShipInBottlePonderPlugin());
            PonderTooltipHandler.registerHoveredPonderStackCallback(SableInBottleClient::trackHoveredBottle);
        });
    }

    @SubscribeEvent
    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
            ModBlockEntities.SHIP_IN_BOTTLE.get(), ShipInBottleRenderer::new);
    }

    private static void trackHoveredBottle(ItemStack stack) {
        if (stack.is(ModItems.SHIP_IN_A_BOTTLE.get())) {
            ShipInBottlePonder.lastHoveredBottle = stack.copy();
        }
    }
}
