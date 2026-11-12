import { combineSlices, configureStore } from '@reduxjs/toolkit';
import { currentSiteListener, currentSiteSlice } from '../entities/session';
import { baseApi } from '../shared/api';

const rootReducer = combineSlices(baseApi, currentSiteSlice);

export const store = configureStore({
  reducer: rootReducer,
  middleware: getDefaultMiddleware =>
    getDefaultMiddleware().prepend(currentSiteListener.middleware).concat(baseApi.middleware),
});
