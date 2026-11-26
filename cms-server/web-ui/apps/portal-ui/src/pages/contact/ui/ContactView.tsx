import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Mail, BookOpen, Handshake, ChevronDown } from 'lucide-react';
import { Eyebrow, CountPill, showNotice, buttonClass } from '../../../shared/ui';

export const ContactView: React.FC = () => {
  const [form, setForm] = useState({
    name: '',
    email: '',
    topic: 'reader',
    message: '',
  });
  const [isSubmitting, setIsSubmitting] = useState(false);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!form.name || !form.email || !form.message) {
      showNotice('请完整填写表单所有必填字段');
      return;
    }
    setIsSubmitting(true);
    setTimeout(() => {
      setIsSubmitting(false);
      showNotice('感谢你的来信！编辑部通常会在 2 个工作日内回复。');
      setForm({ name: '', email: '', topic: 'reader', message: '' });
    }, 600);
  };

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">联系我们</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Get in touch</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            联系知间
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            无论是读者反馈、稿件投稿，还是栏目合作，我们都期待听到你的声音。
          </p>
        </div>
        <CountPill>随时为你回复</CountPill>
      </div>

      {/* 联系卡片与表单 */}
      <div className="grid grid-cols-1 lg:grid-cols-[0.9fr_1.1fr] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*48)] py-[calc(var(--spacing)*38)] items-start">
        {/* 联系方式卡片组 */}
        <div className="grid gap-[calc(var(--spacing)*16)]">
          <div className="p-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1">
            <div className="flex items-center gap-[calc(var(--spacing)*8)] mb-[calc(var(--spacing)*8)]">
              <Mail className="size-[calc(var(--spacing)*20)] text-accent" />
              <h2 className="text-lg font-bold text-ink">读者来信</h2>
            </div>
            <p className="text-sm text-ink-secondary mb-[calc(var(--spacing)*12)] leading-relaxed">
              关于文章阅读体验、选题建议或字句勘误，欢迎直接写信给我们。
            </p>
            <strong className="text-sm text-accent font-mono">reader@zhijian.me</strong>
          </div>

          <div className="p-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1">
            <div className="flex items-center gap-[calc(var(--spacing)*8)] mb-[calc(var(--spacing)*8)]">
              <BookOpen className="size-[calc(var(--spacing)*20)] text-accent" />
              <h2 className="text-lg font-bold text-ink">投稿与专栏合作</h2>
            </div>
            <p className="text-sm text-ink-secondary mb-[calc(var(--spacing)*12)] leading-relaxed">
              如果你擅长城市观察、慢生活记录或文化评论，欢迎将作品大纲寄往编辑部。
            </p>
            <strong className="text-sm text-accent font-mono">editor@zhijian.me</strong>
          </div>

          <div className="p-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1">
            <div className="flex items-center gap-[calc(var(--spacing)*8)] mb-[calc(var(--spacing)*8)]">
              <Handshake className="size-[calc(var(--spacing)*20)] text-accent" />
              <h2 className="text-lg font-bold text-ink">商务与品牌共创</h2>
            </div>
            <p className="text-sm text-ink-secondary mb-[calc(var(--spacing)*12)] leading-relaxed">
              我们仅与倡导可持续生活、有温度的文化品牌开展深度定制与特别策划。
            </p>
            <strong className="text-sm text-accent font-mono">partner@zhijian.me</strong>
          </div>
        </div>

        {/* 留言表单 */}
        <div className="px-[var(--spacing-20)] py-[var(--spacing-24)] sm:p-[calc(var(--spacing)*36)] rounded-[calc(var(--spacing)*18)] sm:rounded-[calc(var(--spacing)*22)] border border-border-subtle bg-surface shadow-e3">
          <h2 className="text-2xl font-bold text-ink mb-[calc(var(--spacing)*6)]">发送反馈</h2>
          <p className="text-sm text-ink-secondary mb-[calc(var(--spacing)*24)]">
            填写以下信息，我们的编辑将尽快阅读并给予反馈。
          </p>

          <form onSubmit={handleSubmit} className="space-y-[calc(var(--spacing)*18)]">
            <div>
              <label htmlFor="contactName" className="block text-md font-semibold text-ink mb-[var(--spacing-8)]">
                你的称呼 *
              </label>
              <input
                id="contactName"
                name="name"
                type="text"
                autoComplete="name"
                required
                value={form.name}
                onChange={e => setForm({ ...form, name: e.target.value })}
                placeholder="例如：陈读者"
                className="w-full h-[var(--input-height-lg)] px-[var(--input-padding-x)] rounded-[var(--button-radius)] border border-border-input bg-input text-ink text-md placeholder:text-ink-placeholder"
              />
            </div>

            <div>
              <label htmlFor="contactEmail" className="block text-md font-semibold text-ink mb-[var(--spacing-8)]">
                联系邮箱 *
              </label>
              <input
                id="contactEmail"
                name="email"
                type="email"
                autoComplete="email"
                spellCheck={false}
                required
                value={form.email}
                onChange={e => setForm({ ...form, email: e.target.value })}
                placeholder="例如：reader@example.com"
                className="w-full h-[var(--input-height-lg)] px-[var(--input-padding-x)] rounded-[var(--button-radius)] border border-border-input bg-input text-ink text-md placeholder:text-ink-placeholder"
              />
            </div>

            <div>
              <label htmlFor="contactTopic" className="block text-md font-semibold text-ink mb-[var(--spacing-8)]">
                咨询类型 *
              </label>
              <select
                id="contactTopic"
                name="topic"
                value={form.topic}
                onChange={e => setForm({ ...form, topic: e.target.value })}
                className="w-full h-[var(--input-height-lg)] px-[var(--input-padding-x)] rounded-[var(--button-radius)] border border-border-input bg-input text-ink text-md cursor-pointer"
              >
                <option value="reader">读者反馈与勘误</option>
                <option value="submission">文章投稿与作品推荐</option>
                <option value="business">品牌与商务合作</option>
                <option value="other">其他事项咨询</option>
              </select>
            </div>

            <div>
              <label htmlFor="contactMessage" className="block text-md font-semibold text-ink mb-[var(--spacing-8)]">
                详细内容 *
              </label>
              <textarea
                id="contactMessage"
                name="message"
                required
                rows={4}
                value={form.message}
                onChange={e => setForm({ ...form, message: e.target.value })}
                placeholder="请详细描述你的建议、想法或合作意向…"
                className="w-full min-h-[calc(var(--spacing)*120)] px-[var(--input-padding-x)] py-[var(--spacing-12)] rounded-[var(--button-radius)] border border-border-input bg-input text-ink text-md placeholder:text-ink-placeholder resize-y leading-relaxed"
              />
            </div>

            <button
              type="submit"
              disabled={isSubmitting}
              className={`${buttonClass('primary')} w-full`}
            >
              {isSubmitting ? '正在提交…' : '发送留言'}
            </button>
          </form>
        </div>
      </div>

      {/* FAQ 常见问题手风琴 */}
      <section className="py-[calc(var(--spacing)*48)] border-t border-border-subtle" aria-labelledby="faqTitle">
        <div className="mb-[calc(var(--spacing)*28)]">
          <Eyebrow>FAQ</Eyebrow>
          <h2 id="faqTitle" className="text-2xl sm:text-3xl font-bold text-ink">
            常见问题解答
          </h2>
        </div>

        <div className="border-t border-border-subtle divide-y divide-border-subtle">
          {[
            {
              q: '知间的内容是如何筛选与审核的？',
              a: '所有收录文章均由知间编辑部自主采写或特约撰稿人提供，坚持事实核查、原创性评估与慢读价值审核，杜绝 AI 批量洗稿或营销软文。',
            },
            {
              q: '投稿需要满足哪些要求？',
              a: '建议字数在 2,000 ~ 5,000 字之间，聚焦城市、文化、科技哲学或生活方式方向。请附上作者简短简介及既往代表作品链接。',
            },
            {
              q: '邮件订阅包含哪些内容？会不会产生打扰？',
              a: '知间每周仅在周五下午发送一封精选周刊，绝不发送突发营销推送，并且邮件底部始终附有一键退订入口，保护你的邮箱清爽。',
            },
            {
              q: '文章是否允许第三方平台转载？',
              a: '非商业用途的个人分享欢迎附带原始出处及链接；商业转载或机构衍生使用需事先获得作者与知间编辑部的书面授权。',
            },
          ].map((item, idx) => (
            <details key={idx} className="group py-[calc(var(--spacing)*16)]">
              <summary className="flex items-center justify-between cursor-pointer list-none font-bold text-base text-ink hover:text-accent transition-colors select-none py-[calc(var(--spacing)*4)]">
                <span>{item.q}</span>
                <ChevronDown className="size-[calc(var(--spacing)*20)] text-ink-secondary group-open:rotate-180 transition-transform duration-200" aria-hidden="true" />
              </summary>
              <p className="mt-[calc(var(--spacing)*12)] text-sm text-ink-secondary leading-relaxed max-w-3xl">
                {item.a}
              </p>
            </details>
          ))}
        </div>
      </section>
    </div>
  );
};
