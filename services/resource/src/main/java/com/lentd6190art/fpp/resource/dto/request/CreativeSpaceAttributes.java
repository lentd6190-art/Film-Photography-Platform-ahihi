
package com.lentd6190art.fpp.resource.dto.request;

import java.math.BigDecimal;
import java.util.Map;

public record CreativeSpaceAttributes(
    String address,
    BigDecimal latitude,
    BigDecimal longitude,
    Integer capacity,
    BigDecimal areaSqm,
    BigDecimal hourlyPrice,
    String status,
    Map<String, Object> operatingHours
) {
}
