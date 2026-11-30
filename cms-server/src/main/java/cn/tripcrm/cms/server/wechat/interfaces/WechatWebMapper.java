package cn.tripcrm.cms.server.wechat.interfaces;

import cn.tripcrm.cms.server.common.interfaces.mapping.CmsMapperConfig;
import cn.tripcrm.cms.server.wechat.application.dto.WechatAccountView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatArticleStatusView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatDraftSyncCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatImportCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatJobView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemoteArticleView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatRemoteDetailView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatPreviewCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatPreviewView;
import cn.tripcrm.cms.server.wechat.application.dto.WechatPublicationCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatSettingsCommand;
import cn.tripcrm.cms.server.wechat.application.dto.WechatVerificationView;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatAccountResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatAccountSettingsRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatArticleStatusResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatDraftSyncRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatImportRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatJobResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatRemoteArticleResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatRemoteDetailResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatPreviewRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatPreviewResponse;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatPublicationRequest;
import cn.tripcrm.cms.server.wechat.interfaces.dto.WechatVerificationResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/** 控制器层唯一映射点：HTTP DTO 与应用读模型/命令互转。 */
@Mapper(config = CmsMapperConfig.class)
public interface WechatWebMapper {

	WechatSettingsCommand toCommand(WechatAccountSettingsRequest request);

	WechatPreviewCommand toCommand(WechatPreviewRequest request);

	WechatDraftSyncCommand toCommand(WechatDraftSyncRequest request);

	WechatPublicationCommand toCommand(WechatPublicationRequest request);

	WechatImportCommand toCommand(WechatImportRequest request);

	WechatRemoteArticleResponse toResponse(WechatRemoteArticleView view);

	WechatRemoteDetailResponse toResponse(WechatRemoteDetailView view);

	WechatAccountResponse toResponse(WechatAccountView view);

	WechatVerificationResponse toResponse(WechatVerificationView view);

	WechatJobResponse toResponse(WechatJobView view);

	WechatPreviewResponse toResponse(WechatPreviewView view);

	WechatPreviewResponse.CoverView toCoverView(WechatPreviewView.CoverView view);

	WechatPreviewResponse.ImageView toImageView(WechatPreviewView.ImageView view);

	WechatPreviewResponse.IssueView toIssueView(WechatPreviewView.IssueView view);

	WechatArticleStatusResponse toResponse(WechatArticleStatusView view);

	WechatArticleStatusResponse.LinkView toLinkView(WechatArticleStatusView.LinkView view);

	WechatArticleStatusResponse.CapabilitiesView toCapabilitiesView(
			WechatArticleStatusView.CapabilitiesView view);
}
