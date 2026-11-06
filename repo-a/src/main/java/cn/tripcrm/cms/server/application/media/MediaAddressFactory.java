package cn.tripcrm.cms.server.application.media;

import cn.tripcrm.cms.server.domain.media.MediaType;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.format.DateTimeFormatter;
import java.time.ZoneOffset;
import java.util.UUID;

/**
 * 相对地址工厂：{siteCode}/{yyyyMM}/{uuid}.{ext}，缩略图为同 uuid 的 {uuid}-thumb.jpg。
 * 文件名一律不可猜、原始文件名从不进路径；按站点分目录由 siteCode 承担。
 *
 * <p>缩略图用独立真实文件而不是把原图路径当目录再挂 /thumbnail——后者在普通文件系统上
 * 与"原图是一个文件"物理冲突。对外 URL 的拼法（含媒体访问前缀）属于工单 10/12/14。
 */
@Component
public class MediaAddressFactory {

	private static final DateTimeFormatter MONTH =
			DateTimeFormatter.ofPattern("yyyyMM").withZone(ZoneOffset.UTC);

	private final Clock clock;

	public MediaAddressFactory(Clock clock) {
		this.clock = clock;
	}

	public MediaAddresses addresses(String siteCode, MediaType type) {
		String base = siteCode + "/" + MONTH.format(clock.instant()) + "/" + UUID.randomUUID();
		return new MediaAddresses(base + "." + type.extension(), base + "-thumb.jpg");
	}

	public record MediaAddresses(String original, String thumbnail) {
	}
}
