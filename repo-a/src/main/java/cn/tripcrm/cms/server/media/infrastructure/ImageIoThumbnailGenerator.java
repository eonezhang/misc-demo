package cn.tripcrm.cms.server.media.infrastructure;

import cn.tripcrm.cms.server.media.domain.MediaRejectedException;
import cn.tripcrm.cms.server.media.domain.ThumbnailGenerator;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * JDK ImageIO 实现（本期唯一实现，纯 Java、无新依赖）：解码即校验——读不出图就拒绝上传；
 * 成功后把长边缩到不超过 longEdge、统一写成 JPEG。gif 取静帧，透明像素合成到白底。
 */
@Component
public class ImageIoThumbnailGenerator implements ThumbnailGenerator {

	@Override
	public byte[] generateJpeg(InputStream original, int longEdge) {
		BufferedImage source = decode(original);
		int width = source.getWidth();
		int height = source.getHeight();
		// 与 Thumbnailator.size 一致：只缩不放，小图不插值放大。
		double scale = Math.min(1.0, (double) longEdge / Math.max(width, height));
		int targetWidth = Math.max(1, (int) Math.round(width * scale));
		int targetHeight = Math.max(1, (int) Math.round(height * scale));

		BufferedImage thumbnail = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
		Graphics2D graphics = thumbnail.createGraphics();
		try {
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
					RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			graphics.setColor(Color.WHITE);
			graphics.fillRect(0, 0, targetWidth, targetHeight);
			graphics.drawImage(source, 0, 0, targetWidth, targetHeight, null);
		} finally {
			graphics.dispose();
		}
		return encode(thumbnail);
	}

	private BufferedImage decode(InputStream original) {
		BufferedImage image;
		try {
			image = ImageIO.read(original);
		} catch (IOException e) {
			throw new MediaRejectedException(MediaRejectedException.Reason.DECODE_FAILED);
		}
		if (image == null) {
			// 没有可解码的 reader（webp、文本、损坏数据都落到这里）。
			throw new MediaRejectedException(MediaRejectedException.Reason.DECODE_FAILED);
		}
		return image;
	}

	private byte[] encode(BufferedImage thumbnail) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try {
			if (!ImageIO.write(thumbnail, "jpg", out)) {
				throw new MediaRejectedException(MediaRejectedException.Reason.THUMBNAIL_FAILED);
			}
		} catch (IOException e) {
			throw new MediaRejectedException(MediaRejectedException.Reason.THUMBNAIL_FAILED);
		}
		return out.toByteArray();
	}
}
