package veilbreaker;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class VeilbreakerClient implements ClientModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("veilbreaker");
    public static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        Settings.load();
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("veilbreaker", "main"));
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.veilbreaker.open", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openKey.consumeClick()) {
                if (client.gui.screen() == null && client.level != null)
                    client.gui.setScreen(new DashboardScreen());
            }
            Scanner.tick(client);
        });
    }
}
