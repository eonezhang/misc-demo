import { http, HttpResponse } from '@cms/test-utils/msw-node';
import { act } from '@testing-library/react';
import { renderWithProviders, screen, server, waitFor } from './test-utils';
import { createMockStaffIdentity } from '../src/shared/mocks';
import { SiteRolesPage } from '../src/pages/site-roles';
import { SiteMembersPage } from '../src/pages/site-members';
import { baseApi } from '../src/shared/api';

const roles = [
  { id: 1, code: 'EDITOR', name: '编辑', builtIn: true, version: 3, permissions: ['article:create'] },
  { id: 2, code: 'REVIEWER', name: '审核', builtIn: false, version: 0, permissions: ['article:approve'] },
  { id: 3, code: 'WRITER', name: '作者', builtIn: false, version: 0, permissions: ['article:create'] },
];

function commonHandlers() {
  server.use(
    http.get('/api/admin/me', () => HttpResponse.json(createMockStaffIdentity({
      sites: [{ siteCode: 'huatian', role: 'ADMIN', roles: ['ADMIN'],
        permissions: ['role:manage', 'staffAccount:manage', 'article:create'] }],
    }))),
    http.get('/api/admin/sites/:siteCode/roles', () => HttpResponse.json(roles)),
    http.get('/api/admin/permissions', () => HttpResponse.json([
      { code: 'article:create', group: 'article', label: '创建文章' },
      { code: 'article:approve', group: 'article', label: '审核通过' },
    ]))
  );
}

describe('站点角色治理', () => {
  it('编辑角色时只能新增操作者拥有的权限并提交版本', async () => {
    commonHandlers();
    let submitted: unknown;
    server.use(http.put('/api/admin/sites/:siteCode/roles/:roleId', async ({ request }) => {
      submitted = await request.json();
      return HttpResponse.json({ ...roles[0], version: 4, permissions: [] });
    }));
    const { user } = renderWithProviders(<SiteRolesPage />, {
      route: '/site-roles', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    await user.click(await screen.findByRole('button', { name: /编辑/ }));
    expect(screen.getByLabelText(/审核通过/)).toBeDisabled();
    await user.click(screen.getByLabelText(/创建文章/));
    await user.click(screen.getByRole('button', { name: '保存' }));
    await waitFor(() => expect(submitted).toMatchObject({ expectedVersion: 3, name: '编辑', permissions: [] }));
  });

  it('后台刷新角色时仍使用开始编辑时的版本', async () => {
    commonHandlers();
    let revision = 3;
    let requests = 0;
    let submitted: unknown;
    server.use(
      http.get('/api/admin/sites/:siteCode/roles', () => {
        requests += 1;
        return HttpResponse.json([{ ...roles[0], version: revision }]);
      }),
      http.put('/api/admin/sites/:siteCode/roles/:roleId', async ({ request }) => {
        submitted = await request.json();
        return HttpResponse.json({ code: 'RBAC_ROLE_VERSION_CONFLICT' }, { status: 409 });
      })
    );
    const { user, store } = renderWithProviders(<SiteRolesPage />, {
      route: '/site-roles', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    await user.click(await screen.findByRole('button', { name: /编辑/ }));
    revision = 9;
    act(() => { store.dispatch(baseApi.util.invalidateTags(['Role'])); });
    await waitFor(() => expect(requests).toBeGreaterThan(1));
    await user.click(screen.getByRole('button', { name: '保存' }));
    await waitFor(() => expect(submitted).toMatchObject({ expectedVersion: 3 }));
  });

  it('管理成员时提交多角色集合并禁止新增越权角色', async () => {
    commonHandlers();
    let submitted: unknown;
    server.use(
      http.get('/api/admin/sites/:siteCode/members', () => HttpResponse.json([
        { staffAccountId: 9, username: 'test-editor', role: 'EDITOR', roles: ['EDITOR'], joinedAt: null },
      ])),
      http.get('/api/admin/sites/:siteCode/members/:staffAccountId/roles', () =>
        HttpResponse.json({ membershipId: 4, version: 2, roleIds: [1] })),
      http.put('/api/admin/sites/:siteCode/members/:staffAccountId/roles', async ({ request }) => {
        submitted = await request.json();
        return HttpResponse.json({ membershipId: 4, version: 3, roleIds: [1, 3] });
      })
    );
    const { user } = renderWithProviders(<SiteMembersPage />, {
      route: '/site-members', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    await user.click(await screen.findByRole('button', { name: '管理 test-editor 的角色' }));
    expect(await screen.findByLabelText(/审核/)).toBeDisabled();
    await user.click(screen.getByLabelText(/作者/));
    await user.click(screen.getByRole('button', { name: '保存' }));
    await waitFor(() => expect(submitted).toMatchObject({ expectedVersion: 2, roleIds: [1, 3] }));
  });

  it('成员角色弹窗可通过 Escape 关闭并恢复焦点', async () => {
    commonHandlers();
    server.use(
      http.get('/api/admin/sites/:siteCode/members', () => HttpResponse.json([
        { staffAccountId: 9, username: 'test-editor', role: 'EDITOR', roles: ['EDITOR'], joinedAt: null },
      ])),
      http.get('/api/admin/sites/:siteCode/members/:staffAccountId/roles', () =>
        HttpResponse.json({ membershipId: 4, version: 2, roleIds: [1] }))
    );
    const { user } = renderWithProviders(<SiteMembersPage />, {
      route: '/site-members', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    const opener = await screen.findByRole('button', { name: '管理 test-editor 的角色' });
    await user.click(opener);
    expect(await screen.findByRole('dialog')).toBeInTheDocument();
    await user.keyboard('{Escape}');
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();
    expect(opener).toHaveFocus();
  });

  it('成员角色后台刷新时保留编辑内容和原始版本', async () => {
    commonHandlers();
    let revision = 2;
    let requests = 0;
    let submitted: unknown;
    server.use(
      http.get('/api/admin/sites/:siteCode/members', () => HttpResponse.json([
        { staffAccountId: 9, username: 'test-editor', role: 'EDITOR', roles: ['EDITOR'], joinedAt: null },
      ])),
      http.get('/api/admin/sites/:siteCode/members/:staffAccountId/roles', () => {
        requests += 1;
        return HttpResponse.json({ membershipId: 4, version: revision, roleIds: [1] });
      }),
      http.put('/api/admin/sites/:siteCode/members/:staffAccountId/roles', async ({ request }) => {
        submitted = await request.json();
        return HttpResponse.json({ code: 'RBAC_MEMBERSHIP_VERSION_CONFLICT' }, { status: 409 });
      })
    );
    const { user, store } = renderWithProviders(<SiteMembersPage />, {
      route: '/site-members', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    await user.click(await screen.findByRole('button', { name: '管理 test-editor 的角色' }));
    await user.click(await screen.findByLabelText(/作者/));
    revision = 9;
    act(() => { store.dispatch(baseApi.util.invalidateTags(['SiteMember'])); });
    await waitFor(() => expect(requests).toBeGreaterThan(1));
    await user.click(screen.getByRole('button', { name: '保存' }));
    await waitFor(() => expect(submitted).toMatchObject({ expectedVersion: 2, roleIds: [1, 3] }));
  });

  it('平台超管可选择后端返回的员工账号加入站点', async () => {
    let submitted: unknown;
    server.use(
      http.get('/api/admin/me', () => HttpResponse.json(createMockStaffIdentity({ platformRole: 'SUPER_ADMIN', sites: [] }))),
      http.get('/api/admin/sites/:siteCode/members', () => HttpResponse.json([])),
      http.get('/api/admin/sites/:siteCode/roles', () => HttpResponse.json(roles)),
      http.get('/api/admin/staff-accounts', () => HttpResponse.json([
        { staffAccountId: 9, username: 'test-editor', enabled: true, createdAt: '2026-01-01T00:00:00Z' },
      ])),
      http.post('/api/admin/sites/:siteCode/members', async ({ request }) => {
        submitted = await request.json();
        return HttpResponse.json({ staffAccountId: 9, username: 'test-editor', role: 'EDITOR', roles: ['EDITOR'] });
      })
    );
    const { user } = renderWithProviders(<SiteMembersPage />, {
      route: '/site-members', preloadedState: { currentSite: { siteCode: 'huatian' } },
    });
    await user.click(await screen.findByRole('button', { name: '添加成员' }));
    await screen.findByRole('option', { name: 'test-editor' });
    await user.selectOptions(screen.getByLabelText('后台账号'), '9');
    await user.click(screen.getByRole('button', { name: '添加' }));
    await waitFor(() => expect(submitted).toMatchObject({ staffAccountId: 9, role: 'EDITOR' }));
  });
});