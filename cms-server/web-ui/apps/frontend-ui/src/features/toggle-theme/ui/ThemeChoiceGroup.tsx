import { cn } from '../../../lib/cn';
import { useThemePreference, type ThemePreference } from '../model/useThemePreference';

const CHOICES: { value: ThemePreference; label: string }[] = [
  { value: 'system', label: '跟随系统' },
  { value: 'light', label: '浅色模式' },
  { value: 'dark', label: '深色模式' },
];

/** 三态显示偏好（跟随系统 / 浅色 / 深色），与顶栏开关共享同一份状态 */
export function ThemeChoiceGroup() {
  const { preference, setPreference } = useThemePreference();

  return (
    <div role="group" aria-label="显示主题" className="grid grid-cols-3 gap-[var(--spacing-8)]">
      {CHOICES.map(choice => {
        const selected = preference === choice.value;
        return (
          <button
            key={choice.value}
            type="button"
            aria-pressed={selected}
            onClick={() => setPreference(choice.value)}
            className={cn(
              'min-h-[var(--button-height-lg)] cursor-pointer rounded-md border px-[var(--spacing-12)] text-sm transition-colors',
              selected
                ? 'border-accent bg-aux-pink font-semibold text-aux-pink-ink'
                : 'border-border-subtle bg-surface text-ink-secondary hover:border-border-strong',
            )}
          >
            {choice.label}
          </button>
        );
      })}
    </div>
  );
}
