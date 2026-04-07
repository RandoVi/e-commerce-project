export interface Product {
    id: number;
    name: string;
    description: string;
    price: number;
    quantity: number;
    sku: string;
    categoryId: number;
    categoryName: string;
    brandId?: number;
    brandName?: string;
    typeIds?: number[];
    typeNames?: string[];
    category?: { name: string };
    imageUrls: string[];
    active: boolean;
    createdAt: string;
    updatedAt: string;
}

export interface PaginatedResponse<T> {
    content: T[];
    totalPages: number;
    totalElements: number;
    number: number;
    size: number;
}
