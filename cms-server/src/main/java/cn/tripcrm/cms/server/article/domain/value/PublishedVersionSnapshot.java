package cn.tripcrm.cms.server.article.domain.value;

import java.util.List;

/**
 * 当前线上版本在冻结那一刻的结构属性（工单 16）：栏目、标签镜像与来源 Revision 的版本号。
 * 下一版编辑会改写 article 的栏目与标签，因此差异接口必须从这份快照读基准，而不是读当前 article。
 */
public record PublishedVersionSnapshot(Long columnId, List<Long> tagIds, long sourceRevisionVersion) {

	public PublishedVersionSnapshot {
		tagIds = List.copyOf(tagIds);
	}
}
