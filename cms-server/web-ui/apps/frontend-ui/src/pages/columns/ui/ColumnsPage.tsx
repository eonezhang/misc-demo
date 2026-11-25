import React from 'react';
import { ColumnsView } from './ColumnsView';
import { COLUMNS } from '../../../entities/content';

export const ColumnsPage: React.FC = () => {
  return <ColumnsView columns={COLUMNS} />;
};
