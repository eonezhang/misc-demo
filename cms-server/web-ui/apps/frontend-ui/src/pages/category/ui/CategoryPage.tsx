import React from 'react';
import { useSearchParams } from 'react-router-dom';
import { CategoryView } from './CategoryView';
import { getAllArticles } from '../../../entities/content/model/contentData';

export const CategoryPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const initialCategory = searchParams.get('name') || '全部';
  const articles = getAllArticles();

  return <CategoryView articles={articles} initialCategory={initialCategory} />;
};
