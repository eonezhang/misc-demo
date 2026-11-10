package cn.tripcrm.cms.server.interfaces.rest.site;

/** 路径里的键不属于十二个配置键：400，而不是悄悄当作一次写入。 */
public class UnknownSiteConfigKeyException extends RuntimeException {

	public UnknownSiteConfigKeyException(String key) {
		super("unknown site config key: " + key);
	}
}
