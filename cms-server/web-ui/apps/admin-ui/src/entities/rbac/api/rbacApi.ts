import { baseApi } from '@/shared/api';
import type { GovernanceSite, PermissionEntry, RoleAssignments, SiteRole } from '../model/types';

const rolesPath = (siteCode: string) => `/sites/${encodeURIComponent(siteCode)}/roles`;
const memberRolesPath = (siteCode: string, staffAccountId: number) =>
  `/sites/${encodeURIComponent(siteCode)}/members/${staffAccountId}/roles`;

export const rbacApi = baseApi.injectEndpoints({
  endpoints: builder => ({
    getGovernanceSites: builder.query<GovernanceSite[], void>({
      query: () => '/sites',
      providesTags: ['PlatformSite'],
    }),
    getSiteRoles: builder.query<SiteRole[], string>({
      query: rolesPath,
      providesTags: ['Role'],
    }),
    getPermissionCatalog: builder.query<PermissionEntry[], void>({
      query: () => '/permissions',
    }),
    createSiteRole: builder.mutation<SiteRole, { siteCode: string; code: string; name: string; permissions: string[] }>({
      query: ({ siteCode, ...body }) => ({ url: rolesPath(siteCode), method: 'POST', body }),
      invalidatesTags: ['Role', 'Identity', 'AuditLog'],
    }),
    updateSiteRole: builder.mutation<SiteRole, { siteCode: string; roleId: number; expectedVersion: number; name: string; permissions: string[] }>({
      query: ({ siteCode, roleId, ...body }) => ({ url: `${rolesPath(siteCode)}/${roleId}`, method: 'PUT', body }),
      invalidatesTags: ['Role', 'Identity', 'AuditLog'],
    }),
    deleteSiteRole: builder.mutation<void, { siteCode: string; roleId: number; expectedVersion: number }>({
      query: ({ siteCode, roleId, expectedVersion }) => ({
        url: `${rolesPath(siteCode)}/${roleId}`, method: 'DELETE', params: { expectedVersion },
      }),
      invalidatesTags: ['Role', 'Identity', 'AuditLog'],
    }),
    getMemberRoles: builder.query<RoleAssignments, { siteCode: string; staffAccountId: number }>({
      query: ({ siteCode, staffAccountId }) => memberRolesPath(siteCode, staffAccountId),
      providesTags: ['SiteMember'],
    }),
    updateMemberRoles: builder.mutation<RoleAssignments, { siteCode: string; staffAccountId: number; expectedVersion: number; roleIds: number[] }>({
      query: ({ siteCode, staffAccountId, ...body }) => ({
        url: memberRolesPath(siteCode, staffAccountId), method: 'PUT', body,
      }),
      invalidatesTags: ['SiteMember', 'Identity', 'AuditLog'],
    }),
  }),
});

export const {
  useGetGovernanceSitesQuery, useGetSiteRolesQuery, useGetPermissionCatalogQuery,
  useCreateSiteRoleMutation, useUpdateSiteRoleMutation, useDeleteSiteRoleMutation,
  useGetMemberRolesQuery, useUpdateMemberRolesMutation,
} = rbacApi;