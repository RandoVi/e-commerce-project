export interface Review {
  id: number;
  productId: number;
  productName: string;
  productThumbnailUrl?: string;
  productSku: string;
  userId: number;
  userName: string;
  userProfilePicture?: string;
  rating: number;
  comment: string;
  createdAt: string;
  updatedAt: string;
  helpfulVotes: number;
  unhelpfulVotes: number;
  reportCount?: number;
  verifiedPurchase: boolean;
  anonymous: boolean;
  status: string;
}

export interface CreateReviewRequest {
  productId: number;
  rating: number;
  comment: string;
  anonymous: boolean;
}
