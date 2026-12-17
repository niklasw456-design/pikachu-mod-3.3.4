package de.texturemixer.cosmetic;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import de.texturemixer.MixerConfig;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;

/**
 * Kosmetik: ein kleiner Pikachu sitzt auf deiner Schulter (nur für dich sichtbar, nur in der Außenansicht).
 * Das Modell stammt vom Funkenhasen von Luca (MIT-Lizenz) und wurde in Pikachu umbenannt; die Farben sind gleich geblieben.
 */
public final class PikachuCosmetic {
    private PikachuCosmetic() {
    }

    private static final Identifier SKIN = Identifier.fromNamespaceAndPath("texturemixer", "pikachu_shoulder");
    private static boolean textureReady;

    /** Einstellungen (liegen in der Mod-Config). */
    public static final class Settings {
        public boolean enabled = true;
        public boolean left = false;
        public boolean animations = true;
        public double height = .24;
        public double forward = 1.92;
        public double side = 5.25;
        public double size = .40;

        public void reset() {
            height = .24;
            forward = 1.92;
            side = 5.25;
            size = .4;
            animations = true;
            left = false;
            enabled = true;
        }
    }

    public static Settings cfg() {
        MixerConfig c = MixerConfig.get();
        if (c.pika == null) c.pika = new Settings();
        return c.pika;
    }

    public static void register() {
        LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
            if (renderer instanceof AvatarRenderer<?> playerRenderer) helper.register(new Shoulder(playerRenderer));
        });
    }

    private static final class Shoulder extends RenderLayer<AvatarRenderState, PlayerModel> {
        private final PikachuModel model = new PikachuModel();

        Shoulder(RenderLayerParent<AvatarRenderState, PlayerModel> parent) {
            super(parent);
        }

        @Override
        public void submit(PoseStack poses, SubmitNodeCollector collector, int light,
                           AvatarRenderState player, float yaw, float pitch) {
            Settings config = cfg();
            var client = Minecraft.getInstance();
            if (!config.enabled || client.player == null || player.id != client.player.getId() ||
                    player.isSpectator || client.player.isInvisible() || client.player.isSleeping() ||
                    client.options.getCameraType().isFirstPerson()) return;
            if (!textureReady) {
                registerTexture(client);
                textureReady = true;
            }
            PikachuState state = new PikachuState();
            state.ageInTicks = config.animations ? player.ageInTicks : 30;
            state.left = config.left;
            poses.pushPose();
            // Haltung des Oberkörpers übernehmen (auch Fliegen und Ducken); Maße in Minecraft-Modellpixeln.
            getParentModel().root().translateAndRotate(poses);
            getParentModel().body.translateAndRotate(poses);
            var arm = config.left ? getParentModel().leftArm : getParentModel().rightArm;
            float neutralX = config.left ? 5.0f : -5.0f;
            poses.translate((arm.x - neutralX) / 16.0, (arm.y - 2.0f) / 16.0, arm.z / 16.0);
            poses.translate((config.left ? config.side : -config.side) / 16.0, -config.height / 16.0, -config.forward / 16.0);
            poses.mulPose(com.mojang.math.Axis.XP.rotation(arm.xRot * .12f));
            poses.mulPose(com.mojang.math.Axis.ZP.rotation(arm.zRot * .30f));
            poses.scale((float) config.size, (float) config.size, (float) config.size);
            collector.order(0).submitModel(model, state, poses, model.renderType(SKIN),
                    light, OverlayTexture.NO_OVERLAY, -1, null, 0, null);
            poses.popPose();
        }
    }

    private static void registerTexture(Minecraft client) {
        NativeImage skin = new NativeImage(64, 192, false);
        int[] colors = {0xffffd52f, 0xffffeb9b, 0xff253047, 0xffe53935, 0xffffffff, 0xff86532d};
        for (int y = 0; y < 192; y++) {
            for (int x = 0; x < 64; x++) {
                int base = colors[y / 32];
                int shade = ((x / 4 + y / 4) % 3 == 0) ? 5 : 0;
                int r = Math.max(0, ((base >>> 16) & 255) - shade);
                int g = Math.max(0, ((base >>> 8) & 255) - shade);
                int b = Math.max(0, (base & 255) - shade);
                skin.setPixel(x, y, 0xff000000 | r << 16 | g << 8 | b);
            }
        }
        client.getTextureManager().register(SKIN, new DynamicTexture(() -> "Pikachu shoulder", skin));
    }
}
