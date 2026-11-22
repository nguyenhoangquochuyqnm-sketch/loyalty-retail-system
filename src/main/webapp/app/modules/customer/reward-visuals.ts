import { IconDefinition } from '@fortawesome/fontawesome-svg-core';
import { faCrown, faGift, faMugHot, faPercent, faTags, faUtensils } from '@fortawesome/free-solid-svg-icons';

import { DiscountType } from 'app/shared/model/enumerations/discount-type.model';
import { formatVnd } from 'app/shared/util/format-utils';

export type RewardVisualCategory = 'vip' | 'beverage' | 'dining' | 'merch' | 'percent' | 'cash';

export interface RewardVisualTheme {
  category: RewardVisualCategory;
  categoryLabel: string;
  discountTypeLabel: string;
  themeClass: string;
  patternClass: string;
  icon: IconDefinition;
}

export interface DiscountHero {
  value: string;
  unit: string;
}

interface ThemeDefinition {
  category: RewardVisualCategory;
  categoryLabel: string;
  themeClass: string;
  icon: IconDefinition;
  matcher?: RegExp;
}

const THEME_DEFINITIONS: ThemeDefinition[] = [
  {
    category: 'vip',
    categoryLabel: 'VIP Exclusive',
    themeClass: 'loyalty-theme--vip',
    icon: faCrown,
    matcher: /\b(diamond|platinum|vip|luxury|lounge|exclusive|elite|catering|gold)\b/i,
  },
  {
    category: 'beverage',
    categoryLabel: 'Beverage',
    themeClass: 'loyalty-theme--beverage',
    icon: faMugHot,
    matcher: /\b(coffee|espresso|latte|drink|beverage|tea|matcha|juice|smoothie|morning|cafe|barista)\b/i,
  },
  {
    category: 'dining',
    categoryLabel: 'Food & Bakery',
    themeClass: 'loyalty-theme--dining',
    icon: faUtensils,
    matcher: /\b(bakery|pastry|cake|bread|food|combo|meal|dining|lunch|dinner|weekend|snack|pair)\b/i,
  },
  {
    category: 'merch',
    categoryLabel: 'Gift & Merch',
    themeClass: 'loyalty-theme--merch',
    icon: faGift,
    matcher: /\b(mug|hamper|gift|merch|merchandise|tumbler|bag|box|exchange|bundle)\b/i,
  },
];

const FALLBACK_THEMES: Record<DiscountType, Omit<ThemeDefinition, 'matcher'>> = {
  [DiscountType.PERCENT]: {
    category: 'percent',
    categoryLabel: 'Rate Discount',
    themeClass: 'loyalty-theme--percent',
    icon: faPercent,
  },
  [DiscountType.FIXED]: {
    category: 'cash',
    categoryLabel: 'Cash Voucher',
    themeClass: 'loyalty-theme--cash',
    icon: faTags,
  },
};

export const getRewardVisualTheme = (params: {
  name: string;
  description?: string | null;
  discountType: DiscountType;
  discountValue: number;
  pointsRequired?: number;
}): RewardVisualTheme => {
  const { name, description, discountType, discountValue, pointsRequired } = params;
  const searchText = `${name} ${description ?? ''}`;

  const isHighTierReward =
    (pointsRequired != null && pointsRequired >= 1500) || (discountType === DiscountType.FIXED && discountValue >= 500000);

  let matched = THEME_DEFINITIONS.find(def => def.matcher?.test(searchText));
  if (!matched && isHighTierReward) {
    matched = THEME_DEFINITIONS[0];
  }

  const resolved = matched ?? FALLBACK_THEMES[discountType];
  const isPercent = discountType === DiscountType.PERCENT;

  return {
    category: resolved.category,
    categoryLabel: resolved.categoryLabel,
    discountTypeLabel: isPercent ? '% Rate' : 'Fixed ₫',
    themeClass: resolved.themeClass,
    patternClass: isPercent ? 'loyalty-pattern--dots' : 'loyalty-pattern--stripes',
    icon: resolved.icon,
  };
};

export const formatDiscountHero = (discountType: DiscountType, discountValue: number): DiscountHero => {
  if (discountType === DiscountType.PERCENT) {
    return {
      value: `${Number(discountValue)}%`,
      unit: 'OFF',
    };
  }
  return {
    value: formatVnd(discountValue),
    unit: 'OFF',
  };
};
