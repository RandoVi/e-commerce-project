export const PRODUCT_IMAGE_FALLBACK = "/images/product-placeholder.svg";

export type ProductImageLike = {
  imageUrl?: string | null;
  isPrimary?: boolean | null;
};

export function normalizeImageUrl(src?: string | null): string | null {
  if (!src) return null;

  const trimmed = src.trim();
  if (!trimmed) return null;

  if (trimmed.startsWith("/api/files/")) {
    return trimmed;
  }

  try {
    const url = new URL(trimmed);
    if (url.pathname.startsWith("/api/files/")) {
      return `${url.pathname}${url.search}${url.hash}`;
    }
  } catch {
    // Fall through and return the original string so relative public assets continue to work.
  }

  return trimmed;
}

export function getPrimaryImageUrl(images?: ProductImageLike[] | null): string | null {
  if (!images || images.length === 0) return null;

  const primary = images.find((img) => img.isPrimary);
  return normalizeImageUrl(primary?.imageUrl ?? images[0]?.imageUrl);
}

export function getFirstImageUrl(imageUrls?: Array<string | null | undefined> | null): string | null {
  if (!imageUrls || imageUrls.length === 0) return null;
  return normalizeImageUrl(imageUrls[0] ?? null);
}
