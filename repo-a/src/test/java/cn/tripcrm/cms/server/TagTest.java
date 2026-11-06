package cn.tripcrm.cms.server;

import cn.tripcrm.cms.server.domain.tag.InvalidTagDataException;
import cn.tripcrm.cms.server.domain.tag.Tag;
import cn.tripcrm.cms.server.domain.tag.TagVersionConflictException;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * 工单 06 的领域接缝：归一化规则本身、名称边界、改名/停用只推进版本而不改身份、
 * 乐观锁冲突。这些是纯算法，不值得拉起 HTTP 上下文；每篇标签上限的有效值、以及
 * "引用按 id" 的即时改名可见性由 TagApiTest 在 HTTP 接缝上断言。
 */
class TagTest {

	private final Instant now = Instant.parse("2026-11-06T08:00:00Z");

	@Test
	void normalizationIsTrimAndCaseInsensitive() {
		assertThat(Tag.normalized("Travel")).isEqualTo("travel");
		assertThat(Tag.normalized("travel")).isEqualTo("travel");
		assertThat(Tag.normalized(" TRAVEL ")).isEqualTo("travel");
		assertThat(Tag.normalized("\tTravel\n")).isEqualTo("travel");
	}

	@Test
	void normalizationDoesNotFoldSimplifiedAndTraditionalChinese() {
		// 旅游（简体）与旅遊（繁体）是不同码位，去空白 + 小写不应把它们并成一个。
		assertThat(Tag.normalized("旅游")).isNotEqualTo(Tag.normalized("旅遊"));
		Tag simplified = Tag.create(1L, "旅游", 42L, now);
		Tag traditional = Tag.create(1L, "旅遊", 42L, now);
		assertThat(simplified.normalizedName()).isNotEqualTo(traditional.normalizedName());
	}

	@Test
	void createTrimsTheDisplayNameAndStoresTheNormalizedName() {
		Tag tag = Tag.create(1L, "  Travel  ", 42L, now);

		assertThat(tag.id()).isNull();
		assertThat(tag.siteId()).isEqualTo(1L);
		assertThat(tag.name()).isEqualTo("Travel");
		assertThat(tag.normalizedName()).isEqualTo("travel");
		assertThat(tag.enabled()).isTrue();
		assertThat(tag.version()).isEqualTo(1L);
		assertThat(tag.updatedBy()).isEqualTo(42L);
	}

	@Test
	void namesAreBetweenOneAndThirtyCharacters() {
		assertThatThrownBy(() -> Tag.create(1L, "   ", 42L, now))
				.isInstanceOf(InvalidTagDataException.class);
		assertThatThrownBy(() -> Tag.create(1L, "x".repeat(31), 42L, now))
				.isInstanceOf(InvalidTagDataException.class);
		assertThat(Tag.create(1L, "x".repeat(30), 42L, now).name()).hasSize(30);
	}

	@Test
	void renameKeepsIdentityAndNormalizedNameChanges() {
		Tag original = Tag.create(1L, "Travel", 42L, now);

		Tag renamed = original.rename("  Journey  ", 1L, 99L, now.plusSeconds(60));

		assertThat(renamed.id()).isEqualTo(original.id());
		assertThat(renamed.siteId()).isEqualTo(original.siteId());
		assertThat(renamed.name()).isEqualTo("Journey");
		assertThat(renamed.normalizedName()).isEqualTo("journey");
		assertThat(renamed.enabled()).isTrue();
		assertThat(renamed.version()).isEqualTo(2L);
		assertThat(renamed.updatedBy()).isEqualTo(99L);
	}

	@Test
	void disableChangesNothingButEnabledAndVersion() {
		Tag original = Tag.create(1L, "Travel", 42L, now);

		Tag disabled = original.disable(1L, 99L, now.plusSeconds(60));

		assertThat(disabled.name()).isEqualTo("Travel");
		assertThat(disabled.normalizedName()).isEqualTo("travel");
		assertThat(disabled.enabled()).isFalse();
		assertThat(disabled.version()).isEqualTo(2L);
	}

	@Test
	void aStaleVersionThrowsAConflictCarryingTheCurrentVersionAndWriter() {
		Tag original = Tag.create(1L, "Travel", 42L, now);

		assertThatThrownBy(() -> original.rename("Journey", 7L, 99L, now))
				.isInstanceOf(TagVersionConflictException.class)
				.satisfies(thrown -> {
					TagVersionConflictException conflict = (TagVersionConflictException) thrown;
					assertThat(conflict.currentVersion()).isEqualTo(1L);
					assertThat(conflict.lastModifiedBy()).isEqualTo(42L);
				});
	}

	@Test
	void requireVersionRejectsAStaleVersion() {
		Tag original = Tag.create(1L, "Travel", 42L, now);

		original.requireVersion(1L);
		assertThatThrownBy(() -> original.requireVersion(2L))
				.isInstanceOf(TagVersionConflictException.class);
	}
}
