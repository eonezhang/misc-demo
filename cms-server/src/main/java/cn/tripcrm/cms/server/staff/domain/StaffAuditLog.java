package cn.tripcrm.cms.server.staff.domain;

import java.time.Instant;

/**
 * 一条账号/登录留痕。actor 与 subject 的用户名做快照：登录失败时账号可能根本不存在，
 * 账号停用后也必须能还原"当时是谁"。不记录密码、散列或请求体。
 */
public record StaffAuditLog(Long id, StaffAuditEventType eventType, Long actorStaffAccountId,
		String actorUsername, Long subjectStaffAccountId, String subjectUsername, String clientIp,
		String detail, Instant occurredAt) {
}
