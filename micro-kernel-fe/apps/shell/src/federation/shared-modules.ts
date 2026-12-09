/**
 * 宿主 shared 模块实例表。
 * 静态导入实际模块并暴露给 MF runtime 的 shared.lib，
 * 保证 React/Router/Redux/i18n 只存在宿主单一实例。
 */

import * as react from 'react';
import * as reactJsxRuntime from 'react/jsx-runtime';
import * as reactDom from 'react-dom';
import * as reactDomClient from 'react-dom/client';
import * as reactRouter from 'react-router';
import * as redux from 'redux';
import * as reactRedux from 'react-redux';
import * as rtk from '@reduxjs/toolkit';
import * as rtkQueryReact from '@reduxjs/toolkit/query/react';
import * as i18next from 'i18next';
import * as reactI18next from 'react-i18next';

/** 名称 → 实际模块实例。 */
export const SHARED_MODULE_INSTANCES: Record<string, unknown> = {
  react,
  'react/jsx-runtime': reactJsxRuntime,
  'react-dom': reactDom,
  'react-dom/client': reactDomClient,
  'react-router': reactRouter,
  redux,
  'react-redux': reactRedux,
  '@reduxjs/toolkit': rtk,
  '@reduxjs/toolkit/query/react': rtkQueryReact,
  i18next,
  'react-i18next': reactI18next,
};

/** 名称 → 版本（用于 runtime shared 声明）。 */
export const SHARED_MODULE_VERSIONS: Record<string, string> = {
  react: '19.3.1',
  'react/jsx-runtime': '19.3.1',
  'react-dom': '19.3.1',
  'react-dom/client': '19.3.1',
  'react-router': '7.18.6',
  redux: '5.0.1',
  'react-redux': '9.3.1',
  '@reduxjs/toolkit': '2.15.0',
  '@reduxjs/toolkit/query/react': '2.15.0',
  i18next: '25.6.2',
  'react-i18next': '16.2.4',
};
