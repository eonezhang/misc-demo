import React, { useCallback } from 'react';
import { useNavigate } from 'react-router-dom';
import { useLogin } from '../../../features/auth';
import type { LoginCredentials } from '../../../entities/session';
import { LoginView } from './LoginView';

export const LoginPage: React.FC = () => {
  const { login } = useLogin();
  const navigate = useNavigate();

  const handleLogin = useCallback(
    async (credentials: LoginCredentials) => {
      await login(credentials);
      navigate('/');
    },
    [login, navigate]
  );

  return <LoginView onLogin={handleLogin} />;
};
