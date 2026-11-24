import React, { useState } from 'react';
import { Link, useSearchParams } from 'react-router-dom';
import { Eyebrow, CountPill } from '../../../shared/ui';
import { cn } from '../../../lib/cn';

export const LegalView: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const docParam = searchParams.get('doc') || 'terms';
  const [activeDoc, setActiveDoc] = useState<'terms' | 'privacy'>(
    docParam === 'privacy' ? 'privacy' : 'terms'
  );

  const switchDoc = (doc: 'terms' | 'privacy') => {
    setActiveDoc(doc);
    setSearchParams({ doc });
  };

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">法律文档与规则</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Compliance</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            平台规则与隐私政策
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            我们致力于保障读者的数字知情权、个人信息安全与优质创作环境。
          </p>
        </div>
        <CountPill>生效时间：2026 年 11 月</CountPill>
      </div>

      {/* 双栏布局：左侧吸顶导航，右侧正文 */}
      <div className="grid grid-cols-1 lg:grid-cols-[calc(var(--spacing)*240)_minmax(0,1fr)] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*64)] py-[calc(var(--spacing)*38)] items-start">
        <aside className="lg:sticky lg:top-[calc(var(--spacing)*96)] grid gap-[calc(var(--spacing)*8)] select-none">
          <h2 className="text-lg font-bold text-ink mb-[calc(var(--spacing)*8)]">文档目录</h2>
          <button
            type="button"
            onClick={() => switchDoc('terms')}
            className={cn(
              'min-h-[calc(var(--spacing)*44)] px-[calc(var(--spacing)*16)] rounded-[calc(var(--spacing)*10)] text-left text-sm font-semibold transition-colors cursor-pointer',
              activeDoc === 'terms'
                ? 'border border-border-subtle bg-surface text-accent shadow-sm'
                : 'text-ink-secondary hover:bg-surface-hover hover:text-ink'
            )}
          >
            用户服务协议
          </button>
          <button
            type="button"
            onClick={() => switchDoc('privacy')}
            className={cn(
              'min-h-[calc(var(--spacing)*44)] px-[calc(var(--spacing)*16)] rounded-[calc(var(--spacing)*10)] text-left text-sm font-semibold transition-colors cursor-pointer',
              activeDoc === 'privacy'
                ? 'border border-border-subtle bg-surface text-accent shadow-sm'
                : 'text-ink-secondary hover:bg-surface-hover hover:text-ink'
            )}
          >
            隐私与信息保护政策
          </button>

          <p className="mt-[calc(var(--spacing)*16)] pt-[calc(var(--spacing)*16)] border-t border-border-subtle text-2xs text-ink-tertiary leading-relaxed">
            如对上述条款有任何疑问，可联系法务邮箱 legal@zhijian.me
          </p>
        </aside>

        {/* 法律文档正文 */}
        <div className="article-prose max-w-[72ch] text-sm sm:text-base leading-relaxed text-ink-secondary">
          {activeDoc === 'terms' ? (
            <section className="space-y-[calc(var(--spacing)*24)]">
              <h2 className="text-2xl sm:text-3xl font-bold text-ink mb-[calc(var(--spacing)*4)]">
                知间内容平台用户服务协议
              </h2>
              <p className="text-xs text-ink-tertiary pb-[calc(var(--spacing)*16)] border-b border-border-subtle">
                最后更新：2026 年 11 月 01 日 · 适用所有知间访问者及注册用户
              </p>

              <h3 className="text-lg font-bold text-ink">1. 服务宗旨与平台定位</h3>
              <p>
                知间（以下简称“本平台”）致力于向读者提供专注、高质量的慢读体验与长文观点。用户在浏览、阅读、评论、订阅或注册使用本平台服务时，即视为同意遵守本协议。
              </p>

              <h3 className="text-lg font-bold text-ink">2. 用户权利与使用规范</h3>
              <p>
                用户有权在遵守相关法律法规的前提下阅读全站公开内容、使用收藏夹与订阅服务。用户不得利用本平台从事任何网络攻击、爬取未授权数据、传播侵权内容或滥发营销评论。
              </p>

              <h3 className="text-lg font-bold text-ink">3. 知识产权与版权保护</h3>
              <p>
                知间刊载的所有文字、插画、排版设计及商标均为知间平台或原作者合法拥有。未经事先书面授权，任何组织或个人不得以商业营利为目的进行转载、镜像或衍生开发。
              </p>

              <h3 className="text-lg font-bold text-ink">4. 协议修改与终止</h3>
              <p>
                知间保留随时更新本协议条款的权利。更新后的条款一旦在页面公布即发生法律效力，我们将通过站内通知或邮件形式提醒用户关键条款的变更。
              </p>
            </section>
          ) : (
            <section className="space-y-[calc(var(--spacing)*24)]">
              <h2 className="text-2xl sm:text-3xl font-bold text-ink mb-[calc(var(--spacing)*4)]">
                知间隐私与个人信息保护政策
              </h2>
              <p className="text-xs text-ink-tertiary pb-[calc(var(--spacing)*16)] border-b border-border-subtle">
                最后更新：2026 年 11 月 01 日 · 适用所有个人信息处理场景
              </p>

              <h3 className="text-lg font-bold text-ink">1. 我们如何收集与使用信息</h3>
              <p>
                我们坚持最小化采集原则。当你浏览网页时，我们仅收集基本的访问日志以保障站点安全；当你自愿订阅周刊时，我们仅收集你的电子邮箱地址，用于周刊投递。
              </p>

              <h3 className="text-lg font-bold text-ink">2. Cookie 与本地存储的使用</h3>
              <p>
                知间仅使用 LocalStorage 记录你的浅色/深色主题外观偏好，以及在本地保存阅读历史与收藏夹，绝不植入任何用于跨站追踪第三方广告的追踪器。
              </p>

              <h3 className="text-lg font-bold text-ink">3. 信息共享与披露</h3>
              <p>
                我们绝不会向任何第三方数据经纪商出售、出租或共享用户的个人信息。在法定义务要求（如司法协助）之外，你的个人信息将被严格保密。
              </p>

              <h3 className="text-lg font-bold text-ink">4. 你的信息管理权利</h3>
              <p>
                你随时有权在邮件周刊底部点击“退订”停止邮件接收，或在个人中心申请注销账号并永久擦除关联的所有用户数据。
              </p>
            </section>
          )}
        </div>
      </div>
    </div>
  );
};
