import React from 'react';
import ReactDOM from 'react-dom/client';
import { App } from './app/App';
import '@cms/components/topic.css';
import './styles/index.css';

async function bootstrap() {
  if (import.meta.env.DEV && import.meta.env.VITE_ENABLE_MSW === 'true') {
    const { startPortalMockWorker } = await import('./shared/mocks/browser');
    await startPortalMockWorker();
  }

  ReactDOM.createRoot(document.getElementById('root')!).render(
    <React.StrictMode>
      <App />
    </React.StrictMode>
  );
}

void bootstrap();
