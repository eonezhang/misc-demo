/**
 * Greeting 插件 slice：保存问候历史。
 * 挂载位置：plugins.greeting.greetings。
 * 单例：activate 时注册 reducer；组件直接使用 actions/selectors。
 */

import { createPluginSlice } from '@micro-kernel-fe/plugin-sdk';
import type { PayloadAction } from '@reduxjs/toolkit';

export interface GreetingEntry {
  name: string;
  at: number;
}

export interface GreetingsState {
  entries: GreetingEntry[];
}

const initialState: GreetingsState = {
  entries: [],
};

/** 插件 slice 单例（module scope：Remote 加载后与组件共享同一实例）。 */
export const greetingsSlice = createPluginSlice<GreetingsState>({
  sliceName: 'greetings',
  initialState,
  reducers: {
    addGreeting(state, action: PayloadAction<{ name: string; at: number }>) {
      state.entries.push(action.payload);
    },
    clearGreetings(state: GreetingsState) {
      state.entries = [];
    },
  },
});

/** Action creators（带精确类型）。 */
export const addGreeting = (payload: GreetingEntry) =>
  greetingsSlice.actions.addGreeting!(payload) as { type: string; payload: GreetingEntry };
export const clearGreetings = () =>
  greetingsSlice.actions.clearGreetings!(undefined) as { type: string };

/** 选择器：问候条目数（挂载在 plugins.greeting.greetings 下）。 */
export function selectGreetingCount(state: {
  plugins?: { greeting?: { greetings?: GreetingsState } };
}): number {
  return state.plugins?.greeting?.greetings?.entries.length ?? 0;
}

/** 选择器：问候历史条目。 */
export function selectGreetings(state: {
  plugins?: { greeting?: { greetings?: GreetingsState } };
}): GreetingEntry[] {
  return state.plugins?.greeting?.greetings?.entries ?? [];
}

/** createGreetingSlice 兼容导出（激活时传给宿主 reducer 注册表）。 */
export function createGreetingSlice() {
  return greetingsSlice;
}
