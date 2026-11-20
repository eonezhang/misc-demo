import { baseApi } from '../../../shared/api';
import type { StaffAccountItem } from '../model/types';

export const staffApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getStaffAccounts: builder.query<StaffAccountItem[], void>({
      query: () => '/staff-accounts',
      providesTags: ['Staff'],
    }),
    createStaffAccount: builder.mutation<StaffAccountItem, { username: string; password: string }>({
      query: body => ({ url: '/staff-accounts', method: 'POST', body }),
      invalidatesTags: ['Staff'],
    }),
    updateStaffAccount: builder.mutation<
      StaffAccountItem,
      { id: number; payload: { enabled?: boolean; password?: string } }
    >({
      query: ({ id, payload }) => ({ url: `/staff-accounts/${id}`, method: 'PATCH', body: payload }),
      invalidatesTags: ['Staff'],
    }),
  }),
});

export const { useGetStaffAccountsQuery, useCreateStaffAccountMutation, useUpdateStaffAccountMutation } = staffApi;
