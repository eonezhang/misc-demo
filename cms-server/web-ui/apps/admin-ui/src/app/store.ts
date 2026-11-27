import { combineSlices, configureStore } from '@reduxjs/toolkit';
import { currentSiteListener, currentSiteSlice } from '../entities/session';
import { baseApi } from '../shared/api';

export const rootReducer = combineSlices(baseApi, currentSiteSlice);
export type RootState = ReturnType<typeof rootReducer>;

export function setupStore(preloadedState?: Partial<RootState>) {
  return configureStore({
    reducer: rootReducer,
    preloadedState,
    middleware: getDefaultMiddleware =>
      getDefaultMiddleware().prepend(currentSiteListener.middleware).concat(baseApi.middleware),
  });
}

export type AppStore = ReturnType<typeof setupStore>;
export type AppDispatch = AppStore['dispatch'];

export const store = setupStore();
