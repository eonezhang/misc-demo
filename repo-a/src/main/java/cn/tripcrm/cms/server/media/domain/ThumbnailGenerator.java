package cn.tripcrm.cms.server.media.domain;

import java.io.InputStream;

/**
 * 出站端口：把一张可解码的图片同步生成 JPEG 缩略图（长边不超过 longEdge）。
 * 解码失败抛 {@link MediaRejectedException}（DECODE_FAILED），生成失败抛（THUMBNAIL_FAILED）——
 * 两者都让整个上传失败，保证"图片上传成功必然伴随缩略图"。
 */
public interface ThumbnailGenerator {

	byte[] generateJpeg(InputStream original, int longEdge);
}
