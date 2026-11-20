export interface AuditLogItem {
  id: number;
  eventType: string;
  siteCode: string | null;
  operatorUsername: string;
  subjectUsername: string | null;
  clientIp: string;
  occurredAt: string;
}

export interface AuditLogQuery {
  siteCode?: string;
  eventType?: string;
  operatorUsername?: string;
  from?: string;
  to?: string;
  page?: number;
  size?: number;
}

export interface AuditLogFilters {
  siteCode: string;
  eventType: string;
  operator: string;
}
