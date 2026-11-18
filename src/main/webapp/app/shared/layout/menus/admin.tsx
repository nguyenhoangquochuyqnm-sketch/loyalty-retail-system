import React from 'react';
import { NavLink as Link } from 'react-router';

import {
  faAward,
  faBook,
  faChartBar,
  faClipboardList,
  faCogs,
  faGift,
  faHeart,
  faSliders,
  faStore,
  faTags,
  faUsersCog,
  faUserTie,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

import { NavSubmenu } from './menu-components';

export interface AdminMenuProps {
  showOpenAPI?: boolean;
  isWide?: boolean;
  onItemNavigate?: () => void;
}

export const AdminMenu = ({ showOpenAPI = false, isWide = true, onItemNavigate }: AdminMenuProps) => (
  <NavSubmenu id="admin-menu" menuId="admin-submenu" icon={faUsersCog} label="Admin" isWide={isWide} dataCy="adminMenu">
    <li>
      <Link to="/admin/stores" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faStore} aria-hidden="true" />
        <span>Stores</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/store-managers" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faUserTie} aria-hidden="true" />
        <span>Store Managers</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/catalog" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faTags} aria-hidden="true" />
        <span>Products &amp; Categories</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/earning-rules" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faSliders} aria-hidden="true" />
        <span>Earning Rules</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/rewards" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faGift} aria-hidden="true" />
        <span>Rewards &amp; Vouchers</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/membership-tiers" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faAward} aria-hidden="true" />
        <span>Membership Tiers</span>
      </Link>
    </li>
    <li>
      <Link to="/reports" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faChartBar} aria-hidden="true" />
        <span>Reports</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/system-config" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faCogs} aria-hidden="true" />
        <span>System Config</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/audit-logs" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faClipboardList} aria-hidden="true" />
        <span>Audit Logs</span>
      </Link>
    </li>
    <li>
      <Link to="/admin/health" className="site-submenu-link" onClick={onItemNavigate}>
        <FontAwesomeIcon icon={faHeart} aria-hidden="true" />
        <span>System Health</span>
      </Link>
    </li>
    {showOpenAPI && (
      <li>
        <Link to="/admin/docs" className="site-submenu-link" onClick={onItemNavigate}>
          <FontAwesomeIcon icon={faBook} aria-hidden="true" />
          <span>API Docs</span>
        </Link>
      </li>
    )}
  </NavSubmenu>
);
