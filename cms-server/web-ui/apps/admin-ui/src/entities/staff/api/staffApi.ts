import { baseApi } from '../../../shared/api';
import type { StaffAccountItem } from '../model/types';

type StaffAccountResponse = Omit<StaffAccountItem, 'id'> & { staffAccountId: number };

const toStaffAccount = ({ staffAccountId, ...account }: StaffAccountResponse): StaffAccountItem => ({
  ...account,
  id: staffAccountId,
});

export const staffApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getStaffAccounts: builder.query<StaffAccountItem[], void>({
      query: () => '/staff-accounts',
      transformResponse: (accounts: StaffAccountResponse[]) => accounts.map(toStaffAccount),
      providesTags: ['Staff'],
    }),
    createStaffAccount: builder.mutation<StaffAccountItem, { username: string; password: string }>({
      query: body => ({ url: '/staff-accounts', method: 'POST', body }),
      transformResponse: toStaffAccount,
      invalidatesTags: ['Staff'],
    }),
    updateStaffAccount: builder.mutation<
      StaffAccountItem,
      { id: number; payload: { enabled?: boolean; password?: string } }
    >({
      query: ({ id, payload }) => ({ url: `/staff-accounts/${id}`, method: 'PATCH', body: payload }),
      transformResponse: toStaffAccount,
      invalidatesTags: ['Staff'],
    }),
  }),
});

export const { useGetStaffAccountsQuery, useCreateStaffAccountMutation, useUpdateStaffAccountMutation } = staffApi;
