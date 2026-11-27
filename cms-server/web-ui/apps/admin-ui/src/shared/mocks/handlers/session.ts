import { http, HttpResponse } from 'msw';
import { createMockStaffIdentity } from '../fixtures/session';

export const sessionHandlers = [
  http.get('/api/admin/me', () => {
    return HttpResponse.json(createMockStaffIdentity());
  }),
  http.post('/api/admin/login', async ({ request }) => {
    const body = (await request.json()) as { username?: string; password?: string };
    if (!body.username || !body.password) {
      return HttpResponse.json(
        { status: 400, title: 'Bad Request', detail: '用户名和密码不能为空', code: 'INVALID_CREDENTIALS' },
        { status: 400 }
      );
    }
    return new HttpResponse(null, { status: 204 });
  }),
  http.post('/api/admin/logout', () => {
    return new HttpResponse(null, { status: 204 });
  }),
];
