package cn.tripcrm.cms.server.site;

import cn.tripcrm.cms.server.site.domain.SiteConfigItem;
import cn.tripcrm.cms.server.site.domain.SiteConfigKey;
import cn.tripcrm.cms.server.site.domain.SiteConfigValue;
import cn.tripcrm.cms.server.site.domain.SiteDomainException;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** 站点配置项自身的不变式：值必须与键的类型匹配、每个键有自己的范围、版本冲突由领域对象判定。 */
class SiteConfigItemTest {

	private static final Instant NOW = Instant.parse("2026-01-01T00:00:00Z");
	private static final long ACTOR = 7L;

	@Test
	void firstWriteStartsAtVersionOneAndCarriesTheOperatorAndTime() {
		SiteConfigItem item = SiteConfigItem.create(SiteConfigKey.SITE_NAME,
				SiteConfigValue.text("News"), ACTOR, NOW);

		assertThat(item.key()).isEqualTo(SiteConfigKey.SITE_NAME);
		assertThat(item.version()).isEqualTo(1);
		assertThat(item.updatedBy()).isEqualTo(ACTOR);
		assertThat(item.updatedAt()).isEqualTo(NOW);
	}

	@Test
	void revisionBumpsTheVersionAndKeepsTheOriginalImmutable() {
		SiteConfigItem first = SiteConfigItem.create(SiteConfigKey.TAGLINE,
				SiteConfigValue.text("one"), ACTOR, NOW);

		SiteConfigItem second = first.revise(SiteConfigValue.text("two"), 1, ACTOR, NOW.plusSeconds(60));

		assertThat(second.value()).isEqualTo(SiteConfigValue.text("two"));
		assertThat(second.version()).isEqualTo(2);
		assertThat(first.value()).as("配置项不可变").isEqualTo(SiteConfigValue.text("one"));
	}

	@Test
	void aStaleExpectedVersionIsRejectedWithTheCurrentVersionAndLastWriter() {
		SiteConfigItem item = SiteConfigItem.create(SiteConfigKey.TAGLINE,
				SiteConfigValue.text("one"), 9L, NOW);

		assertThatThrownBy(() -> item.revise(SiteConfigValue.text("two"), 0, ACTOR, NOW))
				.isInstanceOfSatisfying(SiteDomainException.ConfigVersionConflict.class, conflict -> {
					assertThat(conflict.currentVersion()).isEqualTo(1);
					assertThat(conflict.expectedVersion()).isZero();
					assertThat(conflict.lastModifiedBy()).isEqualTo(9L);
				});
	}

	@Test
	void aValueMustMatchTheJsonTypeOfItsKey() {
		assertThatThrownBy(() -> SiteConfigKey.SITE_NAME.validate(SiteConfigValue.wholeNumber(3)))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("VALUE_TYPE_MISMATCH"));
		assertThatThrownBy(() -> SiteConfigKey.MAX_TAGS_PER_ARTICLE.validate(
				SiteConfigValue.text("10")))
				.isInstanceOf(SiteDomainException.InvalidConfigValue.class);
	}

	@Test
	void theSiteNameMustNotBeBlankWhenItIsWritten() {
		assertThatThrownBy(() -> SiteConfigKey.SITE_NAME.validate(SiteConfigValue.text("   ")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("VALUE_REQUIRED"));
		assertThatCode(() -> SiteConfigKey.TAGLINE.validate(SiteConfigValue.text("")))
				.as("可留空的键允许空串").doesNotThrowAnyException();
	}

	@Test
	void theTwoAddressKeysMustUseHttpsAndMustNotEndWithASlash() {
		assertThatThrownBy(() -> SiteConfigKey.MEDIA_ACCESS_PREFIX.validate(
				SiteConfigValue.text("http://cdn.example.com")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("URL_MUST_USE_HTTPS"));
		assertThatThrownBy(() -> SiteConfigKey.SITE_PUBLIC_BASE_URL.validate(
				SiteConfigValue.text("https://news.example.com/")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("URL_MUST_NOT_END_WITH_SLASH"));

		assertThatCode(() -> SiteConfigKey.MEDIA_ACCESS_PREFIX.validate(
				SiteConfigValue.text("https://cdn.example.com/media"))).doesNotThrowAnyException();
	}

	@Test
	void addressKeysRejectCharactersThatCouldEscapeAnHtmlAttribute() {
		assertThatThrownBy(() -> SiteConfigKey.MEDIA_ACCESS_PREFIX.validate(
				SiteConfigValue.text("https://cdn.example/\" onerror=\"alert(1)")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("URL_CONTAINS_UNSAFE_CHARACTER"));
		assertThatThrownBy(() -> SiteConfigKey.SITE_PUBLIC_BASE_URL.validate(
				SiteConfigValue.text("https://news.example.com/<script>")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("URL_CONTAINS_UNSAFE_CHARACTER"));
		assertThatThrownBy(() -> SiteConfigKey.MEDIA_ACCESS_PREFIX.validate(
				SiteConfigValue.text("https://cdn.example/media\n")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("URL_CONTAINS_UNSAFE_CHARACTER"));

		assertThatCode(() -> SiteConfigKey.MEDIA_ACCESS_PREFIX.validate(
				SiteConfigValue.text("https://cdn.example.com/media?token=a&b=c")))
				.as("合法的查询串不被误拒").doesNotThrowAnyException();
	}

	@Test
	void theTagLimitAcceptsOnlyFiveToTen() {
		assertThatCode(() -> SiteConfigKey.MAX_TAGS_PER_ARTICLE.validate(SiteConfigValue.wholeNumber(5)))
				.doesNotThrowAnyException();
		assertThatCode(() -> SiteConfigKey.MAX_TAGS_PER_ARTICLE.validate(SiteConfigValue.wholeNumber(10)))
				.doesNotThrowAnyException();
		for (int rejected : List.of(4, 11)) {
			assertThatThrownBy(() -> SiteConfigKey.MAX_TAGS_PER_ARTICLE.validate(
					SiteConfigValue.wholeNumber(rejected)))
					.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
							assertThat(invalid.problem().name()).isEqualTo("TAG_LIMIT_OUT_OF_RANGE"));
		}
	}

	@Test
	void theSummaryLimitMustBeAPositiveInteger() {
		assertThatCode(() -> SiteConfigKey.SUMMARY_MAX_LENGTH.validate(SiteConfigValue.wholeNumber(1)))
				.doesNotThrowAnyException();
		assertThatThrownBy(() -> SiteConfigKey.SUMMARY_MAX_LENGTH.validate(SiteConfigValue.wholeNumber(0)))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("SUMMARY_LIMIT_NOT_POSITIVE"));
	}

	@Test
	void theTimezoneMustBeAKnownZoneId() {
		assertThatCode(() -> SiteConfigKey.TIMEZONE.validate(SiteConfigValue.text("Asia/Shanghai")))
				.doesNotThrowAnyException();
		assertThatThrownBy(() -> SiteConfigKey.TIMEZONE.validate(SiteConfigValue.text("Mars/Olympus")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("UNKNOWN_TIMEZONE"));
	}

	@Test
	void defaultKeywordsAreACollectionAndAnEmptyCollectionIsAValidValue() {
		assertThatCode(() -> SiteConfigKey.DEFAULT_KEYWORDS.validate(SiteConfigValue.textList(List.of())))
				.doesNotThrowAnyException();
		assertThatCode(() -> SiteConfigKey.DEFAULT_KEYWORDS.validate(
				SiteConfigValue.textList(List.of("travel", "tips")))).doesNotThrowAnyException();
	}

	@Test
	void urlAndEmailValuesAreBoundedByTheStoredLength() {
		assertThatThrownBy(() -> SiteConfigKey.CONTACT_EMAIL.validate(
				SiteConfigValue.text("a".repeat(250) + "@example.com")))
				.isInstanceOfSatisfying(SiteDomainException.InvalidConfigValue.class, invalid ->
						assertThat(invalid.problem().name()).isEqualTo("VALUE_TOO_LONG"));
	}
}
