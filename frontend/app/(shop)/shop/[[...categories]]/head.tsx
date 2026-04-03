import React from "react";

type Props = { params: { categories?: string[] } };

function shortTitle(candidate: string) {
    if (!candidate) return "Shop — Campers Inc";
    const max = 58; // keep under 60 chars
    if (candidate.length <= max - 10) return `${candidate} — Campers Inc`;
    return `${candidate.slice(0, max - 13).trim()}… — Campers Inc`;
}

export default function Head({ params }: Props) {
    const category = params?.categories?.[0] ?? "Shop";
    const title = shortTitle(category === "" ? "Shop" : `${category}`);

    return (
        <>
            <title>{title}</title>
            <meta name="description" content="Browse quality camping gear and outdoor equipment at Campers Inc — search, filter, and shop across categories." />
            <meta name="robots" content="index,follow" />
        </>
    );
}
