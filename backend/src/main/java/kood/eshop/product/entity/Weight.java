package kood.eshop.product.entity;

import jakarta.persistence.Embeddable;

@Embeddable
public class Weight {

    private Integer grams; // stored value

    public Weight() {
    }

    public Weight(int grams) {
        this.grams = grams;
    }

    /**
     * Constructor that accepts value and unit string
     * 
     * @param value the weight value
     * @param unit  "g", "kg", "lbs", or "oz"
     */
    public Weight(double value, String unit) {
        switch (unit.toLowerCase()) {
            case "g":
                this.grams = (int) Math.round(value);
                break;
            case "kg":
                this.grams = (int) Math.round(value * 1000);
                break;
            case "lbs":
                this.grams = (int) Math.round(value * 453.592);
                break;
            case "oz":
                this.grams = (int) Math.round(value * 28.3495);
                break;
            default:
                throw new IllegalArgumentException("Unknown weight unit: " + unit);
        }
    }

    public static Weight fromGrams(int grams) {
        return new Weight(grams);
    }

    public static Weight fromKilograms(double kilograms) {
        return new Weight((int) Math.round(kilograms * 1000));
    }

    public static Weight fromPounds(double pounds) {
        return new Weight((int) Math.round(pounds * 453.592));
    }

    public static Weight fromOunces(double ounces) {
        return new Weight((int) Math.round(ounces * 28.3495));
    }

    // Metric getters
    public Integer getGrams() {
        return grams;
    }

    public double getKilograms() {
        return grams / 1000.0;
    }

    // Imperial getters
    public double getPounds() {
        return grams / 453.592;
    }

    public double getOunces() {
        return grams / 28.3495;
    }

    // Setter for JPA
    protected void setGrams(Integer grams) {
        this.grams = grams;
    }
}
