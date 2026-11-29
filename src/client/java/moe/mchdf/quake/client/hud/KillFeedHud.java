package moe.mchdf.quake.client.hud;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Iterator;
import java.util.UUID;
import moe.mchdf.quake.QuakeMod;
import moe.mchdf.quake.client.QuakeServerConnection;
import moe.mchdf.quake.client.ui.QuakeTheme;
import moe.mchdf.quake.network.KillS2CPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.world.entity.player.PlayerSkin;

/**
 * 화면 오른쪽 위 킬로그. 서버가 보낸 처치({@link KillS2CPayload})를 "[얼굴] 쏜 사람 → 맞은 사람 [얼굴]" 한 줄로 그립니다.
 *
 * <p>새 처치는 아래에 붙고 최대 {@link #MAX_ENTRIES}줄까지 쌓입니다. 줄마다 {@link #SHOW_MS} 동안 보인 뒤
 * 흐려지며 사라지므로 오래된 것부터 없어집니다. 내가 처치한 줄은 흰 배경으로, 내가 당한 줄은 강조색 테두리로
 * 표시합니다. 흰 배경에서는 팀 색을 어둡게 하고 글자 그림자를 빼서 잘 읽히게 합니다.
 * 얼굴은 탭 목록의 스킨을 쓰고, 목록에 없으면 기본 스킨을 씁니다.
 */
public final class KillFeedHud {
	public static final int MAX_ENTRIES = 5;
	static final long SHOW_MS = 2000;
	private static final long FADE_MS = 300;
	private static final int MARGIN = 4;
	private static final int FACE = 8;
	private static final int PAD = 4;
	private static final int GAP = 4;
	private static final int LINE_HEIGHT = 14;
	private static final int LINE_SPACING = 2;
	private static final String ARROW = "→";
	private static final int MY_KILL_BACKGROUND = 0xE6FFFFFF;
	private static final int MY_KILL_ARROW = 0xFF5A6070;
	/** 흰 배경에서 팀 색에 곱하는 밝기 */
	private static final float MY_KILL_DARKEN = 0.6f;

	private record Kill(KillS2CPayload payload, long shownAt) {
	}

	private static final Deque<Kill> kills = new ArrayDeque<>();

	private KillFeedHud() {
	}

	public static void register() {
		ClientPlayNetworking.registerGlobalReceiver(KillS2CPayload.TYPE, (payload, context) -> add(payload));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(kills::clear));
		HudElementRegistry.attachElementAfter(VanillaHudElements.BOSS_BAR, QuakeMod.id("kill_feed"),
				KillFeedHud::extract);
	}

	private static void add(KillS2CPayload payload) {
		kills.addLast(new Kill(payload, System.currentTimeMillis()));
		while (kills.size() > MAX_ENTRIES) {
			kills.removeFirst();
		}
	}

	private static void extract(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
		if (kills.isEmpty() || !QuakeServerConnection.isActive()) {
			return;
		}
		long now = System.currentTimeMillis();
		for (Iterator<Kill> it = kills.iterator(); it.hasNext(); ) {
			if (now - it.next().shownAt() >= SHOW_MS + FADE_MS) {
				it.remove();
			}
		}
		Minecraft client = Minecraft.getInstance();
		Font font = client.font;
		UUID me = client.player == null ? null : client.player.getUUID();
		int right = graphics.guiWidth() - MARGIN;
		int y = MARGIN;
		for (Kill kill : kills) {
			long age = now - kill.shownAt();
			float alpha = age <= SHOW_MS ? 1f : 1f - (float) (age - SHOW_MS) / FADE_MS;
			drawLine(graphics, font, client, kill.payload(), me, right, y, alpha);
			y += LINE_HEIGHT + LINE_SPACING;
		}
	}

	private static void drawLine(GuiGraphicsExtractor graphics, Font font, Minecraft client, KillS2CPayload kill,
								 UUID me, int right, int top, float alpha) {
		KillS2CPayload.Entry shooter = kill.shooter();
		KillS2CPayload.Entry target = kill.target();
		int width = PAD + FACE + GAP + font.width(shooter.name()) + GAP + font.width(ARROW) + GAP
				+ font.width(target.name()) + GAP + FACE + PAD;
		int left = right - width;
		int bottom = top + LINE_HEIGHT;
		boolean myKill = shooter.id().equals(me);
		boolean myDeath = target.id().equals(me);
		graphics.fill(left, top, right, bottom,
				QuakeTheme.fade(myKill ? MY_KILL_BACKGROUND : QuakeTheme.HUD_BACKGROUND, alpha));
		if (!myKill) {
			graphics.outline(left, top, width, LINE_HEIGHT,
					QuakeTheme.fade(myDeath ? QuakeTheme.ACCENT : QuakeTheme.HUD_BORDER, alpha));
		}
		int shooterColor = myKill ? darken(shooter.color()) : shooter.color();
		int targetColor = myKill ? darken(target.color()) : target.color();
		int arrowColor = myKill ? MY_KILL_ARROW : QuakeTheme.TEXT_MUTED;
		boolean shadow = !myKill;

		int faceY = top + (LINE_HEIGHT - FACE) / 2;
		int textY = top + (LINE_HEIGHT - font.lineHeight) / 2 + 1;
		int white = QuakeTheme.fade(0xFFFFFFFF, alpha);
		int x = left + PAD;
		PlayerFaceExtractor.extractRenderState(graphics, skin(client, shooter.id()), x, faceY, FACE, white);
		x += FACE + GAP;
		graphics.text(font, shooter.name(), x, textY, QuakeTheme.fade(shooterColor, alpha), shadow);
		x += font.width(shooter.name()) + GAP;
		graphics.text(font, ARROW, x, textY, QuakeTheme.fade(arrowColor, alpha), shadow);
		x += font.width(ARROW) + GAP;
		graphics.text(font, target.name(), x, textY, QuakeTheme.fade(targetColor, alpha), shadow);
		x += font.width(target.name()) + GAP;
		PlayerFaceExtractor.extractRenderState(graphics, skin(client, target.id()), x, faceY, FACE, white);
	}

	private static int darken(int argb) {
		int r = Math.round(((argb >> 16) & 0xFF) * MY_KILL_DARKEN);
		int g = Math.round(((argb >> 8) & 0xFF) * MY_KILL_DARKEN);
		int b = Math.round((argb & 0xFF) * MY_KILL_DARKEN);
		return (argb & 0xFF000000) | (r << 16) | (g << 8) | b;
	}

	private static PlayerSkin skin(Minecraft client, UUID id) {
		PlayerInfo info = client.getConnection() == null ? null : client.getConnection().getPlayerInfo(id);
		return info != null ? info.getSkin() : DefaultPlayerSkin.get(id);
	}
}
