import React from 'react';
import { SearchView } from './SearchView';
import { getAllArticles } from '../../../entities/content/model/contentData';

export const SearchPage: React.FC = () => {
  const articles = getAllArticles();
  return <SearchView articles={articles} />;
};
