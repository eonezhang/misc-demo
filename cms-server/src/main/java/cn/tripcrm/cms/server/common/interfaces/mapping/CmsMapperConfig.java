package cn.tripcrm.cms.server.common.interfaces.mapping;

import org.mapstruct.Builder;
import org.mapstruct.InjectionStrategy;
import org.mapstruct.MapperConfig;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

/**
 * MapStruct 全局配置：Spring 构造器注入、未映射目标字段编译期报错、优先使用记录规范构造器/标准 setter。
 */
@MapperConfig(
		componentModel = MappingConstants.ComponentModel.SPRING,
		injectionStrategy = InjectionStrategy.CONSTRUCTOR,
		unmappedTargetPolicy = ReportingPolicy.ERROR,
		builder = @Builder(disableBuilder = true)
)
public interface CmsMapperConfig {
}
