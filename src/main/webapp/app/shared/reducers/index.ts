import { ReducersMapObject } from '@reduxjs/toolkit';

import register from 'app/modules/account/register/register.reducer';
import administration from 'app/modules/administration/administration.reducer';
import loadingBar from 'app/shared/reducers/loading-bar';

import applicationProfile from './application-profile';
import authentication from './authentication';
import locale from './locale';

const rootReducer: ReducersMapObject = {
  authentication,
  locale,
  applicationProfile,
  administration,
  register,
  loadingBar,
};

export default rootReducer;
