import { combineSlices, configureStore } from '@reduxjs/toolkit';
import { currentSitePersistence, currentSiteSlice } from '../entities/site';
import { baseApi } from '../shared/api';

const rootReducer = combineSlices(baseApi, currentSiteSlice);

export const store = configureStore({
  reducer: rootReducer,
  middleware: getDefaultMiddleware =>
    getDefaultMiddleware().prepend(currentSitePersistence.middleware).concat(baseApi.middleware),
});
