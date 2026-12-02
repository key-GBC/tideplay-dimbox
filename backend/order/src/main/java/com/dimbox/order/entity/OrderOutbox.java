package com.dimbox.order.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 订单出站消息表实体，本地消息表模式承载「待回补」意图。
 */
@Data
@TableName("t_order_outbox")
public class OrderOutbox {

  @TableId(type = IdType.ASSIGN_ID)
  private Long id;

  private String orderNo;

  private String payload;

  private Integer status;

  private LocalDateTime createdAt;

  private LocalDateTime updatedAt;

}
