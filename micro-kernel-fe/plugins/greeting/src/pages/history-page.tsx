/**
 * Greeting 历史页面：读取 slice 状态、清空操作。
 */

import React from 'react';
import { Link } from 'react-router';
import { useSelector, useDispatch } from 'react-redux';
import { usePluginTranslation, formatPluginDate } from '@micro-kernel-fe/plugin-sdk';
import { clearGreetings, selectGreetings } from '../state/greeting-slice.js';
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

export function GreetingHistoryPage(): React.ReactNode {
  const { t, i18n } = usePluginTranslation('greeting');
  const locale = i18n.language;
  const dispatch = useDispatch();
  const entries = useSelector(selectGreetings);

  return (
    <AppFrame pluginId="greeting">
      <div data-testid="greeting-history-root" className="space-y-4">
        <h1 data-testid="greeting-history-title" className="text-xl font-bold">
          {t('greeting.history.title')}
        </h1>

        {entries.length === 0 ? (
          <p data-testid="greeting-history-empty" className="text-sm text-gray-600">
            {t('greeting.history.empty')}
          </p>
        ) : (
          <ul data-testid="greeting-history-list" className="space-y-1">
            {entries.map((entry, index) => (
              <li key={`${entry.at}-${index}`} className="text-sm">
                <span className="font-semibold">{entry.name}</span>
                <span className="ml-2 text-gray-500">
                  {formatPluginDate(entry.at, locale, {
                    hour: '2-digit',
                    minute: '2-digit',
                    second: '2-digit',
                  })}
                </span>
              </li>
            ))}
          </ul>
        )}

        <button
          type="button"
          data-testid="greeting-history-clear"
          onClick={() => dispatch(clearGreetings())}
          className="rounded border border-gray-400 px-3 py-1 text-sm"
        >
          {t('greeting.history.clear')}
        </button>

        <Link to="../home" data-testid="greeting-back-link" className="block text-blue-600 underline">
          {t('nav.greeting')}
        </Link>
      </div>
    </AppFrame>
  );
}
