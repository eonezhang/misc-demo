import React from 'react';
import { Navigate, useSearchParams } from 'react-router-dom';
import { articleListPath } from '../../../entities/article';
import { useSiteCode } from '../../../entities/site';

export const SearchPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const siteCode = useSiteCode();
  const q = searchParams.get('q')?.trim();

  return <Navigate replace to={articleListPath({ siteCode, q })} />;
};
