import '@testing-library/jest-dom/vitest';
import { createTestRenderer } from '@cms/test-utils';
import { setupStore, type AppStore, type RootState } from '../src/app/store';
import { baseApi } from '../src/shared/api';

const renderer = createTestRenderer<RootState, AppStore>({
  makeStore: setupStore,
  onStoreCleanup: store => {
    store.dispatch(baseApi.util.resetApiState());
  },
});

export const { renderWithProviders, renderHookWithProviders } = renderer;
export * from '@cms/test-utils';
export { server } from './mocks/server';
export { setupStore, type AppDispatch, type AppStore, type RootState } from '../src/app/store';
