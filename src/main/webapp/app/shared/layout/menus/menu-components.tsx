import React, { useEffect, useRef, useState } from 'react';

import { IconProp } from '@fortawesome/fontawesome-svg-core';
import { faChevronDown } from '@fortawesome/free-solid-svg-icons';
import { FontAwesomeIcon } from '@fortawesome/react-fontawesome';

export interface NavSubmenuProps {
  id: string;
  menuId: string;
  icon: IconProp;
  label: string;
  isWide: boolean;
  dataCy?: string;
  children: React.ReactNode;
}

const supportsPositionArea = (): boolean =>
  typeof CSS !== 'undefined' && typeof CSS.supports === 'function' && CSS.supports('position-area', 'block-end');

export const NavSubmenu = ({ id, menuId, icon, label, isWide, dataCy, children }: NavSubmenuProps) => {
  const itemRef = useRef<HTMLLIElement>(null);
  const triggerRef = useRef<HTMLButtonElement>(null);
  const submenuRef = useRef<HTMLUListElement>(null);
  const hoverPreviewRef = useRef(false);
  const [narrowOpen, setNarrowOpen] = useState(false);

  useEffect(() => {
    const submenu = submenuRef.current;
    const trigger = triggerRef.current;
    if (!submenu || !trigger) {
      return;
    }

    if (isWide) {
      submenu.setAttribute('popover', 'auto');
      submenu.hidden = false;
      trigger.setAttribute('aria-expanded', 'false');
      setNarrowOpen(false);
    } else {
      submenu.removeAttribute('popover');
      submenu.hidden = !narrowOpen;
      trigger.setAttribute('aria-expanded', String(narrowOpen));
    }
  }, [isWide]);

  useEffect(() => {
    const submenu = submenuRef.current;
    const trigger = triggerRef.current;
    if (!submenu || !trigger || isWide) {
      return;
    }
    submenu.hidden = !narrowOpen;
    trigger.setAttribute('aria-expanded', String(narrowOpen));
  }, [narrowOpen, isWide]);

  useEffect(() => {
    const submenu = submenuRef.current;
    const trigger = triggerRef.current;
    if (!submenu || !trigger || !isWide) {
      return undefined;
    }

    const positionFallback = () => {
      if (supportsPositionArea()) {
        return;
      }
      const triggerRect = trigger.getBoundingClientRect();
      const menuRect = submenu.getBoundingClientRect();
      const top =
        triggerRect.bottom + 8 + menuRect.height > window.innerHeight
          ? Math.max(8, triggerRect.top - menuRect.height - 8)
          : triggerRect.bottom + 8;
      const left = Math.min(Math.max(8, triggerRect.right - menuRect.width), Math.max(8, window.innerWidth - menuRect.width - 8));
      submenu.style.top = `${top}px`;
      submenu.style.left = `${left}px`;
    };

    const handleToggle = (event: Event) => {
      const toggleEvent = event as Event & { newState?: string };
      const open = toggleEvent.newState === 'open';
      trigger.setAttribute('aria-expanded', String(open));
      if (!open) {
        hoverPreviewRef.current = false;
      } else {
        positionFallback();
      }
    };

    submenu.addEventListener('toggle', handleToggle);
    return () => {
      submenu.removeEventListener('toggle', handleToggle);
    };
  }, [isWide]);

  const handleTriggerClick = (event: React.MouseEvent<HTMLButtonElement>) => {
    if (!isWide) {
      event.preventDefault();
      setNarrowOpen(prev => !prev);
      return;
    }
    if (hoverPreviewRef.current) {
      hoverPreviewRef.current = false;
      event.preventDefault();
    }
  };

  const handlePointerEnter = (event: React.PointerEvent<HTMLLIElement>) => {
    if (!isWide || event.pointerType === 'touch') {
      return;
    }
    if (typeof window.matchMedia === 'function' && !window.matchMedia('(hover: hover)').matches) {
      return;
    }
    const submenu = submenuRef.current as (HTMLUListElement & { showPopover?: (opts?: { source?: HTMLElement }) => void }) | null;
    if (submenu && typeof submenu.showPopover === 'function' && !submenu.matches(':popover-open')) {
      try {
        hoverPreviewRef.current = true;
        submenu.showPopover({ source: triggerRef.current ?? undefined });
      } catch {
        hoverPreviewRef.current = false;
      }
    }
  };

  const handlePointerLeave = () => {
    if (!isWide || !hoverPreviewRef.current) {
      return;
    }
    const submenu = submenuRef.current as (HTMLUListElement & { hidePopover?: () => void }) | null;
    if (submenu && typeof submenu.hidePopover === 'function') {
      try {
        submenu.hidePopover();
      } catch {
        // Ignore if not open
      }
    }
    hoverPreviewRef.current = false;
  };

  const handleBlur = (event: React.FocusEvent<HTMLLIElement>) => {
    if (!isWide) {
      return;
    }
    const related = event.relatedTarget as Node | null;
    if (related && itemRef.current && !itemRef.current.contains(related)) {
      const submenu = submenuRef.current as (HTMLUListElement & { hidePopover?: () => void }) | null;
      if (submenu && typeof submenu.hidePopover === 'function') {
        try {
          submenu.hidePopover();
        } catch {
          // Ignore if not open
        }
      }
      hoverPreviewRef.current = false;
    }
  };

  return (
    <li
      ref={itemRef}
      id={id}
      className="nav-dropdown-item"
      data-cy={dataCy}
      onPointerEnter={handlePointerEnter}
      onPointerLeave={handlePointerLeave}
      onBlur={handleBlur}
    >
      <button
        ref={triggerRef}
        type="button"
        className="site-nav-link dropdown-trigger"
        aria-expanded="false"
        aria-controls={menuId}
        onClick={handleTriggerClick}
        popoverTarget={isWide ? menuId : undefined}
      >
        <FontAwesomeIcon icon={icon} aria-hidden="true" />
        <span>{label}</span>
        <FontAwesomeIcon icon={faChevronDown} className="dropdown-caret" aria-hidden="true" />
      </button>
      <ul ref={submenuRef} id={menuId} className="dropdown-list">
        {children}
      </ul>
    </li>
  );
};
