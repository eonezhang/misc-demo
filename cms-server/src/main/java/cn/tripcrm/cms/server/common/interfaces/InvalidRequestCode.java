package cn.tripcrm.cms.server.common.interfaces;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 声明控制器或端点方法在参数校验失败时返回的顶层 {@link cn.tripcrm.cms.server.common.error.ErrorCode#code()}。
 * 启动时会校验声明的编码是否已注册在 {@link cn.tripcrm.cms.server.common.error.ErrorCodeRegistry} 中。
 */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
public @interface InvalidRequestCode {

	String value();
}
