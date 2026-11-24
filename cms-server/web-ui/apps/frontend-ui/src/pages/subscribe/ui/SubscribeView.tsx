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
    <div className="w-[min(calc(100%-48px),1200px)] mx-auto py-[46px] pb-[80px]">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[10px] text-xs text-ink-tertiary mb-[30px] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">邮件订阅</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[24px] pb-[34px] border-b border-border-subtle">
        <div>
          <Eyebrow>Newsletter</Eyebrow>
          <h1 className="text-3xl sm:text-4xl lg:text-[42px] font-extrabold text-ink mb-[10px] tracking-tight">
            知间邮件周刊
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            把值得读的内容直接寄到你的收件箱，无需频繁打开应用，留出完整的沉浸时间。
          </p>
        </div>
        <CountPill>免费订阅 · 随心退订</CountPill>
      </div>

      {/* 订阅主体双栏 */}
      <div className="grid grid-cols-1 lg:grid-cols-[minmax(0,1fr)_340px] gap-[36px] lg:gap-[48px] py-[38px] items-start">
        {/* 左侧订阅卡片 */}
        <div className="p-[28px] sm:p-[36px] rounded-[22px] border border-border-subtle bg-surface shadow-e2">
          {isSubscribed ? (
            <div className="p-6 rounded-[16px] bg-aux-mint text-aux-mint-ink border border-transparent flex items-start gap-4">
              <MailCheck className="size-6 shrink-0 mt-0.5" />
              <div>
                <strong className="block text-base font-bold text-ink mb-1">
                  当前已订阅知间周刊
                </strong>
                <p className="text-xs text-ink-secondary mb-3">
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
            <form onSubmit={handleSubscribe} className="space-y-[24px]">
              {/* 频次选择 */}
              <div>
                <label className="block text-sm font-bold text-ink mb-3">
                  选择接收频次
                </label>
                <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
                  {[
                    { id: 'weekly', title: '周五慢读', desc: '每周五下午寄出，伴你度过周末' },
                    { id: 'daily', title: '每日晨报', desc: '工作日早 8 点，提炼一篇精选' },
                    { id: 'monthly', title: '月度合辑', desc: '月末总结，全月必读精华' },
                  ].map(item => (
                    <div
                      key={item.id}
                      onClick={() => setFrequency(item.id as any)}
                      className={cn(
                        'p-3.5 rounded-[12px] border cursor-pointer transition-all duration-150 flex flex-col justify-between',
                        frequency === item.id
                          ? 'border-accent bg-aux-pink/70 shadow-sm'
                          : 'border-border-subtle bg-surface hover:border-border-strong'
                      )}
                    >
                      <strong className="text-sm font-bold text-ink block mb-1">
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
                <label className="block text-sm font-bold text-ink mb-3">
                  感兴趣的内容方向（可多选）
                </label>
                <div className="flex flex-wrap gap-2">
                  {['城市漫游', '文化现场', '科技观察', '生活方式'].map(topic => {
                    const isChecked = topics.includes(topic);
                    return (
                      <button
                        key={topic}
                        type="button"
                        onClick={() => toggleTopic(topic)}
                        className={cn(
                          'inline-flex items-center gap-1.5 min-h-[36px] px-4 rounded-full text-xs font-medium border cursor-pointer transition-colors',
                          isChecked
                            ? 'border-accent bg-accent text-on-accent font-bold'
                            : 'border-border-subtle bg-surface text-ink hover:border-border-strong'
                        )}
                      >
                        {isChecked && <Check className="size-3.5" strokeWidth={2.5} />}
                        <span>{topic}</span>
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* 邮箱地址 */}
              <div>
                <label htmlFor="subEmail" className="block text-sm font-bold text-ink mb-2">
                  电子邮箱地址 *
                </label>
                <input
                  id="subEmail"
                  type="email"
                  required
                  placeholder="your.name@example.com"
                  value={email}
                  onChange={e => setEmail(e.target.value)}
                  className="w-full h-[48px] px-4 rounded-[11px] border border-border-input bg-input text-ink text-sm outline-none"
                />
              </div>

              <button
                type="submit"
                className={`${buttonClass('primary')} w-full min-h-[46px]`}
              >
                确认并开通订阅
              </button>
            </form>
          )}
        </div>

        {/* 右侧权益保障侧栏 */}
        <aside className="grid gap-[16px] select-none">
          <div className="p-[26px] rounded-[18px] border border-border-subtle bg-surface shadow-e1">
            <h2 className="text-lg font-bold text-ink mb-2">知间邮件承诺</h2>
            <p className="text-xs text-ink-secondary leading-relaxed mb-4">
              我们像对待印刷物一样认真排版每一封邮件。
            </p>
            <ul className="list-none p-0 m-0 space-y-3 text-xs">
              <li className="flex items-start gap-2">
                <span className="size-2 rounded-full bg-accent mt-1 shrink-0" />
                <span className="text-ink-secondary">
                  <strong className="text-ink font-bold block">编辑严选，零广告</strong>
                  仅包含纯粹的长文与书卷编排，绝无任何商业弹窗或推销信息。
                </span>
              </li>
              <li className="flex items-start gap-2">
                <span className="size-2 rounded-full bg-accent mt-1 shrink-0" />
                <span className="text-ink-secondary">
                  <strong className="text-ink font-bold block">格式适配，沉浸阅读</strong>
                  完美兼容 Apple Mail、Gmail 及各类主流客户端深浅色模式。
                </span>
              </li>
              <li className="flex items-start gap-2">
                <span className="size-2 rounded-full bg-accent mt-1 shrink-0" />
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
