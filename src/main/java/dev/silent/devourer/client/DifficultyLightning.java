package dev.silent.devourer.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;

/** Paired, branching electric arcs. All geometry remains inside the portrait rectangle. */
final class DifficultyLightning {
    private static final int[] COLORS = {0x77E5E4, 0x9ABFFC, 0xC296FA, 0xECAFFF};

    static void submit(GuiGraphicsExtractor gui, int x, int y, int size, int tier,
                       float time, float selected, boolean quiet) {
        gui.submitGuiElementRenderState(new Mesh(new Matrix3x2f(gui.pose()),
                new ScreenRectangle(x, y, size, size).transformMaxBounds(gui.pose()),
                gui.peekScissorStack(), x, y, size, tier, quiet ? 0 : time, selected, quiet));
    }

    private record Mesh(Matrix3x2f pose, ScreenRectangle bounds, ScreenRectangle scissorArea,
                        int x, int y, int size, int tier, float time, float selected, boolean quiet)
            implements GuiElementRenderState {
        public RenderPipeline pipeline() { return RenderPipelines.GUI; }
        public TextureSetup textureSetup() { return TextureSetup.noTexture(); }

        public void buildVertices(VertexConsumer out) {
            // Equal geometry on both sides keeps the visual centre on the head, even between frames.
            float frame = time * (5 + tier * .65F), fraction = frame - (float)Math.floor(frame);
            float blend = fraction * fraction * (3 - 2 * fraction);
            int step = (int)Math.floor(frame);
            for (int side = -1; side <= 1; side += 2) {
                float lastX = 0, lastY = 0;
                for (int i = 0; i <= 14; i++) {
                    float u = i / 14F;
                    float noise = noise(i, step) * (1 - blend) + noise(i, step + 1) * blend;
                    float radius = 22 + 10 * (float)Math.sin(u * Math.PI)
                            + (i % 2 == 0 ? -1.8F : 1.8F) + noise * 2;
                    float px = 40 + side * radius, py = 6 + u * 67;
                    float travel = quiet ? .35F : (float)Math.pow(Math.max(0,
                            Math.cos(u * 10 - time * 8 + tier * .7F)), 6);
                    float power = .52F + selected * .15F + travel * .33F;
                    if (i > 0) bolt(out, lastX, lastY, px, py, power, false);
                    if (i > 1 && i < 13 && (i + tier) % 4 == 0) {
                        // Small forks discharge outwards, never through the eyes or labels.
                        float tipX = Math.max(3, Math.min(77, px + side * (3 + tier * .6F)));
                        float tipY = py + 4 + noise * 2;
                        bolt(out, px, py, tipX, tipY, power * .8F, true);
                        bolt(out, tipX, tipY, tipX - side * 1.5F, tipY + 4, power * .5F, true);
                    }
                    lastX = px; lastY = py;
                }
            }
        }

        private float noise(int point, int frame) {
            int n = point * 374761393 + frame * 668265263 + tier * 1274126177;
            n = (n ^ (n >>> 13)) * 1274126177;
            return ((n ^ (n >>> 16)) & 1023) / 511.5F - 1;
        }

        private void bolt(VertexConsumer out, float ax, float ay, float bx, float by, float power, boolean branch) {
            int tint = COLORS[tier];
            line(out, ax, ay, bx, by, branch ? 1.5F : 2.2F, ((int)(power * 35) << 24) | tint);
            line(out, ax, ay, bx, by, branch ? .45F : .8F, ((int)(power * 205) << 24) | tint);
            if (!branch) line(out, ax, ay, bx, by, .25F, ((int)(power * 190) << 24) | 0xF0FAFF);
        }

        private void line(VertexConsumer out, float ax, float ay, float bx, float by, float halfWidth, int color) {
            float dx = bx - ax, dy = by - ay, length = (float)Math.sqrt(dx * dx + dy * dy);
            float nx = -dy / length * halfWidth, ny = dx / length * halfWidth;
            vertex(out, ax - nx, ay - ny, color); vertex(out, ax + nx, ay + ny, color);
            vertex(out, bx + nx, by + ny, color); vertex(out, bx - nx, by - ny, color);
        }
        private void vertex(VertexConsumer out, float px, float py, int color) {
            out.addVertexWith2DPose(pose, x + px * size / 80F, y + py * size / 80F).setColor(color);
        }
    }
}
