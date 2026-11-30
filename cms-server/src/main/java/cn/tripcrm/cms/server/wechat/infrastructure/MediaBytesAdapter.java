package cn.tripcrm.cms.server.wechat.infrastructure;

import cn.tripcrm.cms.server.media.domain.MediaAsset;
import cn.tripcrm.cms.server.media.domain.MediaAssetRepository;
import cn.tripcrm.cms.server.media.domain.MediaStorage;
import cn.tripcrm.cms.server.media.domain.MediaType;
import cn.tripcrm.cms.server.wechat.application.dto.WechatMediaBytes;
import cn.tripcrm.cms.server.wechat.application.port.WechatMediaBytesPort;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Optional;

/** 按站点读取媒体字节；他站与已软删的资产都由媒体仓储判定为不存在。 */
@Component
public class MediaBytesAdapter implements WechatMediaBytesPort {

	private final MediaAssetRepository assets;
	private final MediaStorage storage;

	public MediaBytesAdapter(MediaAssetRepository assets, MediaStorage storage) {
		this.assets = assets;
		this.storage = storage;
	}

	@Override
	public Optional<WechatMediaBytes> read(Long siteId, long mediaId) {
		if (mediaId <= 0) {
			return Optional.empty();
		}
		Optional<MediaAsset> asset = assets.findInSite(siteId, mediaId);
		if (asset.isEmpty() || !asset.get().type().isImage()) {
			return Optional.empty();
		}
		try (InputStream input = storage.open(asset.get().relativeAddress())) {
			return Optional.of(new WechatMediaBytes(input.readAllBytes(), contentType(asset.get().type())));
		} catch (IOException failure) {
			return Optional.empty();
		}
	}

	private static String contentType(MediaType type) {
		return switch (type) {
			case PNG -> "image/png";
			case GIF -> "image/gif";
			case WEBP -> "image/webp";
			default -> "image/jpeg";
		};
	}
}
