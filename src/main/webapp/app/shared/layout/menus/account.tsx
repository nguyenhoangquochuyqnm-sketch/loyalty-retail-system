import React from 'react';
import { NavLink as Link } from 'react-router';

import { faSignInAlt, faSignOutAlt, faUser, faUserPlus } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { Role } from 'app/shared/model/loyalty-api.model';

import { NavSubmenu } from './menu-components';

export interface AccountMenuProps {
  isAuthenticated?: boolean;
  userEmail?: string;
  role?: Role | string;
  isWide?: boolean;
  onItemNavigate?: () => void;
}

export const AccountMenu = ({ isAuthenticated = false, userEmail, role, isWide = true, onItemNavigate }: AccountMenuProps) => (
  <NavSubmenu
    id="account-menu"
    menuId="account-submenu"
    icon={faUser}
    label={isAuthenticated ? (userEmail ?? 'Account') : 'Account'}
    isWide={isWide}
    dataCy="accountMenu"
  >
    {isAuthenticated ? (
      <>
        {role && (
          <li className="dropdown-header px-3 py-1 text-uppercase small fw-semibold text-muted" role="presentation">
            Role: {role}
          </li>
        )}
        <li>
          <Link to="/logout" className="site-submenu-link" data-cy="logout" onClick={onItemNavigate}>
            <FontAwesomeIcon icon={faSignOutAlt} aria-hidden="true" />
            <span>Sign out</span>
          </Link>
        </li>
        <li>
          <Link to="/logout?allDevices=true" className="site-submenu-link" data-cy="logoutAllDevices" onClick={onItemNavigate}>
            <FontAwesomeIcon icon={faSignOutAlt} aria-hidden="true" />
            <span>Sign out all devices</span>
          </Link>
        </li>
      </>
    ) : (
      <>
        <li>
          <Link id="login-item" to="/login" className="site-submenu-link" data-cy="login" onClick={onItemNavigate}>
            <FontAwesomeIcon icon={faSignInAlt} aria-hidden="true" />
            <span>Sign in</span>
          </Link>
        </li>
        <li>
          <Link to="/account/register" className="site-submenu-link" data-cy="register" onClick={onItemNavigate}>
            <FontAwesomeIcon icon={faUserPlus} aria-hidden="true" />
            <span>Register</span>
          </Link>
        </li>
      </>
    )}
  </NavSubmenu>
);
