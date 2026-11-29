package moe.mchdf.quake.client.hud;

import moe.mchdf.quake.client.QuakeServerConnection;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/**
 * Quake 서버에 접속해 있는 동안 체력(하트)·허기 칸을 숨깁니다.
 *
 * <p>이 게임은 승패를 레일건 명중으로만 정하고, 서버가 피해와 허기를 막아 두 값이 늘 가득 차 있습니다.
 * 의미 없는 칸을 지워 화면을 깔끔하게 합니다. 바닐라 사용자는 리소스팩 없이는 숨길 수 없어 그대로 보입니다.
 * Quake 서버가 아닌 곳(모드 비활성)에서는 바닐라 그대로 그립니다.
 */
public final class VitalsHud {
	private VitalsHud() {
	}

	public static void register() {
		hideWhileActive(VanillaHudElements.HEALTH_BAR);
		hideWhileActive(VanillaHudElements.FOOD_BAR);
	}

	private static void hideWhileActive(Identifier element) {
		HudElementRegistry.replaceElement(element, vanilla -> (graphics, deltaTracker) -> {
			if (!QuakeServerConnection.isActive()) {
				vanilla.extractRenderState(graphics, deltaTracker);
			}
		});
	}
}
