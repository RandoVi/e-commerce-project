"use client"

import React, { useEffect } from "react";
import styles from "./ImageModal.module.css";
import ProductImage from "../ProductImage/ProductImage";

type Props = {
    src: string;
    alt?: string;
    onClose: () => void;
};

export default function ImageModal({ src, alt = "", onClose }: Props) {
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
                        fill
                        sizes="(max-width: 640px) 94vw, 92vw"
                        className={styles.image}
                        priority
                    />
                </div>
                <div className={styles.hint} aria-hidden="true">Tip: Zoom adapts to your screen size</div>
            </div>
        </div>
    );
}
