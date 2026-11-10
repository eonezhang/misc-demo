import React, { useEffect, useState, createContext, useContext } from 'react';
import { Outlet, useSearchParams } from 'react-router-dom';
import { publicApi } from '../api/client';
import { NavigationNode, PublicSiteConfig, SiteInfo } from '../api/types';
import { Navbar } from './Navbar';
import { Footer } from './Footer';

interface SiteContextType {
  siteCode: string;
  setSiteCode: (code: string) => void;
  config: PublicSiteConfig;
  navigation: NavigationNode[];
  siteInfo: SiteInfo | null;
  loading: boolean;
}

const SiteContext = createContext<SiteContextType>({
  siteCode: 'huatian',
  setSiteCode: () => {},
  config: {},
  navigation: [],
  siteInfo: null,
  loading: true,
});

export const useSite = () => useContext(SiteContext);

export const SiteLayout: React.FC = () => {
  const [searchParams, setSearchParams] = useSearchParams();
  const urlSite = searchParams.get('site');
  const [siteCode, setSiteCodeState] = useState<string>(
    urlSite || localStorage.getItem('cms_public_site_code') || 'huatian'
  );

  const [siteInfo, setSiteInfo] = useState<SiteInfo | null>(null);
  const [config, setConfig] = useState<PublicSiteConfig>({});
  const [navigation, setNavigation] = useState<NavigationNode[]>([]);
  const [loading, setLoading] = useState(true);

  const changeSite = (code: string) => {
    setSiteCodeState(code);
    localStorage.setItem('cms_public_site_code', code);
    const newParams = new URLSearchParams(searchParams);
    newParams.set('site', code);
    setSearchParams(newParams);
  };

  useEffect(() => {
    let active = true;
    setLoading(true);

    Promise.allSettled([
      publicApi.getSite(siteCode),
      publicApi.getConfig(siteCode),
      publicApi.getNavigation(siteCode),
    ]).then(([siteRes, configRes, navRes]) => {
      if (!active) return;
      if (siteRes.status === 'fulfilled') setSiteInfo(siteRes.value);
      if (configRes.status === 'fulfilled') setConfig(configRes.value);
      if (navRes.status === 'fulfilled') setNavigation(navRes.value);
      setLoading(false);
    });

    return () => {
      active = false;
    };
  }, [siteCode]);

  return (
    <SiteContext.Provider
      value={{
        siteCode,
        setSiteCode: changeSite,
        config,
        navigation,
        siteInfo,
        loading,
      }}
    >
      <div className="min-h-screen flex flex-col bg-[#faf9f4] text-ink font-sans selection:bg-forest-light selection:text-forest-dark">
        <Navbar
          siteCode={siteCode}
          config={config}
          navigation={navigation}
          onSelectSite={changeSite}
        />
        <main className="flex-1 max-w-[1500px] w-full mx-auto px-4 sm:px-6 lg:px-10 py-8">
          <Outlet />
        </main>
        <Footer config={config} />
      </div>
    </SiteContext.Provider>
  );
};
