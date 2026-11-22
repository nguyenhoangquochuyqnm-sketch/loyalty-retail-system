import './header.scss';

import React, { useCallback, useEffect, useRef, useState } from 'react';
import { Translate } from 'react-jhipster';
import { NavLink as Link } from 'react-router';

import {
  faBars,
  faCashRegister,
  faChartBar,
  faClockRotateLeft,
  faGift,
  faHome,
  faReceipt,
  faTicket,
  faUsers,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';
import LoadingBar, { LoadingBarRef } from 'react-top-loading-bar';

import { useAppSelector } from 'app/config/store';
import { hasAnyAuthority } from 'app/shared/auth/private-route';
import { Authority } from 'app/shared/jhipster/constants';
import { Role } from 'app/shared/model/loyalty-api.model';

import { AccountMenu } from '../menus';
import { Brand } from './header-components';

export interface IHeaderProps {
  isAuthenticated: boolean;
  isAdmin: boolean;
  authorities?: string[];
  userEmail?: string;
  role?: Role | string;
  ribbonEnv: string;
  isInProduction: boolean;
  isOpenAPIEnabled: boolean;
  currentLocale?: string;
  hasSidebar?: boolean;
  sidebarOpen?: boolean;
  onToggleSidebar?: () => void;
  sidebarToggleRef?: React.RefObject<HTMLButtonElement | null>;
}

const Header = (props: IHeaderProps) => {
  const headerRef = useRef<HTMLElement>(null);
  const innerRef = useRef<HTMLDivElement>(null);
  const menuRef = useRef<HTMLUListElement>(null);
  const loadingBarRef = useRef<LoadingBarRef>(null);

  const loadingCount = useAppSelector(state => state.loadingBar.count);
  const authorities = props.authorities ?? [];
  const isCustomer = hasAnyAuthority(authorities, [Authority.CUSTOMER]);
  const isCashier = hasAnyAuthority(authorities, [Authority.CASHIER]);
  const isStoreManager = hasAnyAuthority(authorities, [Authority.STORE_MANAGER]);
  const isAdmin = props.isAdmin || hasAnyAuthority(authorities, [Authority.ADMIN]);

  const [isWide, setIsWide] = useState<boolean>(() => typeof ResizeObserver === 'undefined');
  const [isMeasuring, setIsMeasuring] = useState(false);
  const isWideRef = useRef(isWide);

  useEffect(() => {
    isWideRef.current = isWide;
  }, [isWide]);

  useEffect(() => {
    if (loadingCount > 0) {
      loadingBarRef.current?.continuousStart();
    } else {
      loadingBarRef.current?.complete();
    }
  }, [loadingCount]);

  const closeCollapsedMenu = useCallback(() => {
    const menu = menuRef.current as (HTMLUListElement & { hidePopover?: () => void }) | null;
    if (!isWide && menu && typeof menu.hidePopover === 'function') {
      try {
        menu.hidePopover();
      } catch {
        // Ignore when popover is not open
      }
    }
  }, [isWide]);

  useEffect(() => {
    const header = headerRef.current;
    const inner = innerRef.current;
    const menu = menuRef.current as
      | (HTMLUListElement & {
          showPopover?: () => void;
          hidePopover?: () => void;
        })
      | null;

    if (!header || !inner || !menu || typeof ResizeObserver === 'undefined') {
      return undefined;
    }

    let lastHeaderWidth = 0;
    let rafId = 0;

    const measureLayout = () => {
      const wasOpen = !isWideRef.current && typeof menu.matches === 'function' && menu.matches(':popover-open');
      setIsMeasuring(true);
      header.classList.add('is-measuring', 'is-wide');
      menu.removeAttribute('popover');

      const fitsInline = inner.scrollWidth <= inner.clientWidth + 1;

      if (!fitsInline) {
        header.classList.remove('is-wide');
        menu.setAttribute('popover', 'auto');
        if (wasOpen && typeof menu.showPopover === 'function') {
          try {
            menu.showPopover();
          } catch {
            // Ignore if popover cannot reopen
          }
        }
      }

      isWideRef.current = fitsInline;
      setIsWide(fitsInline);

      cancelAnimationFrame(rafId);
      rafId = requestAnimationFrame(() => {
        header.classList.remove('is-measuring');
        setIsMeasuring(false);
      });
    };

    measureLayout();

    const observer = new ResizeObserver(entries => {
      const currentWidth = entries[0]?.contentRect?.width ?? header.clientWidth;
      if (isWideRef.current || currentWidth > lastHeaderWidth) {
        measureLayout();
      }
      lastHeaderWidth = currentWidth;
    });

    observer.observe(header);
    observer.observe(menu);

    return () => {
      cancelAnimationFrame(rafId);
      observer.disconnect();
    };
  }, [props.isAuthenticated, isCustomer, isCashier, isStoreManager, isAdmin, props.isOpenAPIEnabled]);

  useEffect(() => {
    const menu = menuRef.current;
    if (!menu) {
      return;
    }
    if (isWide) {
      menu.removeAttribute('popover');
    } else {
      menu.setAttribute('popover', 'auto');
    }
  }, [isWide]);

  const renderDevRibbon = () =>
    !props.isInProduction ? (
      <span className="ribbon dev env-badge" data-cy="devRibbon">
        <Translate contentKey={`global.ribbon.${props.ribbonEnv}`} />
      </span>
    ) : null;

  return (
    <div id="app-header">
      <LoadingBar ref={loadingBarRef} className="loading-bar" color="#818cf8" />
      <header
        ref={headerRef}
        data-cy="navbar"
        className={`site-header navbar ${isWide ? 'is-wide' : ''} ${isMeasuring ? 'is-measuring' : ''} ${props.hasSidebar ? 'has-sidebar' : ''}`.trim()}
      >
        <div ref={innerRef} className="header-inner">
          <div className="brand-cluster">
            {props.hasSidebar && (
              <button
                ref={props.sidebarToggleRef}
                type="button"
                className="sidebar-toggle-button"
                aria-label="Toggle Control Panel"
                aria-expanded={Boolean(props.sidebarOpen)}
                aria-controls="control-panel-sidebar"
                onClick={props.onToggleSidebar}
                data-cy="controlPanelToggleBtn"
              >
                <FontAwesomeIcon icon={faBars} aria-hidden="true" />
              </button>
            )}
            <Brand />
            {renderDevRibbon()}
          </div>
          <nav className="site-nav" aria-label="Primary">
            <button className="menu-button" type="button" aria-controls="site-menu" popoverTarget="site-menu" popoverTargetAction="toggle">
              <FontAwesomeIcon icon={faBars} aria-hidden="true" />
              <span>Menu</span>
            </button>

            <ul ref={menuRef} id="site-menu" className="site-menu">
              {!props.isAuthenticated && (
                <li>
                  <Link to="/" end className="site-nav-link" onClick={closeCollapsedMenu}>
                    <FontAwesomeIcon icon={faHome} aria-hidden="true" />
                    <span>Home</span>
                  </Link>
                </li>
              )}

              {props.isAuthenticated && isCustomer && (
                <>
                  <li>
                    <Link to="/customer" end className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faHome} aria-hidden="true" />
                      <span>Dashboard</span>
                    </Link>
                  </li>
                  <li>
                    <Link to="/customer/rewards" className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faGift} aria-hidden="true" />
                      <span>Rewards</span>
                    </Link>
                  </li>
                  <li>
                    <Link to="/customer/vouchers" className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faTicket} aria-hidden="true" />
                      <span>My Vouchers</span>
                    </Link>
                  </li>
                  <li>
                    <Link to="/customer/ledger" className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faClockRotateLeft} aria-hidden="true" />
                      <span>Ledger</span>
                    </Link>
                  </li>
                  <li>
                    <Link to="/customer/invoices" className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faReceipt} aria-hidden="true" />
                      <span>Invoices</span>
                    </Link>
                  </li>
                </>
              )}

              {props.isAuthenticated && isCashier && (
                <li>
                  <Link to="/pos" className="site-nav-link" onClick={closeCollapsedMenu}>
                    <FontAwesomeIcon icon={faCashRegister} aria-hidden="true" />
                    <span>POS Terminal</span>
                  </Link>
                </li>
              )}

              {props.isAuthenticated && isStoreManager && (
                <>
                  <li>
                    <Link to="/manager/cashiers" className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faUsers} aria-hidden="true" />
                      <span>Cashiers</span>
                    </Link>
                  </li>
                  <li>
                    <Link to="/reports" className="site-nav-link" onClick={closeCollapsedMenu}>
                      <FontAwesomeIcon icon={faChartBar} aria-hidden="true" />
                      <span>Revenue Reports</span>
                    </Link>
                  </li>
                </>
              )}

              <AccountMenu
                isAuthenticated={props.isAuthenticated}
                userEmail={props.userEmail}
                role={props.role}
                isWide={isWide}
                onItemNavigate={closeCollapsedMenu}
              />
            </ul>
          </nav>
        </div>
      </header>
      {props.isAuthenticated && isCustomer && (
        <nav className="mobile-bottom-nav" aria-label="Customer mobile" data-cy="customerMobileNav">
          <Link to="/customer" end className="mobile-bottom-nav__link">
            <FontAwesomeIcon icon={faHome} aria-hidden="true" />
            <span>Dashboard</span>
          </Link>
          <Link to="/customer/rewards" className="mobile-bottom-nav__link">
            <FontAwesomeIcon icon={faGift} aria-hidden="true" />
            <span>Rewards</span>
          </Link>
          <Link to="/customer/vouchers" className="mobile-bottom-nav__link">
            <FontAwesomeIcon icon={faTicket} aria-hidden="true" />
            <span>Vouchers</span>
          </Link>
          <Link to="/customer/ledger" className="mobile-bottom-nav__link">
            <FontAwesomeIcon icon={faClockRotateLeft} aria-hidden="true" />
            <span>Ledger</span>
          </Link>
          <Link to="/customer/invoices" className="mobile-bottom-nav__link">
            <FontAwesomeIcon icon={faReceipt} aria-hidden="true" />
            <span>Invoices</span>
          </Link>
        </nav>
      )}
    </div>
  );
};

export default Header;
