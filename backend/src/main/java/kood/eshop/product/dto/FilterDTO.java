package kood.eshop.product.dto;

import java.util.List;

public class FilterDTO {

    private String id; // Backend field name (e.g., "brand", "category")
    private String label; // Display name (e.g., "Brand", "Category")
    private String type; // UI type: "checkbox", "select", "range"
    private List<FilterValueDTO> values;
    private Double min; // For range filters (price)
    private Double max; // For range filters (price)

    public FilterDTO() {
    }

    public FilterDTO(String id, String label, String type, List<FilterValueDTO> values) {
        this.id = id;
        this.label = label;
        this.type = type;
        this.values = values;
    }

    public static FilterDTO checkbox(String id, String label, List<FilterValueDTO> values) {
        return new FilterDTO(id, label, "checkbox", values);
    }

    public static FilterDTO select(String id, String label, List<FilterValueDTO> values) {
        return new FilterDTO(id, label, "select", values);
    }

    public static FilterDTO range(String id, String label, Double min, Double max) {
        FilterDTO dto = new FilterDTO();
        dto.setId(id);
        dto.setLabel(label);
        dto.setType("range");
        dto.setMin(min);
        dto.setMax(max);
        return dto;
    }

    // Getters and Setters
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getLabel() {
        return label;
    }

    public void setLabel(String label) {
        this.label = label;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public List<FilterValueDTO> getValues() {
        return values;
    }

    public void setValues(List<FilterValueDTO> values) {
        this.values = values;
    }

    public Double getMin() {
        return min;
    }

    public void setMin(Double min) {
        this.min = min;
    }

    public Double getMax() {
        return max;
    }

    public void setMax(Double max) {
        this.max = max;
    }

    /**
     * Nested class for individual filter values
     */
    public static class FilterValueDTO {
        private String value; // Actual value (e.g., "nike")
        private String label; // Display label (e.g., "Nike")
        private Long count; // Number of products with this value

        public FilterValueDTO() {
        }

        public FilterValueDTO(String value, String label, Long count) {
            this.value = value;
            this.label = label;
            this.count = count;
        }

        public FilterValueDTO(String value, Long count) {
            this.value = value;
            this.label = capitalizeFirst(value);
            this.count = count;
        }

        private static String capitalizeFirst(String str) {
            if (str == null || str.isEmpty())
                return str;
            return str.substring(0, 1).toUpperCase() + str.substring(1);
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getLabel() {
            return label;
        }

        public void setLabel(String label) {
            this.label = label;
        }

        public Long getCount() {
            return count;
        }

        public void setCount(Long count) {
            this.count = count;
        }
    }
}
