import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Check, MailCheck } from 'lucide-react';
import { Eyebrow, CountPill, showNotice, buttonClass } from '../../../shared/ui';
import { cn } from '../../../lib/cn';

export const SubscribeView: React.FC = () => {
  const [frequency, setFrequency] = useState<'weekly' | 'daily' | 'monthly'>('weekly');
  const [topics, setTopics] = useState<string[]>(['城市漫游', '文化现场', '生活方式']);
  const [email, setEmail] = useState('');
  const [isSubscribed, setIsSubscribed] = useState(false);

  const toggleTopic = (topic: string) => {
    if (topics.includes(topic)) {
      setTopics(topics.filter(t => t !== topic));
    } else {
      setTopics([...topics, topic]);
    }
  };

  const handleSubscribe = (e: React.FormEvent) => {
    e.preventDefault();
    if (!email || !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email)) {
      showNotice('请输入有效的电子邮箱地址');
      return;
    }
    setIsSubscribed(true);
    showNotice(`恭喜！已成功为 ${email} 开通周刊订阅服务。`);
  };

  const handleUnsubscribe = () => {
    setIsSubscribed(false);
    setEmail('');
    showNotice('已退订所有知间邮件通知');
  };

  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">邮件订阅</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>Newsletter</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            知间邮件周刊
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            把值得读的内容直接寄到你的收件箱，无需频繁打开应用，留出完整的沉浸时间。
          </p>
        </div>
        <CountPill>免费订阅 · 随心退订</CountPill>
      </div>

      {/* 订阅主体双栏 */}
      <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_calc(var(--spacing)*340)] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*48)] py-[calc(var(--spacing)*38)] items-start">
        {/* 左侧订阅卡片 */}
        <div className="p-[calc(var(--spacing)*28)] sm:p-[calc(var(--spacing)*36)] rounded-[calc(var(--spacing)*22)] border border-border-subtle bg-surface shadow-e2">
          {isSubscribed ? (
            <div className="p-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*16)] bg-aux-mint text-aux-mint-ink border border-transparent flex items-start gap-[calc(var(--spacing)*16)]">
              <MailCheck className="size-[calc(var(--spacing)*24)] shrink-0 mt-[calc(var(--spacing)*2)]" />
              <div>
                <strong className="block text-base font-bold text-ink mb-[calc(var(--spacing)*4)]">
                  当前已订阅知间周刊
                </strong>
                <p className="text-xs text-ink-secondary mb-[calc(var(--spacing)*12)]">
                  寄送地址：<span className="font-mono font-bold text-ink">{email}</span>
                </p>
                <button
                  type="button"
                  onClick={handleUnsubscribe}
                  className="text-xs font-bold text-danger hover:underline cursor-pointer"
                >
                  退订此邮箱服务
                </button>
              </div>
            </div>
          ) : (
            <form onSubmit={handleSubscribe} className="space-y-[calc(var(--spacing)*24)]">
              {/* 频次选择 */}
              <div>
                <label className="block text-sm font-bold text-ink mb-[calc(var(--spacing)*12)]">
                  选择接收频次
                </label>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-[calc(var(--spacing)*12)]">
                  {[
                    { id: 'weekly', title: '周五慢读', desc: '每周五下午寄出，伴你度过周末' },
                    { id: 'daily', title: '每日晨报', desc: '工作日早 8 点，提炼一篇精选' },
                    { id: 'monthly', title: '月度合辑', desc: '月末总结，全月必读精华' },
                  ].map(item => (
                    <div
                      key={item.id}
                      onClick={() => setFrequency(item.id as any)}
                      className={cn(
                        'p-[calc(var(--spacing)*14)] rounded-[calc(var(--spacing)*12)] border cursor-pointer transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-150 flex flex-col justify-between',
                        frequency === item.id
                          ? 'border-accent bg-aux-pink/70 shadow-sm'
                          : 'border-border-subtle bg-surface hover:border-border-strong'
                      )}
                    >
                      <strong className="text-sm font-bold text-ink block mb-[calc(var(--spacing)*4)]">
                        {item.title}
                      </strong>
                      <small className="text-2xs text-ink-tertiary">
                        {item.desc}
                      </small>
                    </div>
                  ))}
                </div>
              </div>

              {/* 偏好主题 */}
              <div>
                <label className="block text-sm font-bold text-ink mb-[calc(var(--spacing)*12)]">
                  感兴趣的内容方向（可多选）
                </label>
                <div className="flex flex-wrap gap-[calc(var(--spacing)*8)]">
                  {['城市漫游', '文化现场', '科技观察', '生活方式'].map(topic => {
                    const isChecked = topics.includes(topic);
                    return (
                      <button
                        key={topic}
                        type="button"
                        onClick={() => toggleTopic(topic)}
                        className={cn(
                          'inline-flex items-center gap-[calc(var(--spacing)*6)] min-h-[calc(var(--spacing)*36)] px-[calc(var(--spacing)*16)] rounded-full text-xs font-medium border cursor-pointer transition-colors',
                          isChecked
                            ? 'border-accent bg-accent text-on-accent font-bold'
                            : 'border-border-subtle bg-surface text-ink hover:border-border-strong'
                        )}
                      >
                        {isChecked && <Check className="size-[calc(var(--spacing)*14)]" strokeWidth={2.5} />}
                        <span>{topic}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* 邮箱地址 */}
              <div>
                <label htmlFor="subEmail" className="block text-sm font-bold text-ink mb-[calc(var(--spacing)*8)]">
                  电子邮箱地址 *
                </label>
                <input
                  id="subEmail"
                  type="email"
                  required
                  placeholder="your.name@example.com"
                  value={email}
                  onChange={e => setEmail(e.target.value)}
                  className="w-full h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*16)] rounded-[calc(var(--spacing)*11)] border border-border-input bg-input text-ink text-sm "
                />
              </div>

              <button
                type="submit"
                className={`${buttonClass('primary')} w-full min-h-[calc(var(--spacing)*46)]`}
              >
                确认并开通订阅
              </button>
            </form>
          )}
        </div>

        {/* 右侧权益保障侧栏 */}
        <aside className="grid gap-[calc(var(--spacing)*16)] select-none">
          <div className="p-[calc(var(--spacing)*26)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1">
            <h2 className="text-lg font-bold text-ink mb-[calc(var(--spacing)*8)]">知间邮件承诺</h2>
            <p className="text-xs text-ink-secondary leading-relaxed mb-[calc(var(--spacing)*16)]">
              我们像对待印刷物一样认真排版每一封邮件。
            </p>
            <ul className="list-none p-[calc(var(--spacing)*0)] m-[calc(var(--spacing)*0)] space-y-[calc(var(--spacing)*12)] text-xs">
              <li className="flex items-start gap-[calc(var(--spacing)*8)]">
                <span className="size-[calc(var(--spacing)*8)] rounded-full bg-accent mt-[calc(var(--spacing)*4)] shrink-0" />
                <span className="text-ink-secondary">
                  <strong className="text-ink font-bold block">编辑严选，零广告</strong>
                  仅包含纯粹的长文与书卷编排，绝无任何商业弹窗或推销信息。
                </span>
              </li>
              <li className="flex items-start gap-[calc(var(--spacing)*8)]">
                <span className="size-[calc(var(--spacing)*8)] rounded-full bg-accent mt-[calc(var(--spacing)*4)] shrink-0" />
                <span className="text-ink-secondary">
                  <strong className="text-ink font-bold block">格式适配，沉浸阅读</strong>
                  完美兼容 Apple Mail、Gmail 及各类主流客户端深浅色模式。
                </span>
              </li>
              <li className="flex items-start gap-[calc(var(--spacing)*8)]">
                <span className="size-[calc(var(--spacing)*8)] rounded-full bg-accent mt-[calc(var(--spacing)*4)] shrink-0" />
                <span className="text-ink-secondary">
                  <strong className="text-ink font-bold block">一键退订，隐私无忧</strong>
                  每封邮件末尾均提供无条件退订链接，尊重你的自主权。
                </span>
              </li>
            </ul>
          </div>
        </aside>
      </div>
    </div>
  );
};
