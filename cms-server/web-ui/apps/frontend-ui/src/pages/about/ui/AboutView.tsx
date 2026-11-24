import React from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, CountPill } from '../../../shared/ui';
import { AUTHORS } from '../../../entities/content/model/contentData';
import { cn } from '../../../lib/cn';

const teamMembers = Object.values(AUTHORS);

const avatarTones: Record<string, string> = {
  amber: 'bg-aux-apricot text-aux-apricot-ink',
  coral: 'bg-aux-pink text-aux-pink-ink',
  blue: 'bg-aux-blue text-aux-blue-ink',
  green: 'bg-aux-mint text-aux-mint-ink',
};

export const AboutView: React.FC = () => {
  return (
    <div className="shell page-shell">
      {/* 面包屑 */}
      <nav className="flex items-center gap-[calc(var(--spacing)*10)] text-xs text-ink-tertiary mb-[calc(var(--spacing)*30)] select-none" aria-label="面包屑">
        <Link to="/" className="hover:text-accent transition-colors">首页</Link>
        <span>/</span>
        <span className="text-ink font-medium">关于知间</span>
      </nav>

      {/* 头部标题 */}
      <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-[calc(var(--spacing)*24)] pb-[calc(var(--spacing)*34)] border-b border-border-subtle">
        <div>
          <Eyebrow>About us</Eyebrow>
          <h1 className="text-fluid-1 font-bold text-ink mb-[calc(var(--spacing)*10)] tracking-tight">
            关于知间
          </h1>
          <p className="text-sm sm:text-base text-ink-secondary max-w-xl leading-relaxed">
            把值得读的内容，留给愿意慢下来的人。
          </p>
        </div>
        <CountPill>创刊于 2026</CountPill>
      </div>

      {/* 理念介绍与数据看板 */}
      <section className="py-[calc(var(--spacing)*48)] border-b border-border-subtle grid grid-cols-1 lg:grid-cols-[1.2fr_0.8fr] gap-[calc(var(--spacing)*36)] lg:gap-[calc(var(--spacing)*56)] items-start">
        <div className="space-y-[calc(var(--spacing)*18)] text-sm sm:text-base text-ink-secondary leading-relaxed">
          <Eyebrow>Our ethos</Eyebrow>
          <h2 className="text-2xl sm:text-3xl font-bold text-ink leading-snug">
            在快节奏的信息流里，找回阅读的自律与平静
          </h2>
          <p>
            知间创立于 2026 年，是一个聚焦城市漫游、慢生活方式、文化现场与科技反思的独立数字读物平台。
          </p>
          <p>
            我们拒绝标题党与情绪刺激，坚持长文写作与审慎编辑。每一篇收录的文章，都经过编辑部的研读与求证，期望给读者带来切实的心智启发或生活平静。
          </p>
          <p>
            在这里，你可以随时开始一段不赶时间的阅读之旅，也可以通过邮件订阅，在周末收到一份纯净的慢读便签。
          </p>
        </div>

        {/* 统计指标卡片 */}
        <div className="p-[calc(var(--spacing)*28)] rounded-[calc(var(--spacing)*20)] bg-aux-mint text-ink border border-transparent shadow-sm">
          <span className="text-xs font-bold text-aux-mint-ink uppercase tracking-wider block mb-[calc(var(--spacing)*4)]">
            平台数据
          </span>
          <h3 className="text-xl font-bold text-ink mb-[calc(var(--spacing)*16)]">持续记录的成长</h3>
          <div className="grid grid-cols-2 gap-[calc(var(--spacing)*16)] my-[calc(var(--spacing)*16)]">
            <div className="p-[calc(var(--spacing)*12)] bg-surface/80 rounded-xl">
              <strong className="block text-2xl sm:text-3xl font-extrabold text-ink tabular-nums">36</strong>
              <span className="text-xs text-ink-tertiary">精选专题栏目</span>
            </div>
            <div className="p-[calc(var(--spacing)*12)] bg-surface/80 rounded-xl">
              <strong className="block text-2xl sm:text-3xl font-extrabold text-ink tabular-nums">1,280+</strong>
              <span className="text-xs text-ink-tertiary">持续收录长文</span>
            </div>
            <div className="p-[calc(var(--spacing)*12)] bg-surface/80 rounded-xl">
              <strong className="block text-2xl sm:text-3xl font-extrabold text-ink tabular-nums">48k+</strong>
              <span className="text-xs text-ink-tertiary">周刊订阅读者</span>
            </div>
            <div className="p-[calc(var(--spacing)*12)] bg-surface/80 rounded-xl">
              <strong className="block text-2xl sm:text-3xl font-extrabold text-ink tabular-nums">99.2%</strong>
              <span className="text-xs text-ink-tertiary">无广告干扰率</span>
            </div>
          </div>
          <p className="text-xs text-ink-secondary leading-relaxed mt-[calc(var(--spacing)*8)]">
            每一篇被完整阅读的文章，都在对抗信息的浮躁与虚无。
          </p>
        </div>
      </section>

      {/* 办刊原则 */}
      <section className="py-[calc(var(--spacing)*48)] border-b border-border-subtle" aria-labelledby="principlesTitle">
        <div className="mb-[calc(var(--spacing)*28)]">
          <Eyebrow>Core values</Eyebrow>
          <h2 id="principlesTitle" className="text-2xl sm:text-3xl font-bold text-ink">
            三项核心准则
          </h2>
        </div>
        <div className="grid grid-cols-1 md:grid-cols-3 gap-[calc(var(--spacing)*16)]">
          {[
            {
              num: '01',
              title: '为注意力负责',
              desc: '不使用耸动标题，不设计信息陷阱。页面无侵入性弹窗，所有版式均以沉浸阅读为第一优先级。',
            },
            {
              num: '02',
              title: '记录具体与真实',
              desc: '关注普通人的日常生活经验与真实空间，拒绝空洞的说教与宏大叙事，在细微之处发现力量。',
            },
            {
              num: '03',
              title: '留白与长线陪伴',
              desc: '不过度追求发稿频率，鼓励读者读完即走。好的读物不是绑架时间，而是为读者留下更多思考的空间。',
            },
          ].map(p => (
            <div key={p.num} className="p-[calc(var(--spacing)*26)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1">
              <span className="text-xs font-bold text-accent tracking-wider block mb-[calc(var(--spacing)*8)]">{p.num} · 准则</span>
              <h3 className="text-lg font-bold text-ink mb-[calc(var(--spacing)*8)]">{p.title}</h3>
              <p className="text-sm text-ink-secondary leading-relaxed">{p.desc}</p>
            </div>
          ))}
        </div>
      </section>

      {/* 编委会成员 */}
      <section className="py-[calc(var(--spacing)*48)]" aria-labelledby="teamTitle">
        <div className="flex items-end justify-between gap-[calc(var(--spacing)*16)] mb-[calc(var(--spacing)*28)]">
          <div>
            <Eyebrow>Editorial staff</Eyebrow>
            <h2 id="teamTitle" className="text-2xl sm:text-3xl font-bold text-ink">
              编辑团队
            </h2>
          </div>
          <span className="text-xs text-ink-tertiary">专业专注的创作伙伴</span>
        </div>
        <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-[calc(var(--spacing)*16)]">
          {teamMembers.map(m => (
            <Link
              key={m.id}
              to={`/author/${m.id}`}
              className="group p-[calc(var(--spacing)*24)] rounded-[calc(var(--spacing)*18)] border border-border-subtle bg-surface shadow-e1 hover:-translate-y-[calc(var(--spacing)*2)] transition-[transform,border-color,color] flex flex-col items-start select-none"
            >
              <div
                className={cn(
                  'size-[calc(var(--spacing)*54)] rounded-[calc(var(--spacing)*16)] grid place-items-center text-xl font-bold mb-[calc(var(--spacing)*12)]',
                  avatarTones[m.tone]
                )}
              >
                {m.avatarChar}
              </div>
              <strong className="text-lg text-ink group-hover:text-accent transition-colors">
                {m.name}
              </strong>
              <small className="text-xs text-accent font-semibold mt-[calc(var(--spacing)*2)] mb-[calc(var(--spacing)*8)]">
                {m.role}
              </small>
              <p className="text-2xs text-ink-secondary line-clamp-3 leading-relaxed mb-[calc(var(--spacing)*16)]">
                {m.bio}
              </p>
              <span className="mt-auto text-xs font-bold text-ink-secondary group-hover:text-accent transition-colors">
                查看专栏文章 →
              </span>
            </Link>
          ))}
        </div>
      </section>
    </div>
  );
};
