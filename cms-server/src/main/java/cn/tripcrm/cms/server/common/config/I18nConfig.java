package cn.tripcrm.cms.server.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.util.List;
import java.util.Locale;

/**
 * 国际化区域解析：通过 Accept-Language 请求头协商，缺省与不支持的语言回落为简体中文（zh_CN），
 * 并额外支持英文（en）。过滤器层与 MVC 层共用这个 LocaleResolver bean。
 */
@Configuration(proxyBeanMethods = false)
public class I18nConfig {

	@Bean
	LocaleResolver localeResolver() {
		AcceptHeaderLocaleResolver resolver = new AcceptHeaderLocaleResolver();
		resolver.setDefaultLocale(Locale.SIMPLIFIED_CHINESE);
		resolver.setSupportedLocales(List.of(Locale.SIMPLIFIED_CHINESE, Locale.CHINESE, Locale.ENGLISH));
		return resolver;
	}
}
