import { baseApi } from '../../../shared/api';
import type { AddSiteMemberPayload, SiteMemberItem } from '../model/types';

const membersPath = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}/members`;

export const siteMemberApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getSiteMembers: builder.query<SiteMemberItem[], string>({
      query: membersPath,
      providesTags: ['SiteMember'],
    }),
    // 若操作的是当前登录者本人，其 /me 中的站点角色也会变化
    addSiteMember: builder.mutation<SiteMemberItem, { siteCode: string; payload: AddSiteMemberPayload }>({
      query: ({ siteCode, payload }) => ({ url: membersPath(siteCode), method: 'POST', body: payload }),
      invalidatesTags: ['SiteMember', 'Identity'],
    }),
    removeSiteMember: builder.mutation<void, { siteCode: string; staffAccountId: number }>({
      query: ({ siteCode, staffAccountId }) => ({
        url: `${membersPath(siteCode)}/${staffAccountId}`,
        method: 'DELETE',
      }),
      invalidatesTags: ['SiteMember', 'Identity'],
    }),
  }),
});

export const { useGetSiteMembersQuery, useAddSiteMemberMutation, useRemoveSiteMemberMutation } = siteMemberApi;
