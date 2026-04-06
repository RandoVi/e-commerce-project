"use client";

import { ComponentProps, useEffect, useMemo, useState } from "react";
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

const apiFileValidationCache = new Map<string, boolean>();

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
    const [isSourceReady, setIsSourceReady] = useState(true);
    const normalizedSrc = useMemo(() => normalizeImageUrl(src), [src]);
    const resolvedSrc = failed ? fallbackSrc : normalizedSrc;
    const shouldValidateApiFile = Boolean(
        normalizedSrc && normalizedSrc.startsWith("/api/files/")
    );

    useEffect(() => {
        setFailed(false);

        if (!normalizedSrc || !shouldValidateApiFile) {
            setIsSourceReady(true);
            return;
        }

        const cachedValidation = apiFileValidationCache.get(normalizedSrc);
        if (cachedValidation !== undefined) {
            setFailed(!cachedValidation);
            setIsSourceReady(true);
            return;
        }

        const controller = new AbortController();
        setIsSourceReady(false);

        fetch(normalizedSrc, {
            method: "HEAD",
            signal: controller.signal,
        })
            .then((response) => {
                const contentType = response.headers.get("content-type") ?? "";
                const isValidImage = response.ok && contentType.startsWith("image/");
                apiFileValidationCache.set(normalizedSrc, isValidImage);
                setFailed(!isValidImage);
            })
            .catch(() => {
                apiFileValidationCache.set(normalizedSrc, false);
                setFailed(true);
            })
            .finally(() => {
                setIsSourceReady(true);
            });

        return () => {
            controller.abort();
        };
    }, [normalizedSrc, shouldValidateApiFile]);

    if (!resolvedSrc || (shouldValidateApiFile && !failed && !isSourceReady)) {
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
