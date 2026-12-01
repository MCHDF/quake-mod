package moe.mchdf.quake.client.hud;

import moe.mchdf.quake.QuakeMod;
import moe.mchdf.quake.client.QuakeServerConnection;
import moe.mchdf.quake.client.ui.QuakeTheme;
import moe.mchdf.quake.network.KillCamS2CPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;

/**
 * 킬캠 카드. 처치당하면 서버가 보낸 정보({@link KillCamS2CPayload})로 핫바 바로 위 가운데에
 * 「[얼굴] 이름 | 레일건 · 거리 / 킬 N · 데스 N」 카드를 그립니다.
 *
 * <p>킬캠 길이만큼 보이고, 그 전에 리스폰해 관전 모드가 풀리면 바로 사라집니다.
 */
public final class KillCamHud {
	private static final int FACE = 16;
	private static final int PAD = 5;
	private static final int GAP = 6;
	private static final int LINE_SPACING = 3;
	/** 핫바(높이 22) 위로 띄우는 간격 */
	private static final int HOTBAR_HEIGHT = 22;
	private static final int ABOVE_HOTBAR = 3;
	/** 관전 모드로 바뀌는 패킷보다 카드가 먼저 와도 지우지 않도록 기다리는 시간 */
	private static final long SPECTATOR_GRACE_MS = 500;
	private static final long FADE_MS = 200;
	private static final String WEAPON = "레일건";
	private static final String SEPARATOR = "  |  ";
	private static final String DOT = " · ";
	private static final String STAT_DOT = "  ·  ";

	private record Card(KillCamS2CPayload payload, long shownAt) {
		long durationMs() {
			return payload.durationTicks() * 50L;
		}
	}

	private static Card card;

	private KillCamHud() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(KillCamS2CPayload.TYPE,
				(payload, context) -> card = new Card(payload, System.currentTimeMillis()));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> card = null));
		HudElementRegistry.attachElementAfter(VanillaHudElements.OVERLAY_MESSAGE, QuakeMod.id("kill_cam"),
				KillCamHud::extract);
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		Card current = card;
		if (current == null || !QuakeServerConnection.isActive()) {
			return;
		}
		Minecraft client = Minecraft.getInstance();
		long age = System.currentTimeMillis() - current.shownAt();
		boolean respawned = client.player == null
				|| (!client.player.isSpectator() && age > SPECTATOR_GRACE_MS);
		if (age >= current.durationMs() || respawned) {
			card = null;
			return;
		}
		float alpha = Math.min(1f, (current.durationMs() - age) / (float) FADE_MS);
		draw(graphics, client, current.payload(), alpha);
	}

	private static void draw(GuiGraphicsExtractor graphics, Minecraft client, KillCamS2CPayload kill, float alpha) {
		Font font = client.font;
		String info = WEAPON + DOT + kill.distance() + "m";
		String kills = String.valueOf(kill.kills());
		String deaths = String.valueOf(kill.deaths());
		int line1 = font.width(kill.name()) + font.width(SEPARATOR) + font.width(info);
		int line2 = font.width("킬 ") + font.width(kills) + font.width(STAT_DOT) + font.width("데스 ")
				+ font.width(deaths);
		int width = PAD + FACE + GAP + Math.max(line1, line2) + PAD + 2;
		int height = PAD + font.lineHeight * 2 + LINE_SPACING + PAD;
		int left = (graphics.guiWidth() - width) / 2;
		int bottom = graphics.guiHeight() - HOTBAR_HEIGHT - ABOVE_HOTBAR;
		int top = bottom - height;
		graphics.fill(left, top, left + width, bottom, QuakeTheme.fade(QuakeTheme.HUD_HEADER, alpha));

		PlayerFaceExtractor.extractRenderState(graphics, KillFeedHud.skin(client, kill.killer()),
				left + PAD, top + (height - FACE) / 2, FACE, QuakeTheme.fade(0xFFFFFFFF, alpha));

		int textLeft = left + PAD + FACE + GAP;
		int y1 = top + PAD + 1;
		int y2 = y1 + font.lineHeight + LINE_SPACING;
		int muted = QuakeTheme.fade(QuakeTheme.TEXT_MUTED, alpha);
		int text = QuakeTheme.fade(QuakeTheme.TEXT, alpha);
		int x = text(graphics, font, kill.name(), textLeft, y1, QuakeTheme.fade(QuakeTheme.HIGHLIGHT, alpha));
		x = text(graphics, font, SEPARATOR, x, y1, muted);
		text(graphics, font, info, x, y1, text);

		x = text(graphics, font, "킬 ", textLeft, y2, muted);
		x = text(graphics, font, kills, x, y2, text);
		x = text(graphics, font, STAT_DOT, x, y2, muted);
		x = text(graphics, font, "데스 ", x, y2, muted);
		text(graphics, font, deaths, x, y2, text);
	}

	/** 글자를 그리고 그 오른쪽 끝 x를 돌려줍니다. */
	private static int text(GuiGraphicsExtractor graphics, Font font, String value, int x, int y, int color) {
		graphics.text(font, value, x, y, color, true);
		return x + font.width(value);
	}
}
