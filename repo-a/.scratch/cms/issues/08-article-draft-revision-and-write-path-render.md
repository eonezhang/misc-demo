# 08: 文章草稿与两份状态 + 写路径渲染

**What to build:** EDITOR 建立一篇 `Article`（只填标题也能存下），在自己的 `Revision` 里写 `Summary`、`Body`、`CoverImage`、SEO 字段、`AccessPolicy`，挂 `Column` 与 `Tag`，引用 `MediaAsset`。保存时完成 Markdown→HTML 渲染与净化并把两者一起入库（ADR-0003），HTML 中的媒体保持 `media://` 占位。`Article` 的 `PublicationState` 与 `Revision` 的 `ReviewState` 从此是两个彼此独立的字段。审核动作在工单 09，上线在工单 10。

**Blocked by:** 03 站点配置十二个键与变更留痕, 05 栏目树与公开导航, 06 标签词表与归一化, 07 媒体上传与缩略图

**Status:** ready-for-agent

- [ ] 新建文章只需标题即可存为草稿；`PublicationState` 为未上线，`ReviewState` 为草稿
- [ ] EDITOR 只能修改自己创建的草稿；改他人草稿被拒（他可经由 `article:readAny` 看到标题但不能改）
- [ ] 每篇文章同时最多一份 Revision：不存在两份并行编辑中的内容
- [ ] 更新携带 `expectedVersion`，被他人改过时返回 409 且响应含对方版本号与最后修改人；无自动合并
- [ ] slug 由人工填写，4–80 字符且必须匹配"小写字母数字与连字符"的规则，站点内唯一，DELETED 文章释放的 slug 可复用
- [ ] 标题 ≤200、正文 Markdown ≤100000、摘要长度上限读自站点配置（默认 500），Summary 为纯文本
- [ ] 正文保存时渲染并净化，Markdown 与 HTML 两个字段同时入库；净化产物允许 video/audio/source/img，剥离 script/style/on* 事件属性，禁 iframe
- [ ] 图片语法 `![alt](media://<id>)` 与音视频指令块渲染后仍在 HTML 里保持 `media://` 占位形式，不含任何绝对地址
- [ ] 挂标签时归一化复用生效；标签数量超过本站配置上限时报错并说明上限，绝不静默截断；允许 0 个标签
- [ ] `AccessPolicy` 默认 FREE，可置 SUBSCRIBED；`CoverImage` 可空
- [ ] SEO 四项可填且有长度上限（标题 ≤70、描述 ≤170、关键词最多 10 个且每个 ≤30），留空时兜底规则生效（标题拼站名、描述取摘要截断），兜底模板不作为可配字符串暴露
- [ ] 草稿保存时若正文引用了不存在或已停用的媒体，保存成功但响应带警告，不拒绝
- [ ] 同一文章重复引用同一媒体被允许
