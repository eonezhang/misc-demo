import { combineSlices, configureStore } from '@reduxjs/toolkit';
import { currentSitePersistence, currentSiteSlice } from '../entities/site';
import { baseApi } from '../shared/api';

export const rootReducer = combineSlices(baseApi, currentSiteSlice);
export type RootState = ReturnType<typeof rootReducer>;

export function setupStore(preloadedState?: Partial<RootState>) {
  return configureStore({
    reducer: rootReducer,
    preloadedState,
    middleware: getDefaultMiddleware =>
      getDefaultMiddleware().prepend(currentSitePersistence.middleware).concat(baseApi.middleware),
  });
}

export type AppStore = ReturnType<typeof setupStore>;
export type AppDispatch = AppStore['dispatch'];

export const store = setupStore();
