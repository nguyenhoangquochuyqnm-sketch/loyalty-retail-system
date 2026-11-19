import './control-panel-sidebar.scss';

import React, { useEffect, useRef, useState } from 'react';
import { NavLink as Link } from 'react-router';

import { IconProp } from '@fortawesome/fontawesome-svg-core';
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
  faTimes,
  faUserTie,
} from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

export interface ControlPanelSidebarProps {
  open: boolean;
  showOpenAPI?: boolean;
  onClose: () => void;
  toggleButtonRef?: React.RefObject<HTMLButtonElement | null>;
}

interface SidebarNavItem {
  to: string;
  label: string;
  icon: IconProp;
}

interface SidebarNavGroup {
  title: string;
  items: SidebarNavItem[];
}

const DESKTOP_MEDIA_QUERY = '(min-width: 62rem)';

const supportsManualPopover = (): boolean =>
  typeof HTMLElement !== 'undefined' &&
  typeof HTMLElement.prototype.showPopover === 'function' &&
  typeof HTMLElement.prototype.hidePopover === 'function';

export const ControlPanelSidebar = ({ open, showOpenAPI = false, onClose, toggleButtonRef }: ControlPanelSidebarProps) => {
  const sidebarRef = useRef<HTMLElement>(null);
  const closeButtonRef = useRef<HTMLButtonElement>(null);
  const wasOpenRef = useRef(false);

  const [isDesktop, setIsDesktop] = useState<boolean>(() =>
    typeof window !== 'undefined' && typeof window.matchMedia === 'function' ? window.matchMedia(DESKTOP_MEDIA_QUERY).matches : true,
  );

  useEffect(() => {
    if (typeof window === 'undefined' || typeof window.matchMedia !== 'function') {
      return undefined;
    }
    const mql = window.matchMedia(DESKTOP_MEDIA_QUERY);
    const updateMatch = () => {
      const matches = mql.matches;
      setIsDesktop(matches);
      if (matches && open) {
        onClose();
      }
    };
    updateMatch();
    mql.addEventListener('change', updateMatch);
    return () => mql.removeEventListener('change', updateMatch);
  }, [open, onClose]);

  useEffect(() => {
    const el = sidebarRef.current as
      | (HTMLElement & {
          showPopover?: () => void;
          hidePopover?: () => void;
        })
      | null;
    if (!el) {
      return;
    }

    const usePopover = !isDesktop && supportsManualPopover();
    if (usePopover) {
      el.setAttribute('popover', 'manual');
      if (open) {
        try {
          if (!el.matches(':popover-open')) {
            el.showPopover?.();
          }
        } catch {
          // Ignore if element cannot enter top layer in synthetic DOM
        }
      } else {
        try {
          if (el.matches(':popover-open')) {
            el.hidePopover?.();
          }
        } catch {
          // Ignore if already hidden
        }
      }
    } else {
      el.removeAttribute('popover');
    }
  }, [isDesktop, open]);

  useEffect(() => {
    if (!isDesktop && open) {
      wasOpenRef.current = true;
      closeButtonRef.current?.focus({ preventScroll: true });
    } else if (!isDesktop && !open && wasOpenRef.current) {
      wasOpenRef.current = false;
      toggleButtonRef?.current?.focus({ preventScroll: true });
    } else if (isDesktop) {
      wasOpenRef.current = false;
    }
  }, [isDesktop, open, toggleButtonRef]);

  useEffect(() => {
    if (isDesktop || !open) {
      return undefined;
    }
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === 'Escape') {
        onClose();
      }
    };
    const handlePointerDown = (event: PointerEvent) => {
      const el = sidebarRef.current;
      const toggleEl = toggleButtonRef?.current;
      const target = event.target as Node | null;
      if (el && target && !el.contains(target) && !(toggleEl && toggleEl.contains(target))) {
        onClose();
      }
    };
    document.addEventListener('keydown', handleKeyDown);
    document.addEventListener('pointerdown', handlePointerDown);
    return () => {
      document.removeEventListener('keydown', handleKeyDown);
      document.removeEventListener('pointerdown', handlePointerDown);
    };
  }, [isDesktop, open, onClose, toggleButtonRef]);

  const groups: SidebarNavGroup[] = [
    {
      title: 'Branch & Staff',
      items: [
        { to: '/admin/stores', label: 'Stores', icon: faStore },
        { to: '/admin/store-managers', label: 'Store Managers', icon: faUserTie },
      ],
    },
    {
      title: 'Catalog & Loyalty',
      items: [
        { to: '/admin/catalog', label: 'Products & Categories', icon: faTags },
        { to: '/admin/earning-rules', label: 'Earning Rules', icon: faSliders },
        { to: '/admin/rewards', label: 'Rewards & Vouchers', icon: faGift },
        { to: '/admin/membership-tiers', label: 'Membership Tiers', icon: faAward },
      ],
    },
    {
      title: 'Analytics & System',
      items: [
        { to: '/reports', label: 'Reports', icon: faChartBar },
        { to: '/admin/system-config', label: 'System Config', icon: faCogs },
        { to: '/admin/audit-logs', label: 'Audit Logs', icon: faClipboardList },
        { to: '/admin/health', label: 'System Health', icon: faHeart },
        ...(showOpenAPI ? [{ to: '/admin/docs', label: 'API Docs', icon: faBook }] : []),
      ],
    },
  ];

  const handleLinkClick = () => {
    if (!isDesktop && open) {
      onClose();
    }
  };

  return (
    <>
      {!isDesktop && open && !supportsManualPopover() && <div className="control-panel-backdrop" aria-hidden="true" onClick={onClose} />}
      <aside
        ref={sidebarRef}
        id="control-panel-sidebar"
        className={`control-panel-sidebar ${!isDesktop && open ? 'is-drawer-open' : ''}`.trim()}
        role={isDesktop ? undefined : 'dialog'}
        aria-modal={!isDesktop && open ? true : undefined}
        aria-label="Control Panel"
        data-cy="controlPanelSidebar"
        onClick={event => {
          if (!isDesktop && open && event.target === sidebarRef.current) {
            onClose();
          }
        }}
      >
        <div className="control-panel-sidebar__inner">
          <div className="control-panel-sidebar__header">
            <h2 className="control-panel-sidebar__title">Control Panel</h2>
            <button
              ref={closeButtonRef}
              type="button"
              className="control-panel-sidebar__close"
              aria-label="Close control panel"
              onClick={onClose}
              data-cy="controlPanelCloseBtn"
            >
              <FontAwesomeIcon icon={faTimes} aria-hidden="true" />
            </button>
          </div>

          <nav aria-label="Control Panel navigation">
            {groups.map(group => (
              <div key={group.title} className="control-panel-sidebar__group">
                <div className="control-panel-sidebar__group-label">{group.title}</div>
                <ul className="control-panel-sidebar__list">
                  {group.items.map(item => (
                    <li key={item.to}>
                      <Link to={item.to} className="control-panel-sidebar__link" onClick={handleLinkClick}>
                        <FontAwesomeIcon icon={item.icon} aria-hidden="true" />
                        <span>{item.label}</span>
                      </Link>
                    </li>
                  ))}
                </ul>
              </div>
            ))}
          </nav>
        </div>
      </aside>
    </>
  );
};

export default ControlPanelSidebar;
