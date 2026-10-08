export interface IMembershipTier {
  id?: number;
  name?: string;
  rankOrder?: number;
  threshold?: number;
  pointMultiplier?: number;
  evaluationMonths?: number;
  benefits?: string | null;
  isActive?: boolean;
  version?: number | null;
}

export const defaultValue: Readonly<IMembershipTier> = {
  isActive: false,
};
