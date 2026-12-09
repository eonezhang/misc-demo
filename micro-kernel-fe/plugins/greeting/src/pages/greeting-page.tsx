/**
 * Greeting 主页面：输入名字 → 显示问候 + RTK Query 服务端问候 + Intl 日期。
 */

import React, { useState } from 'react';
import { Link } from 'react-router';
import { useSelector, useDispatch } from 'react-redux';
import { usePluginTranslation, formatPluginDate } from '@micro-kernel-fe/plugin-sdk';
import { useGreetingQuery } from '../api/use-greeting.js';
import { addGreeting, selectGreetingCount } from '../state/greeting-slice.js';
import { AppFrame } from '@micro-kernel-fe/ui';

type RootPluginState = {
  plugins: {
    greeting?: {
      greetings?: {
        entries: Array<{ name: string; at: number }>;
      };
    };
  };
};

export function GreetingPage(): React.ReactNode {
  const { t, i18n } = usePluginTranslation('greeting');
  const locale = i18n.language;
  const [name, setName] = useState('World');
  const dispatch = useDispatch();
  const count = useSelector(selectGreetingCount);
  const { data } = useGreetingQuery();

  const today = formatPluginDate(new Date(), locale, {
    year: 'numeric',
    month: 'long',
    day: 'numeric',
  });

  return (
    <AppFrame pluginId="greeting">
      <div data-testid="greeting-root" className="space-y-4">
        <h1 data-testid="greeting-title" className="text-2xl font-bold text-blue-700">
          {t('greeting.title', { name })}
        </h1>
        <p data-testid="greeting-subtitle" className="text-sm text-gray-600">
          {t('greeting.subtitle')}
        </p>

        <form
          className="flex gap-2"
          onSubmit={(event) => {
            event.preventDefault();
            dispatch(addGreeting({ name, at: Date.now() }));
          }}
        >
          <label htmlFor="greeting-name" className="text-sm">
            {t('greeting.name.label')}
          </label>
          <input
            id="greeting-name"
            data-testid="greeting-name-input"
            value={name}
            onChange={(event) => setName(event.target.value)}
            className="rounded border px-2 py-1"
          />
          <button type="submit" data-testid="greeting-submit" className="rounded bg-blue-600 px-3 py-1 text-white">
            {t('greeting.submit')}
          </button>
        </form>

        <p data-testid="greeting-count" className="text-sm">
          {t('greeting.count', { count })}
        </p>
        <p data-testid="greeting-date" className="text-sm">
          {t('greeting.today', { date: today })}
        </p>

        {data ? (
          <p data-testid="greeting-api" className="text-sm font-mono">
            {t('greeting.api', { message: data.message })}
          </p>
        ) : null}

        <nav className="flex gap-4 text-blue-600 underline">
          <Link to="../history" data-testid="greeting-history-link">{t('nav.history')}</Link>
          <Link to={`../detail/${encodeURIComponent(name)}`} data-testid="greeting-detail-link">
            {name}
          </Link>
        </nav>
      </div>
    </AppFrame>
  );
}
