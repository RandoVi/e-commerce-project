"use client"

import React, { useEffect } from "react";
import styles from "./ImageModal.module.css";
import ProductImage from "../ProductImage/ProductImage";

type Props = {
    src: string;
    alt?: string;
    onClose: () => void;
    width?: number;
    height?: number;
};

export default function ImageModal({ src, alt = "", onClose, width = 1200, height = 800 }: Props) {
    useEffect(() => {
        const onKey = (e: KeyboardEvent) => { if (e.key === 'Escape') onClose(); };
        document.addEventListener('keydown', onKey);
        return () => document.removeEventListener('keydown', onKey);
    }, [onClose]);

    return (
        <div className={styles.backdrop} onClick={onClose} role="dialog" aria-modal="true">
            <div className={styles.container} onClick={(e) => e.stopPropagation()}>
                <button className={styles.close} onClick={onClose} aria-label="Close">×</button>
                <div className={styles.imageWrap}>
                    <ProductImage
                        src={src}
                        alt={alt}
                        width={width}
                        height={height}
                        className={styles.image}
                        priority
                    />
                </div>
                <div className={styles.hint} aria-hidden="true">Tip: Scroll or drag corner to resize</div>
            </div>
        </div>
    );
}
