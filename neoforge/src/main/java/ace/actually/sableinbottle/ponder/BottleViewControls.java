package ace.actually.sableinbottle.ponder;

import ace.actually.sableinbottle.ModItems;
import ace.actually.sableinbottle.SableInBottle;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

@EventBusSubscriber(modid = SableInBottle.MOD_ID, value = Dist.CLIENT)
public final class BottleViewControls {
    private static final Properties angles = new Properties();
    private static boolean loaded;
    private static PonderUI screen;
    private static Object transform;
    private static int angle;
    private static String key;

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath().resolve("config/sableinbottle-views.properties");
    }

    @SubscribeEvent
    public static void init(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof PonderUI ui)
            || !ui.getSubject().is(ModItems.SHIP_IN_A_BOTTLE.get())) return;
        var data = ShipInBottlePonder.lastHoveredBottle.get(DataComponents.CUSTOM_DATA);
        if (data == null) return;
        var ship = data.copyTag().getCompound("ship");
        if (!ship.hasUUID("uuid")) return;
        key = ship.getUUID("uuid").toString();
        if (!loaded && Files.exists(file())) {
            try (var in = Files.newInputStream(file())) {
                angles.load(in);
            } catch (IOException | IllegalArgumentException ex) {
                SableInBottle.LOGGER.warn("Cannot read bottle preview angles", ex);
            }
        }
        loaded = true;
        screen = ui;
        transform = null;
        try {
            angle = Math.floorMod(Integer.parseInt(angles.getProperty(key, "0")), 360);
        } catch (NumberFormatException ex) {
            angle = 0;
        }
        event.addListener(Button.builder(label(), button -> {
            angle = (angle + 15) % 360;
            apply(ui);
            button.setMessage(label());
            angles.setProperty(key, Integer.toString(angle));
            try {
                Files.createDirectories(file().getParent());
                try (var out = Files.newOutputStream(file())) {
                    angles.store(out, "Ship preview yaw offsets in degrees");
                }
            } catch (IOException ex) {
                SableInBottle.LOGGER.warn("Cannot save bottle preview angle", ex);
            }
        }).bounds(ui.width - 86, ui.height - 77, 76, 20).build());
    }

    private static Component label() {
        return Component.translatable("gui.sableinbottle.rotate", angle);
    }

    private static void apply(PonderUI ui) {
        var view = ui.getActiveScene().getTransform();
        transform = view;
        view.yRotation.startWithValue(145 + angle);
    }

    @SubscribeEvent
    public static void render(ScreenEvent.Render.Pre event) {
        // Replay and seeking backwards replace Ponder's transform.
        if (screen != null && event.getScreen() == screen
            && screen.getActiveScene().getTransform() != transform) apply(screen);
    }

    @SubscribeEvent
    public static void close(ScreenEvent.Closing event) {
        if (event.getScreen() == screen) {
            screen = null;
            transform = null;
        }
    }
}
