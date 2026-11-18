import { hasAnyAuthority } from 'app/shared/auth/private-route';
import { Authority } from 'app/shared/jhipster/constants';

export const getRoleHomePath = (authorities?: string[] | null): string => {
  if (!authorities || authorities.length === 0) {
    return '/';
  }
  if (hasAnyAuthority(authorities, [Authority.CUSTOMER])) {
    return '/customer';
  }
  if (hasAnyAuthority(authorities, [Authority.CASHIER])) {
    return '/pos';
  }
  if (hasAnyAuthority(authorities, [Authority.STORE_MANAGER])) {
    return '/manager/cashiers';
  }
  if (hasAnyAuthority(authorities, [Authority.ADMIN])) {
    return '/admin/stores';
  }
  return '/';
};
