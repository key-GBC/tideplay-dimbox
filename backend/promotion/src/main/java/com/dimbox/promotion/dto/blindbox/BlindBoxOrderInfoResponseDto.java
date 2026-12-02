package com.dimbox.promotion.dto.blindbox;

import lombok.Data;

/**
 * 盲盒抽盒单信息，供 payment 创建盲盒支付单时查询校验。
 */
@Data
public class BlindBoxOrderInfoResponseDto {

    private String orderNo;

    private Long userId;

    private Integer status;

    private Integer price;
}