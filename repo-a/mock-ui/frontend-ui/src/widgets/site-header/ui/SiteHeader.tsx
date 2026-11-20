import React, { useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useCurrentSite } from '../../../entities/site';
import { Navbar } from './Navbar';

export const SiteHeader: React.FC = () => {
  const { siteCode, config, navigation } = useCurrentSite();
  const navigate = useNavigate();

  const handleSearch = useCallback(
    (query: string) => navigate(`/articles?q=${encodeURIComponent(query)}`),
    [navigate]
  );

  return <Navbar siteCode={siteCode} config={config} navigation={navigation} onSearch={handleSearch} />;
};
