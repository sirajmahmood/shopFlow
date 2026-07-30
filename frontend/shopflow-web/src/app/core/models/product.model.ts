export interface Product {
  id: string;
  sku: string;
  name: string;
  description: string;
  price: number;
  currency: string;
  imageUrl?: string;
  categoryId: string;
  stockQuantity: number;
  active: boolean;
}
