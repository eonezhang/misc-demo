package cn.tripcrm.cms.server.media.infrastructure;

import cn.tripcrm.cms.server.common.error.BusinessException;
import cn.tripcrm.cms.server.media.application.MediaProperties;
import cn.tripcrm.cms.server.media.domain.MediaErrorCode;
import cn.tripcrm.cms.server.media.domain.ThumbnailGenerator;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Iterator;
import java.util.concurrent.Semaphore;

/**
 * ImageIO 实现（本期唯一实现）：解码即校验——读不出图就拒绝上传；
 * 成功后把长边缩到不超过 longEdge、统一写成 JPEG。gif 取静帧，透明像素合成到白底。
 *
 * <p>解码前先只读文件头核对像素总量（字节数拦不住解压炸弹），并用信号量限住同时解码的
 * 张数——每张全尺寸位图都可能占数百 MB 堆，虚拟线程会让并发解码毫无阻力。
 */
@Component
public class ImageIoThumbnailGenerator implements ThumbnailGenerator {

	private static final Semaphore DECODE_PERMITS = new Semaphore(2);

	private final long maxImagePixels;

	public ImageIoThumbnailGenerator(MediaProperties properties) {
		this.maxImagePixels = properties.maxImagePixels();
	}

	@Override
	public byte[] generateJpeg(InputStream original, int longEdge) {
		DECODE_PERMITS.acquireUninterruptibly();
		try {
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
		} finally {
			DECODE_PERMITS.release();
		}
	}

	private BufferedImage decode(InputStream original) {
		try (ImageInputStream input = ImageIO.createImageInputStream(original)) {
			if (input == null) {
				throw new BusinessException(MediaErrorCode.MEDIA_DECODE_FAILED);
			}
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) {
				// 没有可解码的 reader（文本、损坏数据都落到这里）。
				throw new BusinessException(MediaErrorCode.MEDIA_DECODE_FAILED);
			}
			ImageReader reader = readers.next();
			try {
				reader.setInput(input);
				long pixels = (long) reader.getWidth(0) * reader.getHeight(0);
				if (pixels <= 0 || pixels > maxImagePixels) {
					throw new BusinessException(MediaErrorCode.MEDIA_DECODE_FAILED);
				}
				return reader.read(0);
			} finally {
				reader.dispose();
			}
		} catch (IOException e) {
			throw BusinessException.withCause(MediaErrorCode.MEDIA_DECODE_FAILED, e);
		}
	}

	private byte[] encode(BufferedImage thumbnail) {
		ByteArrayOutputStream out = new ByteArrayOutputStream();
		try {
			if (!ImageIO.write(thumbnail, "jpg", out)) {
				throw new BusinessException(MediaErrorCode.MEDIA_THUMBNAIL_FAILED);
			}
		} catch (IOException e) {
			throw BusinessException.withCause(MediaErrorCode.MEDIA_THUMBNAIL_FAILED, e);
		}
		return out.toByteArray();
	}
}
