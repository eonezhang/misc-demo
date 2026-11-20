package cn.tripcrm.cms.server.column;

import cn.tripcrm.cms.server.column.domain.Column;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 工单 05 验收项 5 的不变式（状态字段层面）：停用栏目只翻转它自己的 enabled 标志，
 * 栏目的身份与其余状态原样保留——其下文章的可访问性因此不受影响。
 * 文章聚合尚未存在（工单 08），端到端断言由工单 10 补齐。
 */
class ColumnTest {

	private final Instant now = Instant.parse("2026-11-05T08:00:00Z");

	@Test
	void disablingAColumnChangesNothingButItsEnabledFlag() {
		Column column = Column.create(1L, "news", "News", null, 7, 42L, now);

		Column disabled = column.disable(1, 42L, now.plusSeconds(60));

		assertThat(disabled.id()).isNull();
		assertThat(disabled.code()).isEqualTo("news");
		assertThat(disabled.name()).isEqualTo("News");
		assertThat(disabled.parentId()).isNull();
		assertThat(disabled.sortOrder()).isEqualTo(7);
		assertThat(disabled.enabled()).isFalse();
		assertThat(disabled.version()).isEqualTo(2);
	}
}
