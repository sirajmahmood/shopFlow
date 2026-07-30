/** Mirrors a Spring Data `Page<T>` JSON response from catalog-service. */
export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  first: boolean;
  last: boolean;
}

export interface PageRequestParams {
  page?: number;
  size?: number;
  categoryId?: string;
}
