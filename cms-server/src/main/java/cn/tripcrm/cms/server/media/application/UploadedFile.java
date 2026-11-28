package cn.tripcrm.cms.server.media.application;

import java.io.IOException;
import java.io.InputStream;

/** 应用层上传文件入站端口，隔离 Servlet {@code MultipartFile} 框架类型。 */
public interface UploadedFile {

	String originalFilename();

	boolean isEmpty();

	InputStream openStream() throws IOException;
}
