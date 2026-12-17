package de.texturemixer.killfx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class KillFx {
    // ---- Totem-Ring ----
    public static boolean ringEnabled = true;
    public static float ringSeconds = 1.2f; // Dauer der Animation
    public static float thickness = 1f;
    public static float size = 2.0f; // Durchmesser in Bloecken
    public static int color = 0xFF33CC;

    // ---- Blitz ----
    public static boolean boltEnabled = true;
    public static int boltColor = 0x9FC4FF;
    public static float boltSeconds = 1.4f;
    public static int boltCount = 1; // Einschlaege pro Kill
    public static int thunderVolume = 100; // Lautstaerke des Donners in Prozent

    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("pikachu_killfx.txt");
    private static final List<Ring> RINGS = new ArrayList<>();

    private record Ring(Vec3 pos, long start) {}

    /** Totem gepoppt: nur noch der Ring. */
    public static void spawn(Vec3 pos) {
        if (!ringEnabled) return;
        RINGS.add(new Ring(pos, System.currentTimeMillis()));
    }

    /** Spieler gestorben: Blitz schlaegt immer auf dem Boden unter dem Gegner ein, auch wenn er in der Luft stirbt. */
    public static void strike(Vec3 pos) {
        if (!boltEnabled) return;
        DeathEffects.add(groundBelow(pos));
    }

    /** Erster fester Block unter der Position (bis 160 Bloecke tief); sonst die Position selbst. */
    public static Vec3 groundBelow(Vec3 pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return pos;
        try {
            BlockPos.MutableBlockPos bp = new BlockPos.MutableBlockPos();
            int x = (int) Math.floor(pos.x), z = (int) Math.floor(pos.z);
            int top = (int) Math.floor(pos.y + 0.2);
            for (int i = 0; i < 160; i++) {
                bp.set(x, top - i, z);
                var shape = mc.level.getBlockState(bp).getCollisionShape(mc.level, bp);
                if (!shape.isEmpty()) {
                    double y = bp.getY() + shape.max(Direction.Axis.Y);
                    if (y <= pos.y + 0.5) return new Vec3(pos.x, y, pos.z);
                }
            }
        } catch (Throwable ignored) {
        }
        return pos;
    }

    /** Donner (normaler Minecraft-Sound) mit eigener Lautstaerke; direkt beim Spieler, damit der Regler gilt. */
    public static void playThunder() {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null || thunderVolume <= 0) return;
        Vec3 at = client.player.position();
        float v = thunderVolume / 100f;
        client.level.playLocalSound(at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.MASTER,
                v, 0.8f + (float) Math.random() * 0.2f, false);
        client.level.playLocalSound(at.x, at.y, at.z, SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.MASTER,
                v * 0.6f, 0.9f + (float) Math.random() * 0.2f, false);
    }

    public static void save() {
        String t = "color=" + color + "\nsize=" + size + "\nringSeconds=" + ringSeconds + "\nthickness=" + thickness
                + "\nringEnabled=" + ringEnabled + "\nboltEnabled=" + boltEnabled + "\nboltColor=" + boltColor
                + "\nboltSeconds=" + boltSeconds + "\nboltCount=" + boltCount + "\nthunderVolume=" + thunderVolume + "\n";
        try { Files.writeString(CONFIG, t); }
        catch (IOException e) { e.printStackTrace(); }
    }

    public static void register() {
        try {
            if (Files.exists(CONFIG)) {
                String txt = Files.readString(CONFIG).trim();
                if (txt.contains("=")) {
                    for (String line : txt.split("\\R")) {
                        int i = line.indexOf('=');
                        if (i < 0) continue;
                        String k = line.substring(0, i).trim(), v = line.substring(i + 1).trim();
                        try {
                            switch (k) {
                                case "color" -> color = Integer.parseInt(v);
                                case "size" -> size = Float.parseFloat(v);
                                case "ringSeconds" -> ringSeconds = Float.parseFloat(v);
                                case "thickness" -> thickness = Float.parseFloat(v);
                                case "ringEnabled" -> ringEnabled = Boolean.parseBoolean(v);
                                case "boltEnabled" -> boltEnabled = Boolean.parseBoolean(v);
                                case "boltColor" -> boltColor = Integer.parseInt(v);
                                case "boltSeconds" -> boltSeconds = Float.parseFloat(v);
                                case "boltCount" -> boltCount = Integer.parseInt(v);
                                case "thunderVolume" -> thunderVolume = Integer.parseInt(v);
                                default -> { }
                            }
                        } catch (NumberFormatException ignored) {
                        }
                    }
                } else {
                    // altes Format: Ringfarbe, Groesse und Blitzfarbe uebernehmen
                    String[] parts = txt.split(" ");
                    color = Integer.parseInt(parts[0]);
                    if (parts.length > 1) size = Float.parseFloat(parts[1]);
                    if (parts.length > 2) {
                        String[] list = parts[2].split(",");
                        if (list.length > 1) boltColor = Integer.parseInt(list[1]);
                    }
                    if (parts.length > 8) {
                        ringSeconds = Float.parseFloat(parts[6]);
                        thickness = Float.parseFloat(parts[7]);
                        ringEnabled = Boolean.parseBoolean(parts[8]);
                    }
                }
            }
        } catch (IOException | RuntimeException e) { e.printStackTrace(); }

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> { RINGS.clear(); DeathEffects.clear(); PopChams.clear(); });
        LevelRenderEvents.COLLECT_SUBMITS.register(KillFx::render);
    }

    private static void render(LevelRenderContext ctx) {
        long now = System.currentTimeMillis();
        RINGS.removeIf(r -> now - r.start() >= (long) (ringSeconds * 1000));
        DeathEffects.render(ctx);
        PopChams.render(ctx);
        if (RINGS.isEmpty()) return;

        Vec3 cam = ctx.levelState().cameraRenderState.pos;
        PoseStack poseStack = ctx.poseStack();

        for (Ring ring : RINGS) {
            float t = (now - ring.start()) / (ringSeconds * 1000);
            float radius = size / 2 * (1 - (1 - t) * (1 - t) * (1 - t)); // weiches Auslaufen
            float alpha = t < 0.5f ? 1f : (1 - t) * 2; // ab der Haelfte verblassen
            float x = (float) (ring.pos().x - cam.x);
            float y = (float) (ring.pos().y - cam.y) + 0.03f;
            float z = (float) (ring.pos().z - cam.z);

            // lightning = additiv leuchtend
            ctx.submitNodeCollector().submitCustomGeometry(poseStack, RenderTypes.lightning(), (pose, buffer) -> {
                Matrix4f m = pose.pose();
                band(buffer, m, x, y, z, radius - 0.15f * thickness, radius - 0.03f * thickness, 0, alpha * 0.6f);
                band(buffer, m, x, y, z, radius - 0.03f * thickness, radius + 0.03f * thickness, alpha, alpha);
                band(buffer, m, x, y, z, radius + 0.03f * thickness, radius + 0.15f * thickness, alpha * 0.6f, 0);
            });
        }
    }

    private static void band(VertexConsumer b, Matrix4f m, float x, float y, float z,
                             float inner, float outer, float innerA, float outerA) {
        inner = Math.max(inner, 0);
        outer = Math.max(outer, 0);
        int segments = 64;
        for (int i = 0; i < segments; i++) {
            double a1 = Math.PI * 2 * i / segments;
            double a2 = Math.PI * 2 * (i + 1) / segments;
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float c2 = (float) Math.cos(a2), s2 = (float) Math.sin(a2);
            float[][] v = {
                    {x + c1 * inner, z + s1 * inner, innerA},
                    {x + c1 * outer, z + s1 * outer, outerA},
                    {x + c2 * outer, z + s2 * outer, outerA},
                    {x + c2 * inner, z + s2 * inner, innerA}};
            // beide Seiten zeichnen, damit man den Ring von oben und unten sieht
            for (int k = 0; k < 4; k++) vertex(b, m, v[k], y);
            for (int k = 3; k >= 0; k--) vertex(b, m, v[k], y);
        }
    }

    private static void vertex(VertexConsumer b, Matrix4f m, float[] v, float y) {
        b.addVertex(m, v[0], y, v[1])
         .setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, (int) (v[2] * 255));
    }
}
