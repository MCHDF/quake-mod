package moe.mchdf.quake.network;

import io.netty.buffer.ByteBuf;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * 서버 → 클라(게임 참가자): 처치 한 건. 화면 오른쪽 위 킬로그에 "[얼굴] 쏜 사람 → 맞은 사람 [얼굴]"로 그립니다.
 *
 * <p>형식: 쏜 사람(UUID, 이름, 팀 색), 맞은 사람(UUID, 이름, 팀 색), byte 맞은 부위. UUID는 long 2개,
 * 이름은 VarInt 길이 + UTF-8, 팀 색은 ARGB int, 맞은 부위는 명중 채널과 같은 번호입니다. 헤드샷이면 화살표 대신
 * 헤드샷 아이콘을 그립니다. 플러그인의 {@code moe.mchdf.quake.mod.ModKillFeed#encode}와 형식이 같아야 합니다.
 */
public record KillS2CPayload(Entry shooter, Entry target, HitS2CPayload.Zone zone) implements CustomPacketPayload {
	/** 킬로그에 그릴 플레이어 한 명. UUID로 탭 목록의 스킨을 찾아 얼굴을 그립니다. */
	public record Entry(UUID id, String name, int color) {
		public static final StreamCodec<ByteBuf, Entry> CODEC = StreamCodec.composite(
				UUIDUtil.STREAM_CODEC, Entry::id,
				ByteBufCodecs.STRING_UTF8, Entry::name,
				ByteBufCodecs.INT, Entry::color,
				Entry::new);
	}

	public static final Type<KillS2CPayload> TYPE = new Type<>(QuakeProtocol.KILL);
	public static final StreamCodec<ByteBuf, KillS2CPayload> CODEC = StreamCodec.composite(
			Entry.CODEC, KillS2CPayload::shooter,
			Entry.CODEC, KillS2CPayload::target,
			HitS2CPayload.ZONE_CODEC, KillS2CPayload::zone,
			KillS2CPayload::new);

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
