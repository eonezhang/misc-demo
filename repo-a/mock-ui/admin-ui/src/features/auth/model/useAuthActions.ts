import { useCallback } from 'react';
import { useDispatch } from 'react-redux';
import { useNavigate } from 'react-router-dom';
import {
  useGetMeQuery,
  useLoginMutation,
  useLogoutMutation,
  type LoginCredentials,
} from '../../../entities/session';
import { baseApi } from '../../../shared/api';

// 登录成功后等身份重新加载完再返回，调用方即可安全跳转到受保护页面
export function useLogin() {
  const [login, { isLoading }] = useLoginMutation();
  const { refetch } = useGetMeQuery();

  const submit = useCallback(
    async (credentials: LoginCredentials) => {
      await login(credentials).unwrap();
      await refetch();
    },
    [login, refetch]
  );

  return { login: submit, isLoading };
}

export function useLogout() {
  const [logout] = useLogoutMutation();
  const dispatch = useDispatch();
  const navigate = useNavigate();

  return useCallback(async () => {
    try {
      await logout().unwrap();
    } finally {
      // 清空全部缓存，避免下一个登录者看到上一个人的数据
      dispatch(baseApi.util.resetApiState());
      navigate('/login');
    }
  }, [logout, dispatch, navigate]);
}
