package cn.tripcrm.cms.server.media.domain;

import java.io.InputStream;

/**
 * 出站端口：本地文件存储（写入、读回、删除、相对地址）。本期唯一实现是本地文件系统，
 * 抽象层不预留对象存储分支。相对地址由调用方按站点分目录生成，原始文件名从不进这里。
 *
 * <p>写入一律流式、边写边计数：超过 maxBytes 即在传输途中中止并删除半成品；
 * 所有 I/O 失败都翻成 {@link cn.tripcrm.cms.server.common.error.BusinessException}，端口不向上泄漏受检异常。
 */
public interface MediaStorage {

	/**
	 * 把 content 流式写入 relativeAddress，返回实际写入字节数。
	 * 超过 maxBytes 时删除半成品并抛 {@code MEDIA_TOO_LARGE}。
	 */
	long write(String relativeAddress, InputStream content, long maxBytes);

	/** 打开一个已落盘文件供读取（图片解码、音视频文件头核验）；调用方负责关闭。 */
	InputStream open(String relativeAddress);

	/** 尽力而为、幂等地删除一个相对地址对应的文件（回滚与工单 14 删除）；失败只记日志不抛。 */
	void delete(String relativeAddress);
}
