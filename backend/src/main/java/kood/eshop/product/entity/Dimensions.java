package kood.eshop.product.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public class Dimensions {

    private Integer lengthMm;
    private Integer widthMm;
    private Integer heightMm;

    public Dimensions() {
    }

    public Dimensions(int lengthMm, int widthMm, int heightMm) {
        this.lengthMm = lengthMm;
        this.widthMm = widthMm;
        this.heightMm = heightMm;
    }

    /**
     * Constructor that accepts dimensions and unit string
     * 
     * @param length the length value
     * @param width  the width value
     * @param height the height value
     * @param unit   "mm", "cm", or "in"
     */
    public Dimensions(double length, double width, double height, String unit) {
        switch (unit.toLowerCase()) {
            case "mm":
                this.lengthMm = (int) Math.round(length);
                this.widthMm = (int) Math.round(width);
                this.heightMm = (int) Math.round(height);
                break;
            case "cm":
                this.lengthMm = (int) Math.round(length * 10);
                this.widthMm = (int) Math.round(width * 10);
                this.heightMm = (int) Math.round(height * 10);
                break;
            case "in":
                this.lengthMm = (int) Math.round(length * 25.4);
                this.widthMm = (int) Math.round(width * 25.4);
                this.heightMm = (int) Math.round(height * 25.4);
                break;
            default:
                throw new IllegalArgumentException("Unknown dimension unit: " + unit);
        }
    }

    public static Dimensions fromMillimeters(int length, int width, int height) {
        return new Dimensions(length, width, height);
    }

    public static Dimensions fromInches(double length, double width, double height) {
        return new Dimensions(
                (int) Math.round(length * 25.4),
                (int) Math.round(width * 25.4),
                (int) Math.round(height * 25.4));
    }

    // Metric getters
    public Integer getLengthMm() {
        return lengthMm;
    }

    public Integer getWidthMm() {
        return widthMm;
    }

    public Integer getHeightMm() {
        return heightMm;
    }

    public double getLengthCm() {
        return lengthMm / 10.0;
    }

    public double getWidthCm() {
        return widthMm / 10.0;
    }

    public double getHeightCm() {
        return heightMm / 10.0;
    }

    // Imperial getters
    public double getLengthInches() {
        return lengthMm / 25.4;
    }

    public double getWidthInches() {
        return widthMm / 25.4;
    }

    public double getHeightInches() {
        return heightMm / 25.4;
    }

    // Metric Setters - this is the base of all the dimensions
    protected void setLengthMm(Integer lengthMm) {
        this.lengthMm = lengthMm;
    }

    protected void setWidthMm(Integer widthMm) {
        this.widthMm = widthMm;
    }

    protected void setHeightMm(Integer heightMm) {
        this.heightMm = heightMm;
    }
}