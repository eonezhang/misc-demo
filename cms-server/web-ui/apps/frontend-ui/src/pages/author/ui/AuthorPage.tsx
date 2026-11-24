import React from 'react';
import { useParams } from 'react-router-dom';
import { AuthorView } from './AuthorView';
import { getAuthorById, getAllArticles } from '../../../entities/content/model/contentData';

export const AuthorPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const author = getAuthorById(id || 'lin-xi');
  const articles = getAllArticles();

  return <AuthorView author={author} articles={articles} />;
};
