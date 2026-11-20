// 站点角色编码 → 中文名称；未知编码原样返回
const SITE_ROLE_LABELS: Record<string, string> = {
  ADMIN: '站点管理员',
  EDITOR: '编辑',
  AUDITOR: '审核员',
};

export function roleLabel(role: string | null | undefined): string {
  if (!role) return '成员';
  return SITE_ROLE_LABELS[role] ?? role;
}
