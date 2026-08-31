package com.zest.assignment.apis.response;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class ItemResponse {
    private Long id;
    private Integer quantity;
}
