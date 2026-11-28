package cn.tripcrm.cms.server.site;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.site.domain.Site;
import cn.tripcrm.cms.server.site.domain.SiteErrorCode;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 站点聚合根自身的不变式：默认启用、只有启停不做删除、必填标识与名称。 */
class SiteTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");

	@Test
	void aNewSiteIsEnabledAndTakesItsCreatedAtFromTheCaller() {
		Site site = Site.create("news", "News Site", NOW);

		assertThat(site.enabled()).isTrue();
		assertThat(site.createdAt()).isEqualTo(NOW);
		assertThat(site.id()).isNull();
	}

	@Test
	void disablingAndReenablingReturnCopiesWithoutMutatingTheOriginal() {
		Site site = Site.create("news", "News Site", NOW);

		Site disabled = site.disable();
		Site reenabled = disabled.enable();

		assertThat(disabled.enabled()).isFalse();
		assertThat(reenabled.enabled()).isTrue();
		assertThat(site.enabled()).as("聚合根不可变").isTrue();
	}

	@Test
	void codeAndNameAreTrimmed() {
		Site site = Site.create("  news  ", "  News Site  ", NOW);

		assertThat(site.siteCode()).isEqualTo("news");
		assertThat(site.name()).isEqualTo("News Site");
	}

	@Test
	void aSiteCannotBeCreatedWithoutBothACodeAndAName() {
		assertThatThrownBy(() -> Site.create("   ", "News Site", NOW))
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(SiteErrorCode.INVALID_SITE_REQUEST)).isTrue());
		assertThatThrownBy(() -> Site.create("news", null, NOW))
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(SiteErrorCode.INVALID_SITE_REQUEST)).isTrue());
	}

	@Test
	void codeAndNameAreBoundedByTheStoredColumnWidths() {
		assertThatThrownBy(() -> Site.create("c".repeat(65), "News Site", NOW))
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(SiteErrorCode.INVALID_SITE_REQUEST)).isTrue());
		assertThatThrownBy(() -> Site.create("news", "n".repeat(201), NOW))
				.isInstanceOfSatisfying(BusinessException.class,
						ex -> assertThat(ex.is(SiteErrorCode.INVALID_SITE_REQUEST)).isTrue());
		assertThat(Site.create("c".repeat(64), "n".repeat(200), NOW).siteCode()).hasSize(64);
	}
}
