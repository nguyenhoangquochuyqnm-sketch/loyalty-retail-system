export const MESSAGE_ALERT_HEADER_NAME = 'x-loyaltysystemapp-alert';
export const MESSAGE_ERROR_HEADER_NAME = 'x-loyaltysystemapp-error';
export const MESSAGE_PARAM_HEADER_NAME = 'x-loyaltysystemapp-params';

export const AUTHENTICATION_TOKEN_KEY = 'jhi-authenticationToken';
export const REFRESH_TOKEN_KEY = 'jhi-refreshToken';

export enum Authority {
  CUSTOMER = 'ROLE_CUSTOMER',
  CASHIER = 'ROLE_CASHIER',
  STORE_MANAGER = 'ROLE_STORE_MANAGER',
  ADMIN = 'ROLE_ADMIN',
}

export const ALL_AUTHORITIES: Authority[] = [Authority.CUSTOMER, Authority.CASHIER, Authority.STORE_MANAGER, Authority.ADMIN];

export const toAuthority = (role?: string | null): string | undefined => {
  if (!role) {
    return undefined;
  }
  return role.startsWith('ROLE_') ? role : `ROLE_${role}`;
};
