/**
 * Shell Redux Store：唯一 Store、唯一 baseApi、动态 reducer 注册。
 * 插件 slice 只能安装到 plugins.<pluginId>.<sliceName>。
 */

import {
  configureStore,
  createSlice,
  type AnyAction,
  type Reducer,
  type ReducersMapObject,
} from '@reduxjs/toolkit';
import { baseApi } from '../store/base-api.js';

/** Shell 自身 slice（会话、语言等客户端共享状态）。 */
const shellSlice = createSlice({
  name: 'shell',
  initialState: {
    language: 'en' as string,
    initialized: false,
  },
  reducers: {
    setLanguage(state, action: { type: string; payload: string }) {
      state.language = action.payload;
    },
    setInitialized(state, action: { type: string; payload: boolean }) {
      state.initialized = action.payload;
    },
  },
});

export const shellActions = shellSlice.actions;

interface PluginStateTree {
  [pluginId: string]: Record<string, unknown>;
}

type PluginReducerMap = Record<string, Record<string, Reducer>>;

/** 动态 reducer 注册表：停用时删除插件 reducer 和对应 state。
 *  每个 ShellStore 实例持有独立的 ReducerRegistry（避免多 Store 冲突）。 */
export class ReducerRegistry {
  private reducers: ReducersMapObject = {
    shell: shellSlice.reducer,
    plugins: combineReducersForPlugins({} as PluginReducerMap),
    [baseApi.reducerPath]: baseApi.reducer,
  };
  private store: ReturnType<typeof configureStore> | null = null;

  setStore(store: ReturnType<typeof configureStore>): void {
    this.store = store;
  }

  /** 注册插件 reducer（幂等）。 */
  registerPluginReducer(pluginId: string, sliceName: string, reducer: Reducer): () => void {
    this.reducers = {
      ...this.reducers,
      plugins: combineReducersForPlugins(this.pluginReducers(pluginId, sliceName, reducer)),
    };
    this.replaceReducer();
    return () => this.unregisterPluginReducer(pluginId, sliceName);
  }

  unregisterPluginReducer(pluginId: string, sliceName: string): void {
    this.reducers = {
      ...this.reducers,
      plugins: combineReducersForPlugins(this.pluginReducers(pluginId, sliceName, null)),
    };
    this.replaceReducer();
  }

  private pluginReducers(pluginId: string, sliceName: string, reducer: Reducer | null): PluginReducerMap {
    // 维护 pluginId → sliceName → reducer 的扁平表
    const map = this.pluginReducerMap;
    if (!map[pluginId]) map[pluginId] = {};
    if (reducer === null) {
      const slices = map[pluginId]!;
      delete slices[sliceName];
      if (Object.keys(slices).length === 0) delete map[pluginId];
    } else {
      map[pluginId]![sliceName] = reducer;
    }
    return map;
  }

  private pluginReducerMap: PluginReducerMap = {};

  private replaceReducer(): void {
    this.store?.replaceReducer(this.buildRootReducer());
  }

  private buildRootReducer(): Reducer {
    return combineRoot({
      shell: shellSlice.reducer,
      plugins: combineReducersForPlugins(this.pluginReducerMap),
      [baseApi.reducerPath]: baseApi.reducer,
    });
  }
}

/** 根 reducer 组合（每次注册表变化重建）。 */
function combineRoot(map: ReducersMapObject): Reducer {
  return (state: Record<string, unknown> | undefined, action: AnyAction) => {
    const next: Record<string, unknown> = {};
    let changed = false;
    for (const [key, reducer] of Object.entries(map)) {
      const previous = state?.[key];
      const value = reducer(previous as never, action);
      next[key] = value;
      if (previous !== value) changed = true;
    }
    // 卸载的 key 丢弃（删除 state）
    return changed || state === undefined || Object.keys(next).length !== Object.keys(state ?? {}).length
      ? next
      : (state as Record<string, unknown>);
  };
}

/** 插件层 reducer 组合：停用时删除对应插件的 state。 */
function combineReducersForPlugins(map: PluginReducerMap): Reducer {
  return (state: PluginStateTree | undefined, action: AnyAction) => {
    const next: PluginStateTree = {};
    let changed = state === undefined;
    for (const [pluginId, slices] of Object.entries(map)) {
      const pluginState = (state?.[pluginId] ?? {}) as Record<string, unknown>;
      const nextPluginState: Record<string, unknown> = {};
      let pluginChanged = false;
      for (const [sliceName, reducer] of Object.entries(slices)) {
        const previous = pluginState[sliceName];
        const value = reducer(previous as never, action);
        nextPluginState[sliceName] = value;
        if (previous !== value) pluginChanged = true;
      }
      next[pluginId] = nextPluginState;
      if (pluginChanged || state?.[pluginId] === undefined) changed = true;
    }
    // 注册表键集变化（插件全部 slice 注销后删除插件 state）也视为变化
    if (state !== undefined && Object.keys(next).length !== Object.keys(state).length) {
      changed = true;
    }
    return changed ? next : (state as PluginStateTree);
  };
}

/** 创建 Shell Store：每次调用创建独立的 ReducerRegistry 实例。 */
export function createShellStore() {
  const registry = new ReducerRegistry();
  const store = configureStore({
    reducer: {
      shell: shellSlice.reducer,
      plugins: combineReducersForPlugins({}),
      [baseApi.reducerPath]: baseApi.reducer,
    },
    middleware: (getDefaultMiddleware) => getDefaultMiddleware().concat(baseApi.middleware),
  });
  registry.setStore(store);
  // 将 registry 附加到 store 实例，供 reducer-registry.ts 等模块访问
  return Object.assign(store, { reducerRegistry: registry });
}

export type ShellStore = ReturnType<typeof createShellStore>;
