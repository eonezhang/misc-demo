# 02: 建站点与站点开关

**What to build:** `SUPER_ADMIN` 用站点标识和名称两个字段创建一个 `Site`，列出全部站点，并停用其中任意一个。公开接口路径带上站点判别段，站点的开关直接决定它的前台是否存在。这是跨站点隔离语义第一次真正生效。

**Blocked by:** 01 走通的骨架 — 平台超管出生并登录

**Status:** ready-for-agent

- [ ] `POST /api/admin/sites` 只需 `siteCode` 与名称即可建立站点；两者之外均可后补
- [ ] `siteCode` 全局唯一，重复创建被拒并返回带错误码的 problem+json
- [ ] `GET /api/admin/sites` 列出全部站点及其启停状态
- [ ] `PATCH /api/admin/sites/{siteCode}` 可停用与重新启用；本期不存在站点物理删除
- [ ] 公开接口路径形如 `/api/public/sites/{siteCode}/...`，站点标识缺失的请求不被受理
- [ ] 已停用站点的全部公开接口返回 404，而非 403 或空集合
- [ ] 只有 `SUPER_ADMIN` 能建立与停用站点；`site:create` 与 `site:disable` 无法被授予任何站点内 `Role`（代码层面的硬约束，测试断言试图授予时失败）
- [ ] 站点不存在与站点已停用在公开接口上表现一致（都是 404，不泄露停用事实）
