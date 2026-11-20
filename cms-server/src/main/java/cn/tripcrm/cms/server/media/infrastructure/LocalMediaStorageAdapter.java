package cn.tripcrm.cms.server.media.infrastructure;

import cn.tripcrm.cms.server.media.application.MediaProperties;
import cn.tripcrm.cms.server.media.domain.MediaRejectedException;
import cn.tripcrm.cms.server.media.domain.MediaStorage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Repository;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

/**
 * 本地文件系统存储（工单 07 唯一实现）。根来自 cms.media.storage-root，生产指向与 nginx
 * 共享的上传目录、测试指向临时目录；接口行为不因根不同而变化。
 *
 * <p>写入用固定 8KB 缓冲边读边写，绝不把整个文件读进内存；超过上限在传输途中中止并删除半成品。
 */
@Repository
public class LocalMediaStorageAdapter implements MediaStorage {

	private static final Logger log = LoggerFactory.getLogger(LocalMediaStorageAdapter.class);
	private static final int BUFFER_SIZE = 8192;

	private final Path root;

	public LocalMediaStorageAdapter(MediaProperties properties) {
		this.root = properties.storageRoot().toAbsolutePath().normalize();
	}

	@Override
	public long write(String relativeAddress, InputStream content, long maxBytes) {
		Path target = resolve(relativeAddress);
		long written = 0;
		try {
			Path parent = target.getParent();
			if (parent != null) {
				Files.createDirectories(parent);
			}
			try (OutputStream out = Files.newOutputStream(target, StandardOpenOption.CREATE,
					StandardOpenOption.TRUNCATE_EXISTING, StandardOpenOption.WRITE)) {
				byte[] buffer = new byte[BUFFER_SIZE];
				int read;
				while ((read = content.read(buffer)) != -1) {
					written += read;
					if (written > maxBytes) {
						throw new MediaRejectedException(MediaRejectedException.Reason.TOO_LARGE);
					}
					out.write(buffer, 0, read);
				}
			}
		} catch (MediaRejectedException e) {
			deleteQuietly(target);
			throw e;
		} catch (IOException e) {
			deleteQuietly(target);
			throw new MediaRejectedException(MediaRejectedException.Reason.STORAGE_ERROR);
		}
		return written;
	}

	@Override
	public InputStream open(String relativeAddress) {
		try {
			return Files.newInputStream(resolve(relativeAddress));
		} catch (IOException e) {
			throw new MediaRejectedException(MediaRejectedException.Reason.STORAGE_ERROR);
		}
	}

	@Override
	public void delete(String relativeAddress) {
		deleteQuietly(resolve(relativeAddress));
	}

	private Path resolve(String relativeAddress) {
		Path target = root.resolve(relativeAddress).normalize();
		if (!target.startsWith(root)) {
			throw new MediaRejectedException(MediaRejectedException.Reason.STORAGE_ERROR,
					"relative address escapes the storage root");
		}
		return target;
	}

	/** 尽力回滚；失败只留孤儿文件 + ERROR 日志（spec §媒体与存储，本期不做孤儿清理）。 */
	private void deleteQuietly(Path target) {
		try {
			Files.deleteIfExists(target);
		} catch (IOException e) {
			log.error("Failed to delete media file {} during rollback; an orphan file may remain", target, e);
		}
	}
}
