package dev.senko.ui;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * Many plain colour rectangles submitted to the GUI as ONE render element.
 * <p>
 * Every {@code GuiGraphicsExtractor.fill} creates its own element, and for each new element Minecraft searches the
 * elements already on screen for overlaps to decide its layer. Senkō UI draws its glass from thousands of 1px rows
 * (cut corners, scanlines, glow lines, traces), so that search was most of the HUD's frame time. A batch emits exactly
 * the same quads, with the same positions, colours, pose and order, as the separate fills would have (see
 * {@code ColoredRectangleRenderState.buildVertices}), so the picture is unchanged; only the bookkeeping shrinks.
 * <p>
 * Order with everything else on screen is kept by {@link Draw#flush()}: it runs before any other element, text, item
 * or stratum is added (see GuiRenderStateMixin), so a batch is always submitted at the point its first fill was.
 */
public final class QuadBatch implements GuiElementRenderState {
	private final int[] q;               // x0, y0, x1, y1, col1, col2 per quad (already ordered as vanilla stores them)
	private final Matrix3x2f[] poses;
	private final int n;
	private final @Nullable ScreenRectangle scissor;
	private final ScreenRectangle bounds;

	private QuadBatch(int[] q, Matrix3x2f[] poses, int n, @Nullable ScreenRectangle scissor, ScreenRectangle bounds) {
		this.q = q;
		this.poses = poses;
		this.n = n;
		this.scissor = scissor;
		this.bounds = bounds;
	}

	// ------------------------------------------------------------------ the pending batch

	private static GuiGraphicsExtractor target;
	private static @Nullable ScreenRectangle pendingScissor;
	private static int[] buf = new int[6 * 512];
	private static Matrix3x2f[] bufPose = new Matrix3x2f[512];
	private static int count;
	private static Matrix3x2f lastPose;
	private static boolean flushing;

	/** Exactly what GuiGraphicsExtractor.fill(x0, y0, x1, y1, col) draws (it stores the corners swapped to max/min). */
	static void fill(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col) {
		if (x0 < x1) { int t = x0; x0 = x1; x1 = t; }
		if (y0 < y1) { int t = y0; y0 = y1; y1 = t; }
		add(g, x0, y0, x1, y1, col, col);
	}

	/** Exactly what GuiGraphicsExtractor.fillGradient(x0, y0, x1, y1, col1, col2) draws (no swap). */
	static void fillGradient(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int col1, int col2) {
		add(g, x0, y0, x1, y1, col1, col2);
	}

	private static void add(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int c1, int c2) {
		ScreenRectangle sc = g.scissorStack.peek();
		if (count > 0 && (g != target || !java.util.Objects.equals(sc, pendingScissor))) flush();
		target = g;
		pendingScissor = sc;
		Matrix3x2fc p = g.pose();
		if (lastPose == null || !same(lastPose, p)) lastPose = new Matrix3x2f(p);
		if (count == bufPose.length) {
			buf = java.util.Arrays.copyOf(buf, buf.length * 2);
			bufPose = java.util.Arrays.copyOf(bufPose, bufPose.length * 2);
		}
		int o = count * 6;
		buf[o] = x0; buf[o + 1] = y0; buf[o + 2] = x1; buf[o + 3] = y1; buf[o + 4] = c1; buf[o + 5] = c2;
		bufPose[count++] = lastPose;
	}

	private static boolean same(Matrix3x2fc a, Matrix3x2fc b) {
		return a.m00() == b.m00() && a.m01() == b.m01() && a.m10() == b.m10() && a.m11() == b.m11() && a.m20() == b.m20() && a.m21() == b.m21();
	}

	public static boolean pending() { return count > 0 && !flushing; }

	/** Submits the pending rectangles as one element. Safe to call any time; does nothing when nothing is pending. */
	public static void flush() {
		if (count == 0 || flushing) return;
		flushing = true;
		try {
			// bounds: union of every quad's bounds (computed like ScreenRectangle.transformMaxBounds), within the scissor
			float minX = Float.MAX_VALUE, minY = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
			for (int i = 0; i < count; i++) {
				Matrix3x2f p = bufPose[i];
				int o = i * 6;
				for (int c = 0; c < 4; c++) {
					float x = (c & 1) == 0 ? buf[o] : buf[o + 2], y = (c & 2) == 0 ? buf[o + 1] : buf[o + 3];
					float tx = p.m00() * x + p.m10() * y + p.m20(), ty = p.m01() * x + p.m11() * y + p.m21();
					if (tx < minX) minX = tx; if (tx > maxX) maxX = tx;
					if (ty < minY) minY = ty; if (ty > maxY) maxY = ty;
				}
			}
			int L = (int) Math.floor(minX), T = (int) Math.floor(minY), R = (int) Math.ceil(maxX), B = (int) Math.ceil(maxY);
			ScreenRectangle b = new ScreenRectangle(L, T, Math.max(0, R - L), Math.max(0, B - T));
			if (pendingScissor != null) b = pendingScissor.intersection(b);
			if (b != null) {
				target.guiRenderState.addGuiElement(new QuadBatch(java.util.Arrays.copyOf(buf, count * 6),
						java.util.Arrays.copyOf(bufPose, count), count, pendingScissor, b));
			}
		} finally {
			java.util.Arrays.fill(bufPose, 0, count, null);
			count = 0;
			lastPose = null;
			target = null;
			flushing = false;
		}
	}

	// ------------------------------------------------------------------ GuiElementRenderState

	@Override
	public void buildVertices(VertexConsumer vc) {
		for (int i = 0; i < n; i++) {
			Matrix3x2f p = poses[i];
			int o = i * 6;
			int x0 = q[o], y0 = q[o + 1], x1 = q[o + 2], y1 = q[o + 3], c1 = q[o + 4], c2 = q[o + 5];
			// same vertex order and colours as ColoredRectangleRenderState
			vc.addVertexWith2DPose(p, x0, y0).setColor(c1);
			vc.addVertexWith2DPose(p, x0, y1).setColor(c2);
			vc.addVertexWith2DPose(p, x1, y1).setColor(c2);
			vc.addVertexWith2DPose(p, x1, y0).setColor(c1);
		}
	}

	@Override public RenderPipeline pipeline() { return RenderPipelines.GUI; }
	@Override public TextureSetup textureSetup() { return TextureSetup.noTexture(); }
	@Override public @Nullable ScreenRectangle scissorArea() { return scissor; }
	@Override public @Nullable ScreenRectangle bounds() { return bounds; }
}
