import React, { useState } from 'react';
import { skipToken } from '@reduxjs/toolkit/query';
import { useGetMediaQuery, useUploadMediaMutation, type MediaItem, type MediaType } from '../../../entities/media';
import { errorMessage } from '../../../shared/api';
import { MediaPickerView } from './MediaPickerView';

interface MediaPickerModalProps {
  siteCode: string;
  isOpen: boolean;
  onClose: () => void;
  onSelect: (media: MediaItem) => void;
  filterType?: MediaType;
}

const EMPTY_ITEMS: MediaItem[] = [];

export const MediaPickerModal: React.FC<MediaPickerModalProps> = ({
  siteCode,
  isOpen,
  onClose,
  onSelect,
  filterType,
}) => {
  const [query, setQuery] = useState('');
  const [type, setType] = useState<MediaType | ''>(filterType || '');
  const { currentData, isFetching } = useGetMediaQuery(
    isOpen ? { siteCode, type: type || undefined, q: query || undefined, size: 30 } : skipToken
  );
  const [uploadMedia, { isLoading: uploading }] = useUploadMediaMutation();

  if (!isOpen) return null;

  const handleUpload = async (file: File) => {
    try {
      const uploaded = await uploadMedia({ siteCode, file }).unwrap();
      onSelect(uploaded);
      onClose();
    } catch (err: unknown) {
      alert(errorMessage(err, '上传失败'));
    }
  };

  const handleSelect = (media: MediaItem) => {
    onSelect(media);
    onClose();
  };

  return (
    <MediaPickerView
      items={currentData?.items ?? EMPTY_ITEMS}
      loading={isFetching && !currentData}
      uploading={uploading}
      query={query}
      type={type}
      showTypeFilter={!filterType}
      onQueryChange={setQuery}
      onTypeChange={setType}
      onUpload={handleUpload}
      onSelect={handleSelect}
      onClose={onClose}
    />
  );
};
