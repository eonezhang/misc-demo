import { createListenerMiddleware, createSlice, type PayloadAction } from '@reduxjs/toolkit';
import { sessionApi } from '../api/sessionApi';

const STORAGE_KEY = 'cms_admin_current_site';
const DEFAULT_SITE_CODE = 'huatian';

interface CurrentSiteState {
  siteCode: string;
}

export const currentSiteSlice = createSlice({
  name: 'currentSite',
  initialState: (): CurrentSiteState => ({
    siteCode: localStorage.getItem(STORAGE_KEY) || DEFAULT_SITE_CODE,
  }),
  reducers: {
    currentSiteSelected(state, action: PayloadAction<string>) {
      state.siteCode = action.payload;
    },
  },
  selectors: {
    selectCurrentSite: state => state.siteCode,
  },
});

export const { currentSiteSelected } = currentSiteSlice.actions;
export const { selectCurrentSite } = currentSiteSlice.selectors;

type CurrentSiteRootState = Parameters<typeof selectCurrentSite>[0];

export const currentSiteListener = createListenerMiddleware();

currentSiteListener.startListening({
  actionCreator: currentSiteSelected,
  effect: action => {
    localStorage.setItem(STORAGE_KEY, action.payload);
  },
});

// 非超管若当前站点不在自己的成员站点中，自动切换到第一个成员站点
currentSiteListener.startListening({
  matcher: sessionApi.endpoints.getMe.matchFulfilled,
  effect: (action, listenerApi) => {
    const identity = action.payload;
    if (identity.platformRole === 'SUPER_ADMIN' || identity.sites.length === 0) return;
    const currentSite = selectCurrentSite(listenerApi.getState() as CurrentSiteRootState);
    if (!identity.sites.some(m => m.siteCode === currentSite)) {
      listenerApi.dispatch(currentSiteSelected(identity.sites[0].siteCode));
    }
  },
});
