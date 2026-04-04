"use client"

import React, { useEffect } from "react";
import Image from "next/image";
import styles from "./ImageModal.module.css";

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
                    <Image src={src} alt={alt} width={width} height={height} className={styles.image} priority />
                </div>
            </div>
        </div>
    );
}
