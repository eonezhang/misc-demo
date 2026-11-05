package cn.tripcrm.cms.server.domain.site;

/** 站点自身的不变式被破坏：建站必须同时给出标识与名称。 */
public class InvalidSiteDataException extends RuntimeException {

	public InvalidSiteDataException(String message) {
		super(message);
	}
}
