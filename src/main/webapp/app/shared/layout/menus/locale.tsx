import React from 'react';

import { faFlag } from '@fortawesome/free-solid-svg-icons';

import { languages, locales } from 'app/config/translation';

import { NavSubmenu } from './menu-components';

export const LocaleMenu = ({
  currentLocale,
  onClick,
  isWide = true,
}: {
  currentLocale: string;
  onClick: (locale: string) => void;
  isWide?: boolean;
}) =>
  Object.keys(languages).length > 1 && (
    <NavSubmenu
      id="locale-menu"
      menuId="locale-submenu"
      icon={faFlag}
      label={currentLocale ? languages[currentLocale].name : 'Language'}
      isWide={isWide}
    >
      {locales.map(locale => (
        <li key={locale}>
          <button type="button" className="site-submenu-link border-0 bg-transparent w-100 text-start" onClick={() => onClick(locale)}>
            {languages[locale].name}
          </button>
        </li>
      ))}
    </NavSubmenu>
  );
