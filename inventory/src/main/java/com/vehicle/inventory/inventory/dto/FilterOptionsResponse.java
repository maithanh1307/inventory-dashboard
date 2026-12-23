package com.vehicle.inventory.inventory.dto;

import java.util.List;
import java.util.Map;

/** Values for the filter dropdowns: makes, and the models of each make (both sorted). */
public record FilterOptionsResponse(List<String> makes, Map<String, List<String>> modelsByMake) {
}