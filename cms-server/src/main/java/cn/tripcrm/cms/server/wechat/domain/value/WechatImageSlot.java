package cn.tripcrm.cms.server.wechat.domain.value;

/** 适配阶段发现的正文图片占位；此时还没有读文件字节，也没有上传。 */
public record WechatImageSlot(long mediaId, String placeholder) {
}
