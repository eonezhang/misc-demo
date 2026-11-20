import { baseApi } from '../../../shared/api';
import type { LoginCredentials, StaffIdentity } from '../model/types';

export const sessionApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getMe: builder.query<StaffIdentity, void>({
      query: () => '/me',
      transformResponse: (data: StaffIdentity) => {
        const sites = data.sites ?? data.siteMemberships ?? [];
        return { ...data, sites, siteMemberships: sites };
      },
      providesTags: ['Identity'],
    }),
    login: builder.mutation<void, LoginCredentials>({
      query: credentials => ({ url: '/login', method: 'POST', body: credentials }),
    }),
    logout: builder.mutation<void, void>({
      query: () => ({ url: '/logout', method: 'POST', body: {} }),
    }),
  }),
});

export const { useGetMeQuery, useLoginMutation, useLogoutMutation } = sessionApi;
