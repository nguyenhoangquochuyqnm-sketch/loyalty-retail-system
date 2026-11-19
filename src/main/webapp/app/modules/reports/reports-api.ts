import axios from 'axios';

import {
  PointsReportResponseDTO,
  ReportGroupBy,
  ReportOptionsResponseDTO,
  RevenueReportResponseDTO,
  TiersReportResponseDTO,
} from 'app/shared/model/loyalty-api.model';

export interface ReportQueryParams {
  from: string;
  to: string;
  groupBy?: ReportGroupBy;
  storeIds?: number[];
}

export const getReportOptions = async (): Promise<ReportOptionsResponseDTO> => {
  const response = await axios.get<ReportOptionsResponseDTO>('/api/v1/reports/options');
  return response.data;
};

export const getRevenueReport = async (params: ReportQueryParams): Promise<RevenueReportResponseDTO> => {
  const storeIdsParam = params.storeIds && params.storeIds.length > 0 ? params.storeIds.join(',') : undefined;
  const response = await axios.get<RevenueReportResponseDTO>('/api/v1/reports/REVENUE', {
    params: {
      from: params.from,
      to: params.to,
      groupBy: params.groupBy ?? 'DAY',
      ...(storeIdsParam ? { storeIds: storeIdsParam } : {}),
    },
  });
  return response.data;
};

export const getPointsReport = async (params: Pick<ReportQueryParams, 'from' | 'to' | 'groupBy'>): Promise<PointsReportResponseDTO> => {
  const response = await axios.get<PointsReportResponseDTO>('/api/v1/reports/POINTS', {
    params: {
      from: params.from,
      to: params.to,
      groupBy: params.groupBy ?? 'DAY',
    },
  });
  return response.data;
};

export const getTiersReport = async (params: Pick<ReportQueryParams, 'from' | 'to'>): Promise<TiersReportResponseDTO> => {
  const response = await axios.get<TiersReportResponseDTO>('/api/v1/reports/TIERS', {
    params: {
      from: params.from,
      to: params.to,
    },
  });
  return response.data;
};
