import dayjs from 'dayjs';

import { IMember } from 'app/shared/model/member.model';

export interface IIdempotencyKey {
  id?: number;
  idKey?: string;
  responseSnapshot?: string | null;
  createdAt?: dayjs.Dayjs;
  expiresAt?: dayjs.Dayjs;
  member?: IMember;
}

export const defaultValue: Readonly<IIdempotencyKey> = {};
