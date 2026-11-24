import React from 'react';
import { useSearchParams } from 'react-router-dom';
import { TagView } from './TagView';
import { TAGS, getAllArticles } from '../../../entities/content/model/contentData';

export const TagPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const initialTag = searchParams.get('label') || undefined;
  const articles = getAllArticles();

  return <TagView tags={TAGS} articles={articles} initialTag={initialTag} />;
};
