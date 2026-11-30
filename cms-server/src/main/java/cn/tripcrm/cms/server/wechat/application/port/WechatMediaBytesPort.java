package cn.tripcrm.cms.server.wechat.application.port;

import cn.tripcrm.cms.server.wechat.application.dto.WechatMediaBytes;

import java.util.Optional;

/** 出站端口：按站点读取媒体字节；他站或已删除的媒体一律视为不存在。 */
public interface WechatMediaBytesPort {

	Optional<WechatMediaBytes> read(Long siteId, long mediaId);
}
