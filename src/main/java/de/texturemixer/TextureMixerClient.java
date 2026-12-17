package de.texturemixer;

import de.texturemixer.gui.MixerScreen;
import net.fabricmc.api.ClientModInitializer;
import de.texturemixer.net.Net;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TextureMixerClient implements ClientModInitializer {
    public static final String MOD_ID = "texturemixer";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /** Taste zum Öffnen: steht in den Minecraft-Einstellungen unter Steuerung, Standard ist Ü (deutsche Tastatur). */
    private static KeyMapping openKey;

    @Override
    public void onInitializeClient() {
        MixerConfig.load();
        // eingebaute Packs im Hintergrund entpacken, damit das Menü sie beim ersten Öffnen schon findet
        new Thread(() -> {
            BundledPacks.ensure();
            // Packs schon jetzt einlesen (Zwischenspeicher), damit sich das Menü beim ersten Öffnen ohne Ruckeln öffnet
            try {
                PackScanner.scan();
            } catch (RuntimeException e) {
                LOGGER.warn("Vorab-Scan der Packs fehlgeschlagen", e);
            }
        }, "pikachu-bundled-packs").start();
        CrosshairHud.register();
        de.texturemixer.killfx.KillFx.register();
        ElytraHud.register();
        de.texturemixer.music.MusicHud.register();
        de.texturemixer.cosmetic.PikachuCosmetic.register();
        // GLFW kennt Tasten nach US-Layout: Ü liegt auf der Position der Taste "[" (LEFT_BRACKET)
        openKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.texturemixer.open",
                GLFW.GLFW_KEY_LEFT_BRACKET,
                KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"))));
        ClientTickEvents.END_CLIENT_TICK.register(this::onTick);

        // Mod-Erkennung: beim Beitritt dem Server melden, Liste der Mod-Spieler empfangen
        ClientPlayNetworking.registerGlobalReceiver(Net.UsersS2C.ID,
                (payload, context) -> NameIcon.setUsers(payload.users()));
        ClientPlayNetworking.registerGlobalReceiver(Net.NameColorsS2C.ID,
                (payload, context) -> NameIcon.setColors(payload.colors()));
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ClientPlayNetworking.canSend(Net.HelloC2S.ID)) ClientPlayNetworking.send(Net.HelloC2S.INSTANCE);
            NameIcon.sendColor(); // eigene Nametag-Farbe mitteilen (bei Standard ändert sich auf dem Server nichts)
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> NameIcon.clear());
    }

    private void onTick(Minecraft client) {
        while (openKey.consumeClick()) {
            if (client.gui.screen() == null && client.player != null) {
                client.gui.setScreen(new de.texturemixer.gui.WheelScreen(null));
            }
        }
    }
}
