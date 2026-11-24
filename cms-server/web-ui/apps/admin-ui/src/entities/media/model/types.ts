export type MediaType = 'IMAGE' | 'VIDEO' | 'AUDIO';

export interface MediaItem {
  id: number;
  siteId: number;
  type: MediaType;
  originalFilename: string;
  relativeAddress: string;
  thumbnailAddress: string | null;
  size: number;
  uploaderId: number;
  uploaderUsername: string;
  createdAt: string;
  url: string;
  thumbnailUrl: string | null;
}

export interface MediaQueryParams {
  siteCode: string;
  type?: MediaType;
  q?: string;
  uploaderId?: number;
  from?: string;
  to?: string;
  sort?: string;
  page?: number;
  size?: number;
}
