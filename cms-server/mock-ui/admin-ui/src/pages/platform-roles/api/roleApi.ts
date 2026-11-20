import { baseApi } from '../../../shared/api';
import type { RolePermissions } from '../model/types';

export const roleApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getRoles: builder.query<RolePermissions[], void>({
      query: () => '/roles',
      providesTags: ['Role'],
    }),
    // /me 中的站点权限由角色映射派生
    updateRolePermissions: builder.mutation<RolePermissions, { role: string; permissions: string[] }>({
      query: ({ role, permissions }) => ({
        url: `/roles/${encodeURIComponent(role)}/permissions`,
        method: 'PUT',
        body: { permissions },
      }),
      invalidatesTags: ['Role', 'Identity'],
    }),
  }),
});

export const { useGetRolesQuery, useUpdateRolePermissionsMutation } = roleApi;
