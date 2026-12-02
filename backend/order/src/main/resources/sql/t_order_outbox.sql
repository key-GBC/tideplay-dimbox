-- 订单出站消息表：本地消息表模式，保证取消订单的库存回补最终一致
CREATE TABLE IF NOT EXISTS t_order_outbox (
                                              id BIGINT NOT NULL COMMENT '主键(雪花ID)',
                                              order_no VARCHAR(64) NOT NULL COMMENT '订单号，幂等键',
    payload TEXT NOT NULL COMMENT '回补明细 JSON',
    status TINYINT NOT NULL DEFAULT 0 COMMENT '0待发送 1已发送 2已处理',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_outbox_order_no (order_no)
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='订单出站消息表';