import React from 'react';
import { SitemapView } from './SitemapView';
import { getAllArticles } from '../../../entities/content';

export const SitemapPage: React.FC = () => {
  const articles = getAllArticles();
  return <SitemapView articles={articles} />;
};
