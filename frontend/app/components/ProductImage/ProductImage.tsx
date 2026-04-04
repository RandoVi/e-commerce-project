"use client";

import { ComponentProps, useMemo, useState } from "react";
import Image from "next/image";
import styles from "./ProductImage.module.css";
import {
    normalizeImageUrl,
    PRODUCT_IMAGE_FALLBACK,
} from "../../utilities/productImage";

type NextImageProps = ComponentProps<typeof Image>;

type ProductImageProps = Omit<NextImageProps, "src" | "alt"> & {
    src?: string | null;
    alt: string;
    fallbackSrc?: string;
    fallbackLabel?: string;
};

export default function ProductImage({
    src,
    alt,
    fallbackSrc = PRODUCT_IMAGE_FALLBACK,
    fallbackLabel = "Image unavailable",
    className,
    onError,
    ...props
}: ProductImageProps) {
    const [failed, setFailed] = useState(false);
    const normalizedSrc = useMemo(() => normalizeImageUrl(src), [src]);
    const resolvedSrc = failed ? fallbackSrc : normalizedSrc;

    if (!resolvedSrc) {
        return (
            <div className={`${styles.placeholder} ${className ?? ""}`.trim()}>
                <span>{fallbackLabel}</span>
            </div>
        );
    }

    return (
        <Image
            {...props}
            src={resolvedSrc}
            alt={alt}
            className={className}
            onError={(event) => {
                setFailed(true);
                onError?.(event);
            }}
        />
    );
}
