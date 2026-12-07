package cn.tripcrm.cms.server.topic.domain;

import cn.tripcrm.cms.server.common.error.BusinessException;
import java.util.List;
import java.util.UUID;

public record Section(String key, String layout, ContentBlock primary, ContentBlock secondary, String background) {
	public Section {
		try { key = UUID.fromString(key).toString(); }
		catch (Exception invalid) { throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "invalidSectionKey"); }
		layout = layout == null || layout.isBlank() ? "SINGLE" : layout;
		if (!List.of("SINGLE", "SPLIT").contains(layout) || ("SINGLE".equals(layout) && secondary != null))
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "invalidLayout");
		background = background == null ? "DEFAULT" : background;
		if (!List.of("DEFAULT", "MUTED", "ACCENT_SOFT").contains(background))
			throw new BusinessException(TopicErrorCode.TOPIC_INVALID_BLOCK, "invalidBackground");
	}
	public Section(String key, String layout, ContentBlock primary, ContentBlock secondary) {
		this(key, layout, primary, secondary, "DEFAULT");
	}
	public List<ContentBlock> blocks() { return primary == null ? List.of() : secondary == null ? List.of(primary) : List.of(primary, secondary); }
}
