import React from 'react';
import { Navigate, useSearchParams } from 'react-router-dom';
import { articleListPath, normalizePublicTagSlug } from '../../../entities/article';
import { useSiteCode } from '../../../entities/site';

export const TagPage: React.FC = () => {
  const [searchParams] = useSearchParams();
  const siteCode = useSiteCode();
  const tagLabel = searchParams.get('label')?.trim();
  const tagSlug = tagLabel ? normalizePublicTagSlug(tagLabel) : undefined;

  return <Navigate replace to={articleListPath({ siteCode, tagSlug })} />;
};
