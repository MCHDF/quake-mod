package moe.mchdf.quake.network;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * 서버 → 클라(처치당한 사람): 킬캠이 시작됨. 핫바 위에 처치한 사람 카드를 {@code durationTicks} 동안 그립니다.
 *
 * <p>형식: 처치한 사람 UUID(long 2개), 이름(VarInt 길이 + UTF-8), int 거리(블록), int 킬 수, int 데스 수,
 * int 킬캠 길이(틱). 킬·데스는 처치한 사람의 이번 게임 기록입니다.
 * 플러그인의 {@code moe.mchdf.quake.mod.ModKillCam#encode}와 형식이 같아야 합니다.
 */
public record KillCamS2CPayload(UUID killer, String name, int distance, int kills, int deaths, int durationTicks)
		implements CustomPacketPayload {
	public static final Type<KillCamS2CPayload> TYPE = new Type<>(QuakeProtocol.KILL_CAM);
	public static final StreamCodec<ByteBuf, KillCamS2CPayload> CODEC = StreamCodec.composite(
			UUIDUtil.STREAM_CODEC, KillCamS2CPayload::killer,
			ByteBufCodecs.STRING_UTF8, KillCamS2CPayload::name,
			ByteBufCodecs.INT, KillCamS2CPayload::distance,
			ByteBufCodecs.INT, KillCamS2CPayload::kills,
			ByteBufCodecs.INT, KillCamS2CPayload::deaths,
			ByteBufCodecs.INT, KillCamS2CPayload::durationTicks,
			KillCamS2CPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
