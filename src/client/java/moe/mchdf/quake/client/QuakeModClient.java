package moe.mchdf.quake.client;

import moe.mchdf.quake.client.hud.HitMarkerHud;
import moe.mchdf.quake.client.hud.KillCamHud;
import moe.mchdf.quake.client.hud.KillFeedHud;
import moe.mchdf.quake.client.hud.RailgunCrosshairHud;
import moe.mchdf.quake.client.hud.SidebarHud;
import moe.mchdf.quake.client.hud.VitalsHud;
import moe.mchdf.quake.client.screen.SettingsScreen;
import moe.mchdf.quake.client.settings.ServerSettings;
import net.fabricmc.api.ClientModInitializer;

public class QuakeModClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		QuakeServerConnection.register();
		QuakeTestKey.register();
		QuickSettingsKey.register();
		SidebarHud.register();
		RailgunCrosshairHud.register();
		HitMarkerHud.register();
		KillFeedHud.register();
		KillCamHud.register();
		VitalsHud.register();
		SettingsScreen.register();
		ServerSettings.register();
	}
}
