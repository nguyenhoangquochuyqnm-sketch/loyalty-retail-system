import axios from 'axios';

import {
  AccountStatusResponseDTO,
  CashierResponseDTO,
  CreateCashierRequestDTO,
  PageResponseDTO,
  UpdateAccountStatusRequestDTO,
  UpdateCashierRequestDTO,
} from 'app/shared/model/loyalty-api.model';

export const getCashiers = async (params: { page?: number; size?: number } = {}): Promise<PageResponseDTO<CashierResponseDTO>> => {
  const response = await axios.get<PageResponseDTO<CashierResponseDTO>>('/api/v1/cashiers', {
    params: {
      page: params.page ?? 1,
      size: params.size ?? 20,
    },
  });
  return response.data;
};

export const createCashier = async (payload: CreateCashierRequestDTO): Promise<CashierResponseDTO> => {
  const response = await axios.post<CashierResponseDTO>('/api/v1/cashiers', payload);
  return response.data;
};

export const updateCashier = async (id: number, payload: UpdateCashierRequestDTO): Promise<CashierResponseDTO> => {
  const response = await axios.patch<CashierResponseDTO>(`/api/v1/cashiers/${id}`, payload);
  return response.data;
};

export const updateCashierStatus = async (id: number, payload: UpdateAccountStatusRequestDTO): Promise<AccountStatusResponseDTO> => {
  const response = await axios.patch<AccountStatusResponseDTO>(`/api/v1/cashiers/${id}/status`, payload);
  return response.data;
};

export const deleteCashier = async (id: number): Promise<void> => {
  await axios.delete(`/api/v1/cashiers/${id}`);
};
