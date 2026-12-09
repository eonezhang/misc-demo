/**
 * 插件 Redux slice 辅助：slice 只能安装到 plugins.<pluginId>.<sliceName>。
 * 宿主侧 reducer-registry 消费；插件不接触整个 Store。
 */

import { createSlice, type PayloadAction, type Reducer, type Slice } from '@reduxjs/toolkit';

export interface PluginSliceOptions<State> {
  sliceName: string;
  initialState: State;
  reducers: {
    [K: string]: (state: State, action: PayloadAction<any>) => void;
  };
}

/**
 * 创建插件 slice。reducer 名自动限定在插件命名空间内（由宿主 registry 挂载到
 * `plugins.<pluginId>.<sliceName>`），插件内 dispatch 使用完整 action type。
 */
export function createPluginSlice<State>(options: PluginSliceOptions<State>): Slice<State> {
  const { sliceName, initialState, reducers } = options;
  return createSlice({
    name: `plugin/${sliceName}`,
    initialState,
    reducers: reducers as never,
  } as never) as Slice<State>;
}

/** 由宿主使用的 reducer 挂载 key。 */
export function pluginStateKey(pluginId: string, sliceName: string): string {
  return `${pluginId}/${sliceName}`;
}

export type { Reducer, Slice };
