package cn.tripcrm.cms.server.topic.interfaces;

import cn.tripcrm.cms.server.common.interfaces.validation.OneOf;
import cn.tripcrm.cms.server.topic.domain.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;

public sealed interface TopicRequests permits TopicRequests.Save,TopicRequests.Submit,TopicRequests.Review,TopicRequests.Withdraw {
	record Save(Long expectedVersion,String title,String slug,String summary,Long coverMediaId,TopicPresentation presentation,List<Section> sections,TopicSeoMetadata seo) implements TopicRequests {}
	record Submit(@NotNull Long expectedVersion,String note) implements TopicRequests {}
	record Review(@NotNull Long expectedVersion,@NotBlank @OneOf(values={"APPROVE","REJECT"},ignoreCase=false,message="{validation.UNKNOWN_DECISION}") String decision,Instant publishAt,String reason) implements TopicRequests {}
	record Withdraw(long expectedVersion,@NotBlank String reason) implements TopicRequests {}
}
