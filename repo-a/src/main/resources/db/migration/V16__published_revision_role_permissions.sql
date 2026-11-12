-- 工单 16：已发布文章更新的预约作废权限默认授予 AUDITOR。
insert into role_permission (role, permission) values
    ('AUDITOR', 'article:cancelScheduledPublication')
on conflict (role, permission) do nothing;
