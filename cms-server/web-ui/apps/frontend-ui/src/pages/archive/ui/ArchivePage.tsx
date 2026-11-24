import React from 'react';
import { ArchiveView } from './ArchiveView';
import { getAllArticles } from '../../../entities/content/model/contentData';

export const ArchivePage: React.FC = () => {
  const articles = getAllArticles();
  return <ArchiveView articles={articles} />;
};
