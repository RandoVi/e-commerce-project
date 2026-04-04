import React, { useEffect, useState } from "react";


import { FilterOption } from "../../../types/types";
import styles from "./RangeSliderFilter.module.css";

type RangeSliderFilterProps = {
    filter: FilterOption;
    appliedValue?: string;
    onFilterChange: (key: string, value: string) => void;
};


export default function RangeSliderFilter({ filter, appliedValue, onFilterChange }: RangeSliderFilterProps) {
    // Fallback to 0/min/max if undefined
    const min = filter.min ?? 0;
    const max = filter.max ?? 100;
    const [sliderValue, setSliderValue] = useState(appliedValue || String(max));

    useEffect(() => {
        setSliderValue(appliedValue || String(max));
    }, [appliedValue, max]);

    // Currency formatter
    const formatCurrency = (value: number | string) => `$${value}`;

    // Update local state on slider move, but only trigger filter on interaction end
    const handleSliderChange = (e: React.ChangeEvent<HTMLInputElement>) => {
        setSliderValue(e.target.value);
    };

    const handleSliderCommit = () => {
        if (sliderValue !== appliedValue) {
            onFilterChange(filter.id, sliderValue);
        }
    };

    return (
        <div className="rangeContainer">
            <input
                type="range"
                min={min}
                max={max}
                value={sliderValue}
                onChange={handleSliderChange}
                onMouseUp={handleSliderCommit}
                onTouchEnd={handleSliderCommit}
                className="rangeInput"
            />
            <div className={styles.rangeLabels}>
                <span>{formatCurrency(min)}</span>
                <span>-</span>
                <span>{formatCurrency(max)}</span>
            </div>
            <div className="currentValue">
                <span>{formatCurrency(sliderValue)}</span>
            </div>
        </div>
    );
}