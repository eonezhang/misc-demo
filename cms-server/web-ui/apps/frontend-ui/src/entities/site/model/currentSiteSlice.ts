import { createListenerMiddleware, createSlice, type PayloadAction } from '@reduxjs/toolkit';

const STORAGE_KEY = 'cms_public_site_code';
const DEFAULT_SITE_CODE = 'huatian';

interface CurrentSiteState {
  siteCode: string;
}

function initialSiteCode(): string {
  return (
    new URLSearchParams(window.location.search).get('site') ||
    localStorage.getItem(STORAGE_KEY) ||
    DEFAULT_SITE_CODE
  );
}

export const currentSiteSlice = createSlice({
  name: 'currentSite',
  initialState: (): CurrentSiteState => ({ siteCode: initialSiteCode() }),
  reducers: {
    siteSelected(state, action: PayloadAction<string>) {
      state.siteCode = action.payload;
    },
  },
  selectors: {
    selectSiteCode: state => state.siteCode,
  },
});

export const { siteSelected } = currentSiteSlice.actions;
export const { selectSiteCode } = currentSiteSlice.selectors;

export const currentSitePersistence = createListenerMiddleware();
currentSitePersistence.startListening({
  actionCreator: siteSelected,
  effect: action => {
    localStorage.setItem(STORAGE_KEY, action.payload);
  },
});
