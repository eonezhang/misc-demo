import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Eyebrow, showNotice } from '../../../shared/ui';
import { useThemePreference, type ThemePreference } from '../../../features/toggle-theme';
import { AUTHORS } from '../../../entities/content/model/contentData';
import { SHOWCASE_ARTICLES } from '../../home/model/mockData';
import { cn } from '../../../lib/cn';

type AccountTab = 'profile' | 'favorites' | 'history' | 'preferences';

export const AccountView: React.FC = () => {
  const [activeTab, setActiveTab] = useState<AccountTab>('profile');
  const [name, setName] = useState('知间读者');
  const [email, setEmail] = useState('reader@example.com');
  const [bio, setBio] = useState('喜欢在通勤和睡前读一点内容，正在练习把注意力留给真正感兴趣的事。');

  // 本地收藏、历史与关注作者模拟
  const [favorites, setFavorites] = useState<string[]>(['1', '2']);
  const [history] = useState<string[]>(['1', '3', '5']);
  const [followedAuthorIds] = useState<string[]>(['lin-xi']);

  const { preference, setPreference } = useThemePreference();

  const handleProfileSave = (e: React.FormEvent) => {
    e.preventDefault();
    showNotice('个人资料保存成功 · 这是界面原型，保存在本地');
  };

  const removeFavorite = (id: string, title: string) => {
    setFavorites(favorites.filter(item => item !== id));
    showNotice(`已从收藏夹移除《${title}》`);
  };

  const favoriteArticles = SHOWCASE_ARTICLES.filter(a => favorites.includes(a.id));
  const historyArticles = SHOWCASE_ARTICLES.filter(a => history.includes(a.id));
  const followedAuthors = Object.values(AUTHORS).filter(a => followedAuthorIds.includes(a.id));

  const themeLabels: Record<ThemePreference, string> = {
    system: '跟随系统',
    light: '浅色模式',
    dark: '深色模式',
  };

  return (
    <section className="page" id="page-account">
      <div className="shell page-shell">
        {/* 双栏布局 account-shell */}
        <div className="grid grid-cols-1 lg:grid-cols-[calc(var(--spacing)*280)_minmax(0,1fr)] gap-[calc(var(--spacing)*48)] items-start">
          {/* 左侧侧边栏 account-side */}
          <aside className="lg:sticky lg:top-[calc(var(--spacing)*96)] grid gap-[calc(var(--spacing)*18)] select-none">
            {/* 用户资料卡 account-profile */}
            <div className="p-[calc(var(--spacing)*26)] border border-border-subtle rounded-[calc(var(--spacing)*20)] bg-surface text-center">
              <span
                id="accountAvatar"
                className="w-[calc(var(--spacing)*88)] h-[calc(var(--spacing)*88)] rounded-[calc(var(--spacing)*26)] grid place-items-center bg-aux-pink text-aux-pink-ink font-bold text-[calc(var(--spacing)*30)] select-none shadow-sm"
              >
                {name.slice(0, 1)}
              </span>
              <h2 id="accountDisplayName" className="mt-[calc(var(--spacing)*16)] mb-[calc(var(--spacing)*4)] text-[calc(var(--spacing)*20)] font-bold text-ink">
                {name}
              </h2>
              <p id="accountDisplayEmail" className="m-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*13)] text-ink-tertiary break-all">
                {email}
              </p>
            </div>

            {/* 数据统计 account-stats */}
            <div className="grid grid-cols-3 gap-[calc(var(--spacing)*8)]">
              <div className="p-[calc(var(--spacing)*14)_calc(var(--spacing)*6)] border border-border-subtle rounded-[calc(var(--spacing)*12)] bg-surface text-center">
                <strong id="favoriteCount" className="block text-[calc(var(--spacing)*20)] font-bold text-ink tabular-nums">
                  {favorites.length}
                </strong>
                <span className="text-[calc(var(--spacing)*12)] text-ink-tertiary">收藏</span>
              </div>
              <div className="p-[calc(var(--spacing)*14)_calc(var(--spacing)*6)] border border-border-subtle rounded-[calc(var(--spacing)*12)] bg-surface text-center">
                <strong id="historyCount" className="block text-[calc(var(--spacing)*20)] font-bold text-ink tabular-nums">
                  {history.length}
                </strong>
                <span className="text-[calc(var(--spacing)*12)] text-ink-tertiary">阅读</span>
              </div>
              <div className="p-[calc(var(--spacing)*14)_calc(var(--spacing)*6)] border border-border-subtle rounded-[calc(var(--spacing)*12)] bg-surface text-center">
                <strong id="followCount" className="block text-[calc(var(--spacing)*20)] font-bold text-ink tabular-nums">
                  {followedAuthorIds.length}
                </strong>
                <span className="text-[calc(var(--spacing)*12)] text-ink-tertiary">关注</span>
              </div>
            </div>

            {/* 导航标签组 account-nav */}
            <div className="grid gap-[calc(var(--spacing)*6)]" id="accountTabs" role="tablist" aria-label="个人中心导航">
              {[
                { id: 'profile', label: '个人资料' },
                { id: 'favorites', label: '我的收藏' },
                { id: 'history', label: '阅读历史' },
                { id: 'preferences', label: '显示偏好' },
              ].map(tab => {
                const isActive = activeTab === tab.id;
                return (
                  <button
                    key={tab.id}
                    type="button"
                    role="tab"
                    id={`accountTab-${tab.id}`}
                    aria-selected={isActive}
                    onClick={() => setActiveTab(tab.id as any)}
                    className={cn(
                      'min-h-[calc(var(--spacing)*44)] px-[calc(var(--spacing)*14)] rounded-[calc(var(--spacing)*10)] text-left text-[calc(var(--spacing)*14)] cursor-pointer transition-colors select-none',
                      isActive
                        ? 'border border-border-subtle bg-surface text-accent font-bold'
                        : 'border border-transparent bg-transparent text-ink-secondary hover:bg-surface-hover'
                    )}
                  >
                    {tab.label}
                  </button>
                );
              })}
            </div>

            <p className="m-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*12)] text-ink-tertiary leading-[1.6]">
              当前为演示账号，资料保存在本地浏览器中。
            </p>
          </aside>

          {/* 右侧主面板 account-main */}
          <div className="min-w-[calc(var(--spacing)*0)] p-[calc(var(--spacing)*32)] border border-border-subtle rounded-[calc(var(--spacing)*22)] bg-surface">
            {/* 面板 1：个人资料 */}
            {activeTab === 'profile' && (
              <section className="account-panel max-w-[calc(var(--spacing)*560)]" aria-labelledby="accountTab-profile">
                <Eyebrow>Profile</Eyebrow>
                <h1 className="mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*32)] font-bold text-ink">个人资料</h1>
                <p className="mt-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*14)] text-ink-tertiary mb-[calc(var(--spacing)*28)]">
                  这些信息只用于展示你的阅读身份
                </p>

                <form id="accountProfileForm" onSubmit={handleProfileSave} noValidate>
                  <div className="mb-[calc(var(--spacing)*18)]">
                    <label htmlFor="accountName" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                      昵称
                    </label>
                    <input
                      id="accountName"
                      name="name"
                      type="text"
                      autoComplete="nickname"
                      required
                      value={name}
                      onChange={e => setName(e.target.value)}
                      className="w-full h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 focus:border-accent"
                    />
                  </div>

                  <div className="mb-[calc(var(--spacing)*18)]">
                    <label htmlFor="accountEmail" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                      邮箱
                    </label>
                    <input
                      id="accountEmail"
                      name="email"
                      type="email"
                      autoComplete="email"
                      required
                      value={email}
                      onChange={e => setEmail(e.target.value)}
                      className="w-full h-[calc(var(--spacing)*48)] px-[calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 focus:border-accent"
                    />
                  </div>

                  <div className="mb-[calc(var(--spacing)*18)]">
                    <label htmlFor="accountBio" className="block text-[calc(var(--spacing)*14)] font-semibold text-ink mb-[calc(var(--spacing)*8)]">
                      个人简介
                    </label>
                    <textarea
                      id="accountBio"
                      name="bio"
                      rows={4}
                      value={bio}
                      onChange={e => setBio(e.target.value)}
                      placeholder="写一句关于自己的介绍"
                      className="w-full min-h-[calc(var(--spacing)*120)] p-[calc(var(--spacing)*12)_calc(var(--spacing)*14)] border border-border-input rounded-[calc(var(--spacing)*11)] bg-input text-ink text-[calc(var(--spacing)*14)] transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-160 resize-y leading-[1.7] focus:border-accent"
                    />
                  </div>

                  <button
                    type="submit"
                    className="min-h-[calc(var(--spacing)*44)] inline-flex items-center justify-center gap-[calc(var(--spacing)*8)] rounded-[calc(var(--spacing)*11)] px-[calc(var(--spacing)*18)] font-semibold text-[calc(var(--spacing)*14)] bg-accent text-on-accent shadow-accent hover:bg-accent-hover transition-[color,background-color,border-color,transform,box-shadow,opacity] duration-180 hover:-translate-y-[calc(var(--spacing)*1)] active:translate-y-0 active:scale-[0.985] cursor-pointer select-none"
                  >
                    保存资料
                  </button>
                </form>
              </section>
            )}

            {/* 面板 2：我的收藏 */}
            {activeTab === 'favorites' && (
              <section className="account-panel" aria-labelledby="accountTab-favorites">
                <Eyebrow>Saved</Eyebrow>
                <h1 className="mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*32)] font-bold text-ink">我的收藏</h1>
                <p className="mt-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*14)] text-ink-tertiary mb-[calc(var(--spacing)*28)]">
                  在文章详情页点击“收藏”，内容会保留在这里
                </p>

                {favoriteArticles.length === 0 ? (
                  <div className="p-[calc(var(--spacing)*56)_calc(var(--spacing)*24)] text-center text-ink-secondary">
                    <strong className="block mb-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*17)] text-ink font-bold">还没有收藏文章</strong>
                    <span className="text-sm">在文章详情页点击“收藏”，内容会出现在这里。</span>
                  </div>
                ) : (
                  <div className="border-t border-border-subtle divide-y divide-border-subtle">
                    {favoriteArticles.map(article => (
                      <div key={article.id} className="py-[calc(var(--spacing)*18)] flex items-center justify-between gap-[calc(var(--spacing)*16)]">
                        <div>
                          <Link
                            to={`/articles/${article.slug}`}
                            className="text-[calc(var(--spacing)*16)] font-bold text-ink hover:text-accent transition-colors line-clamp-1"
                          >
                            {article.title}
                          </Link>
                          <div className="flex items-center gap-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*12)] text-ink-tertiary mt-[calc(var(--spacing)*4)] tabular-nums">
                            <span>{article.category}</span>
                            <span>·</span>
                            <span>{article.readMinutes} 分钟阅读</span>
                          </div>
                        </div>
                        <button
                          type="button"
                          onClick={() => removeFavorite(article.id, article.title)}
                          className="text-xs text-ink-tertiary hover:text-danger cursor-pointer shrink-0 select-none"
                        >
                          移除
                        </button>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            )}

            {/* 面板 3：阅读历史 */}
            {activeTab === 'history' && (
              <section className="account-panel" aria-labelledby="accountTab-history">
                <Eyebrow>History</Eyebrow>
                <h1 className="mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*32)] font-bold text-ink">阅读历史</h1>
                <p className="mt-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*14)] text-ink-tertiary mb-[calc(var(--spacing)*28)]">
                  最近打开的 12 篇文章会出现在这里
                </p>

                {historyArticles.length === 0 ? (
                  <div className="p-[calc(var(--spacing)*56)_calc(var(--spacing)*24)] text-center text-ink-secondary">
                    <strong className="block mb-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*17)] text-ink font-bold">还没有阅读记录</strong>
                    <span className="text-sm">打开任意文章后，这里会保留最近的阅读轨迹。</span>
                  </div>
                ) : (
                  <div className="border-t border-border-subtle divide-y divide-border-subtle">
                    {historyArticles.map(article => (
                      <div key={article.id} className="py-[calc(var(--spacing)*18)] flex items-center justify-between gap-[calc(var(--spacing)*16)]">
                        <div>
                          <Link
                            to={`/articles/${article.slug}`}
                            className="text-[calc(var(--spacing)*16)] font-bold text-ink hover:text-accent transition-colors line-clamp-1"
                          >
                            {article.title}
                          </Link>
                          <div className="flex items-center gap-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*12)] text-ink-tertiary mt-[calc(var(--spacing)*4)] tabular-nums">
                            <span>{article.category}</span>
                            <span>·</span>
                            <span>{article.time}</span>
                          </div>
                        </div>
                        <Link
                          to={`/articles/${article.slug}`}
                          className="text-xs text-accent hover:underline shrink-0"
                        >
                          接着读 →
                        </Link>
                      </div>
                    ))}
                  </div>
                )}
              </section>
            )}

            {/* 面板 4：显示偏好 */}
            {activeTab === 'preferences' && (
              <section className="account-panel" aria-labelledby="accountTab-preferences">
                <Eyebrow>Preferences</Eyebrow>
                <h1 className="mt-[calc(var(--spacing)*0)] mb-[calc(var(--spacing)*8)] text-[calc(var(--spacing)*32)] font-bold text-ink">显示偏好</h1>
                <p className="mt-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*14)] text-ink-tertiary mb-[calc(var(--spacing)*28)]">
                  主题选择会立即生效，并保存在本地
                </p>

                {/* 偏好设置行 1：主题 */}
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-[calc(var(--spacing)*24)] py-[calc(var(--spacing)*22)] border-y border-border-subtle">
                  <div>
                    <strong className="block text-[calc(var(--spacing)*15)] font-bold text-ink">显示主题</strong>
                    <p className="m-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*12)] text-ink-tertiary mt-[calc(var(--spacing)*4)]">
                      当前显示偏好：{themeLabels[preference] || '跟随系统'}
                    </p>
                  </div>

                  <div className="flex flex-wrap gap-[calc(var(--spacing)*8)]" role="group" aria-label="个人中心显示主题">
                    {[
                      { id: 'system', label: '跟随系统' },
                      { id: 'light', label: '浅色' },
                      { id: 'dark', label: '深色' },
                    ].map(choice => {
                      const isSelected = preference === choice.id;
                      return (
                        <button
                          key={choice.id}
                          type="button"
                          onClick={() => setPreference(choice.id as any)}
                          className={cn(
                            'min-h-[calc(var(--spacing)*38)] px-[calc(var(--spacing)*14)] rounded-[calc(var(--spacing)*11)] text-[calc(var(--spacing)*13)] font-semibold border cursor-pointer transition-colors select-none',
                            isSelected
                              ? 'border-accent bg-aux-pink text-accent'
                              : 'border-border-subtle bg-surface text-ink hover:border-border-strong hover:bg-input'
                          )}
                        >
                          {choice.label}
                        </button>
                      );
                    })}
                  </div>
                </div>

                {/* 偏好设置行 2：关注的作者 */}
                <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-[calc(var(--spacing)*24)] py-[calc(var(--spacing)*22)] border-b border-border-subtle">
                  <div>
                    <strong className="block text-[calc(var(--spacing)*15)] font-bold text-ink">关注的作者</strong>
                    <p className="m-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*12)] text-ink-tertiary mt-[calc(var(--spacing)*4)]">点击作者头像可进入其主页</p>
                  </div>

                  <div className="flex flex-wrap gap-[calc(var(--spacing)*10)]">
                    {followedAuthors.length === 0 ? (
                      <p className="m-[calc(var(--spacing)*0)] text-[calc(var(--spacing)*12)] text-ink-tertiary">还没有关注作者。打开作者主页即可关注。</p>
                    ) : (
                      followedAuthors.map(author => (
                        <Link
                          key={author.id}
                          to={`/author/${author.id}`}
                          className="flex items-center gap-[calc(var(--spacing)*12)] p-[calc(var(--spacing)*10)_calc(var(--spacing)*12)] border border-border-subtle rounded-[calc(var(--spacing)*12)] hover:border-accent transition-colors"
                        >
                          <span className="size-[calc(var(--spacing)*36)] rounded-full grid place-items-center bg-aux-pink text-aux-pink-ink font-bold text-[calc(var(--spacing)*14)] shrink-0">
                            {author.avatarChar}
                          </span>
                          <span>
                            <strong className="block text-[calc(var(--spacing)*14)] font-bold text-ink">{author.name}</strong>
                            <small className="block text-[calc(var(--spacing)*12)] text-ink-tertiary">{author.role}</small>
                          </span>
                        </Link>
                      ))
                    )}
                  </div>
                </div>
              </section>
            )}
          </div>
        </div>
      </div>
    </section>
  );
};

