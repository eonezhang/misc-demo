import React from 'react';
import { useCurrentSite } from '../../../entities/site';
import { Footer } from './Footer';

export const SiteFooter: React.FC = () => {
  const { config } = useCurrentSite();
  return <Footer config={config} />;
};
